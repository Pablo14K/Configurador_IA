package ia.configurador.motor.generadores

import ia.configurador.motor.jsonMotor
import ia.configurador.motor.modelo.Catalogo
import ia.configurador.motor.modelo.FormatoInstalador
import ia.configurador.motor.modelo.Perfil
import ia.configurador.motor.reglas.Aviso
import ia.configurador.motor.reglas.ConfiguracionResuelta
import ia.configurador.motor.reglas.Resolutor
import ia.configurador.motor.reglas.avisoSeguridad
import ia.configurador.motor.reglas.revisarPerfil
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

object Exportador {
    fun exportar(c: Catalogo, p: Perfil, fecha: String): Exportacion {
        val revision = revisarPerfil(c, p)
        val perfil = revision.perfil
        val slug = Slug.de(perfil.nombre)
        val excluidos = perfil.exportacion.excluidos.toSet()
        val avisos = revision.avisos.toMutableList()
        val resueltas = linkedMapOf<String, ConfiguracionResuelta>()
        val archivos = linkedMapOf<String, ArchivoGenerado>()
        val herramientas = c.herramientas.associateBy { it.id }
        val elegidas = perfil.herramientas.distinctBy { it.id }.mapNotNull { seleccion ->
            herramientas[seleccion.id]?.let { HerramientaElegida(it, seleccion) }
                ?: run {
                    avisos.add(avisoSeguridad("Se omitió una herramienta con un identificador marcado.", seleccion.id)
                        ?: Aviso("No se encontró la herramienta «${seleccion.id}» en el catálogo."))
                    null
                }
        }

        fun agregar(archivo: ArchivoGenerado): Boolean {
            if (archivo.ruta in excluidos) return false
            if (!rutaRelativa(archivo.ruta)) {
                avisos.add(Aviso("Se omitió «${archivo.ruta}» porque no es una ruta relativa válida."))
                return false
            }
            if (archivo.ruta in archivos) {
                avisos.add(Aviso("Más de un archivo usa la ruta «${archivo.ruta}». Se conservó el primero."))
                return false
            }
            archivos[archivo.ruta] = archivo
            return true
        }

        val destinos = c.destinos.associateBy { it.id }
        for (id in (listOf(perfil.destinoPrincipal) + perfil.destinosExtra).distinct()) {
            val destino = destinos[id]
            if (destino == null) {
                avisos.add(avisoSeguridad("Se omitió un destino con un identificador marcado.", id)
                    ?: Aviso("No se encontró el destino «$id» en el catálogo."))
                continue
            }
            val resuelta = Resolutor.resolver(c, revision, id, fecha)
            resueltas[id] = resuelta
            avisos.addAll(resuelta.avisos)
            val ruta = destino.archivoReglas.replace("{{nombre}}", slug)
            val archivosHerramienta = if (id == "claude-code") elegidas.mapNotNull { h ->
                val archivo = ArchivoGenerado(
                    ".claude/skills/$slug/herramientas/${h.catalogo.id}.md",
                    "# Uso de ${h.catalogo.nombre}\n\n> $LINEA_SEGURIDAD\n\n${usoHerramienta(h)}",
                    TipoArchivo.HERRAMIENTA,
                )
                archivo.takeIf(::agregar)
            } else emptyList()
            val contenido = if (id == "chat-web") {
                cuerpoChat(perfil, resuelta, elegidas, destino.limiteCaracteres, avisos)
            } else cabecera(id, perfil, slug) + cuerpoMarkdown(perfil, resuelta, elegidas, archivosHerramienta, id)
            agregar(ArchivoGenerado(ruta, contenido, TipoArchivo.REGLAS))
            if (id == "claude-code") {
                agregar(ArchivoGenerado(
                    "CLAUDE.md.fragmento",
                    "Antes de cada tarea, seguir la skill `$slug` (`.claude/skills/$slug/SKILL.md`).\n",
                    TipoArchivo.FRAGMENTO,
                ))
            }
        }

        val instalables = elegidas.filter { it.perfil.instalar }.map { it.catalogo }
        if (perfil.exportacion.instalador != FormatoInstalador.SCRIPTS) {
            for (herramienta in instalables) {
                agregar(ArchivoGenerado("instaladores/${herramienta.id}.md", guiaHerramienta(herramienta), TipoArchivo.INSTALADOR))
            }
        }
        if (perfil.exportacion.instalador != FormatoInstalador.GUIA) {
            val copiables = archivos.values.filter { it.seCopia }
            val sh = "instaladores/instalar.sh"
            val ps1 = "instaladores/instalar.ps1"
            if (sh !in excluidos) {
                agregar(ArchivoGenerado(sh, scriptBash(copiables, instalables, avisos), TipoArchivo.SCRIPT, ejecutable = true))
            }
            if (ps1 !in excluidos) {
                agregar(ArchivoGenerado(ps1, scriptPowerShell(copiables, instalables, avisos), TipoArchivo.SCRIPT, ejecutable = true))
            }
        }
        if (perfil.exportacion.incluirPerfil) {
            val contenido = jsonMotor.encodeToString(perfil)
            val aviso = revisarCopiaPerfil(jsonMotor.parseToJsonElement(contenido))
            if (aviso != null) avisos.add(aviso)
            else agregar(ArchivoGenerado("perfil.configia.json", contenido, TipoArchivo.PERFIL))
        }
        agregar(ArchivoGenerado("INSTALAR.md", guiaInstalar(archivos.values.toList()), TipoArchivo.GUIA))
        agregar(ArchivoGenerado("LEEME.md", guiaLeeme(archivos.values.toList()), TipoArchivo.GUIA))

        val tokens = archivos.mapValues { (_, archivo) -> EstimadorTokens.estimar(archivo.contenido) }
        for (archivo in archivos.values) {
            if (archivo.tipo == TipoArchivo.REGLAS && tokens.getValue(archivo.ruta) > 6_000) {
                avisos.add(Aviso("El archivo de reglas es largo: la IA lo relee en cada turno (${archivo.ruta})."))
            }
        }
        return Exportacion(archivos.values.toList(), avisos.distinct(), tokens, resueltas)
    }

    private fun revisarCopiaPerfil(elemento: JsonElement): Aviso? {
        fun revisar(texto: String) = avisoSeguridad("Se omitió la copia del perfil por un dato marcado.", texto)
        return when (elemento) {
            is JsonObject -> elemento.entries.firstNotNullOfOrNull { (clave, valor) ->
                revisar(clave) ?: revisarCopiaPerfil(valor)
            }
            is JsonArray -> elemento.firstNotNullOfOrNull(::revisarCopiaPerfil)
            is JsonPrimitive -> elemento.takeIf { it.isString }?.let { revisar(it.content) }
        }
    }
}
