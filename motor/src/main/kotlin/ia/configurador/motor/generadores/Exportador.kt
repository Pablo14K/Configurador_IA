package ia.configurador.motor.generadores

import ia.configurador.motor.jsonMotor
import ia.configurador.motor.modelo.Catalogo
import ia.configurador.motor.modelo.FormatoInstalador
import ia.configurador.motor.modelo.Perfil
import ia.configurador.motor.reglas.Aviso
import ia.configurador.motor.reglas.ConfiguracionResuelta
import ia.configurador.motor.reglas.Resolutor

object Exportador {
    fun exportar(c: Catalogo, p: Perfil, fecha: String): Exportacion {
        val slug = Slug.de(p.nombre)
        val excluidos = p.exportacion.excluidos.toSet()
        val avisos = mutableListOf<Aviso>()
        val resueltas = linkedMapOf<String, ConfiguracionResuelta>()
        val archivos = linkedMapOf<String, ArchivoGenerado>()
        val herramientas = c.herramientas.associateBy { it.id }
        val elegidas = p.herramientas.distinctBy { it.id }.mapNotNull { perfil ->
            herramientas[perfil.id]?.let { HerramientaElegida(it, perfil) }
                ?: run {
                    avisos.add(Aviso("No se encontró la herramienta «${perfil.id}» en el catálogo."))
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
        for (id in (listOf(p.destinoPrincipal) + p.destinosExtra).distinct()) {
            val destino = destinos[id]
            if (destino == null) {
                avisos.add(Aviso("No se encontró el destino «$id» en el catálogo."))
                continue
            }
            val resuelta = Resolutor.resolver(c, p, id, fecha)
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
                cuerpoChat(p, resuelta, elegidas, destino.limiteCaracteres, avisos)
            } else cabecera(id, p, slug) + cuerpoMarkdown(p, resuelta, elegidas, archivosHerramienta, id)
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
        if (p.exportacion.instalador != FormatoInstalador.SCRIPTS) {
            for (herramienta in instalables) {
                agregar(ArchivoGenerado("instaladores/${herramienta.id}.md", guiaHerramienta(herramienta), TipoArchivo.INSTALADOR))
            }
        }
        if (p.exportacion.instalador != FormatoInstalador.GUIA) {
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
        if (p.exportacion.incluirPerfil) {
            agregar(ArchivoGenerado("perfil.configia.json", jsonMotor.encodeToString(p), TipoArchivo.PERFIL))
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
}
