package ia.configurador.motor.generadores

import ia.configurador.motor.jsonMotor
import ia.configurador.motor.modelo.Catalogo
import ia.configurador.motor.modelo.FormatoInstalador
import ia.configurador.motor.modelo.Perfil
import ia.configurador.motor.reglas.Aviso
import ia.configurador.motor.reglas.ConfiguracionResuelta
import ia.configurador.motor.reglas.CategoriaAviso
import ia.configurador.motor.reglas.Gravedad
import ia.configurador.motor.reglas.LugarAviso
import ia.configurador.motor.reglas.Resolutor
import ia.configurador.motor.reglas.avisoSeguridad
import ia.configurador.motor.reglas.revisarPerfil
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

object Exportador {
    fun exportar(
        c: Catalogo, p: Perfil, fecha: String,
        archivosTerceros: Map<String, Map<String, ByteArray>> = emptyMap(),
    ): Exportacion {
        val revision = revisarPerfil(c, p)
        val perfil = revision.perfil
        val slug = Slug.de(perfil.nombre)
        val excluidos = perfil.exportacion.excluidos.toSet()
        val avisos = revision.avisos.toMutableList()
        val resueltas = linkedMapOf<String, ConfiguracionResuelta>()
        val avisosPorArchivo = linkedMapOf<String, MutableList<AvisoArchivo>>()
        fun asociar(ruta: String, lista: List<AvisoArchivo>) {
            if (lista.isEmpty()) return
            avisosPorArchivo.getOrPut(ruta) { mutableListOf() }.addAll(lista)
            avisos.addAll(lista.map { it.aviso })
        }
        fun omisiones(lista: List<Aviso>) = lista.map {
            AvisoArchivo(it, if (it.categoria == CategoriaAviso.VARIABLE) 0 else 1)
        }

        val archivos = linkedMapOf<String, ArchivoGenerado>()
        val herramientas = c.herramientas.associateBy { it.id }
        val elegidas = perfil.herramientas.distinctBy { it.id }.mapNotNull { seleccion ->
            herramientas[seleccion.id]?.let { HerramientaElegida(it, seleccion) }
                ?: run {
                    val lugar = LugarAviso.Herramienta(seleccion.id)
                    avisos.add(avisoSeguridad("Se omitió una herramienta", lugar, seleccion.id)
                        ?: Aviso(
                            Gravedad.ADVERTENCIA, CategoriaAviso.CATALOGO, "Se omitió una herramienta",
                            "Una herramienta del perfil quedó fuera del paquete.",
                            "La herramienta no está en el catálogo de esta versión.",
                            "Quita del perfil la herramienta que la app no reconoce.", lugar,
                        ))
                    null
                }
        }

        fun agregar(archivo: ArchivoGenerado): Boolean {
            if (archivo.ruta in excluidos) return false
            if (!rutaRelativa(archivo.ruta)) {
                asociar(archivo.ruta, listOf(AvisoArchivo(Aviso(
                    Gravedad.ADVERTENCIA, CategoriaAviso.ARCHIVO, "Se omitió un archivo",
                    "«${archivo.ruta}» quedó fuera del ZIP.",
                    "La ruta no indica una ubicación válida dentro del proyecto.",
                    "Elige otro destino de exportación o prueba con una versión actualizada de la app.",
                    LugarAviso.Archivo(archivo.ruta),
                ), 1)))
                return false
            }
            if (archivo.ruta in archivos) {
                asociar(archivo.ruta, listOf(AvisoArchivo(Aviso(
                    Gravedad.ADVERTENCIA, CategoriaAviso.ARCHIVO, "Se repitió una ruta",
                    "Se conservó la primera versión de «${archivo.ruta}».",
                    "Dos archivos terminarían en el mismo lugar del proyecto.",
                    "Exporta cada destino por separado para conservar las dos versiones.",
                    LugarAviso.Archivo(archivo.ruta),
                ), 1)))
                return false
            }
            archivos[archivo.ruta] = archivo
            return true
        }

        val destinos = c.destinos.associateBy { it.id }
        val idsDestino = (listOf(perfil.destinoPrincipal) + perfil.destinosExtra).distinct()
        fun carpetaSkills(id: String) = if (id == "claude-code") CARPETA_SKILLS_CLAUDE else CARPETA_SKILLS_TERCEROS
        val carpetasSkills = idsDestino.filter { it in destinos }.map(::carpetaSkills).toSet()
        val skills = skillsExportadas(perfil, slug, carpetasSkills, archivosTerceros, avisos)
        var preguntasLeeme = emptyList<Comprobacion>()
        for (id in idsDestino) {
            val destino = destinos[id]
            if (destino == null) {
                val lugar = LugarAviso.Campo(if (id == perfil.destinoPrincipal) "destinoPrincipal" else "destinosExtra")
                avisos.add(avisoSeguridad("Se omitió un destino de exportación", lugar, id)
                    ?: Aviso(
                        Gravedad.ADVERTENCIA, CategoriaAviso.CATALOGO, "Se omitió un destino de exportación",
                        "El ZIP quedó sin las reglas para uno de los destinos elegidos.",
                        "Ese destino no está en el catálogo de esta versión.",
                        "Elige una IA disponible o vuelve a importar el perfil sin destinos desconocidos.", lugar,
                    ))
                continue
            }
            val incluidas = skills.values.filter { it.vaEn(carpetaSkills(id)) }.map { it.skill }
            val resuelta = Resolutor.resolver(c, revision, id, fecha, incluidas)
            resueltas[id] = resuelta
            val ruta = destino.archivoReglas.replace("{{nombre}}", slug)
            val archivosHerramienta = if (id == "claude-code") elegidas.mapNotNull { h ->
                val archivo = ArchivoGenerado(
                    ".claude/skills/$slug/herramientas/${h.catalogo.id}.md",
                    "# Uso de ${h.catalogo.nombre}\n\n> $LINEA_SEGURIDAD\n\n${usoHerramienta(h)}",
                    TipoArchivo.HERRAMIENTA,
                )
                archivo.takeIf(::agregar)?.also {
                    asociar(archivo.ruta, omisiones(revision.avisos.filter { it.lugar == LugarAviso.Herramienta(h.catalogo.id) }))
                }
            } else emptyList()
            val recortes = mutableListOf<AvisoArchivo>()
            val contenido = if (id == "chat-web") {
                cuerpoChat(perfil, resuelta, elegidas, destino.limiteCaracteres, ruta, recortes)
            } else cabecera(id, perfil, slug) + cuerpoMarkdown(perfil, resuelta, elegidas, archivosHerramienta, id)
            avisos.addAll(resuelta.avisos)
            if (agregar(ArchivoGenerado(ruta, contenido, TipoArchivo.REGLAS))) {
                if (preguntasLeeme.isEmpty()) {
                    val herramientasIncluidas = if (id == "claude-code") elegidas.filter { h ->
                        archivosHerramienta.any { it.ruta.endsWith("/${h.catalogo.id}.md") }
                    } else elegidas
                    preguntasLeeme = comprobaciones(c, perfil, resuelta, herramientasIncluidas, contenido.takeIf { id == "chat-web" })
                }
                val avisosReglas = if (id == "chat-web") resuelta.avisos.filterNot {
                    it.lugar == LugarAviso.Campo("descripcion")
                } else resuelta.avisos
                asociar(ruta, omisiones(avisosReglas) + recortes)
            }
            if (id == "claude-code") {
                agregar(ArchivoGenerado(
                    "CLAUDE.md.fragmento",
                    "Antes de cada tarea, seguir la skill `$slug` (`.claude/skills/$slug/SKILL.md`).\n",
                    TipoArchivo.FRAGMENTO,
                ))
            }
        }

        skills.values.flatMap { it.archivos }.forEach(::agregar)

        val instalables = elegidas.filter { it.perfil.instalar }.map { it.catalogo }
        if (perfil.exportacion.instalador != FormatoInstalador.SCRIPTS) {
            for (herramienta in instalables) {
                val ruta = "instaladores/${herramienta.id}.md"
                if (ruta in excluidos) continue
                val omitidos = mutableListOf<AvisoArchivo>()
                val contenido = guiaHerramienta(herramienta, omitidos)
                if (agregar(ArchivoGenerado(ruta, contenido, TipoArchivo.INSTALADOR))) asociar(ruta, omitidos)
            }
        }
        plantillaContinuacion(c, perfil)?.let { archivo ->
            val reservadas = buildList {
                add("LEEME.md")
                add("INSTALAR.md")
                if (perfil.exportacion.incluirPerfil) add("perfil.configia.json")
                if ("CLAUDE.md.fragmento" in archivos) add("CLAUDE.md")
                if (perfil.exportacion.instalador != FormatoInstalador.GUIA) {
                    add("instaladores/instalar.sh")
                    add("instaladores/instalar.ps1")
                }
            }.filterNot { it in excluidos }
            val ruta = archivo.ruta.lowercase()
            if (archivo.ruta !in excluidos) {
                val colision = (archivos.keys + reservadas).any {
                    val existente = it.lowercase()
                    ruta == existente || ruta.startsWith("$existente/") || existente.startsWith("$ruta/")
                }
                if (colision || !rutaRelativa(archivo.ruta)) {
                    val lugar = LugarAviso.Opcion(OPCION_CONTINUACION)
                    asociar(archivo.ruta, listOf(AvisoArchivo(Aviso(
                        Gravedad.ADVERTENCIA, CategoriaAviso.ARCHIVO, "Se omitió la plantilla de continuación",
                        "El ZIP quedó sin la plantilla de continuación.",
                        "La ruta elegida debe ser relativa al proyecto y estar disponible dentro del ZIP.",
                        "Elige otra ruta en la opción del archivo de continuación.", lugar,
                    ), 1)))
                } else agregar(archivo)
            }
        }
        if (perfil.exportacion.instalador != FormatoInstalador.GUIA) {
            val copiables = archivos.values.filter { it.seCopia }
            val sh = "instaladores/instalar.sh"
            val ps1 = "instaladores/instalar.ps1"
            if (sh !in excluidos) {
                val omitidos = mutableListOf<AvisoArchivo>()
                val contenido = scriptBash(copiables, instalables, archivos.keys, omitidos)
                if (agregar(ArchivoGenerado(sh, contenido, TipoArchivo.SCRIPT, ejecutable = true))) asociar(sh, omitidos)
            }
            if (ps1 !in excluidos) {
                val omitidos = mutableListOf<AvisoArchivo>()
                val contenido = scriptPowerShell(copiables, instalables, archivos.keys, omitidos)
                if (agregar(ArchivoGenerado(ps1, contenido, TipoArchivo.SCRIPT, ejecutable = true))) asociar(ps1, omitidos)
            }
        }
        val rutaPerfil = "perfil.configia.json"
        if (perfil.exportacion.incluirPerfil && rutaPerfil !in excluidos) {
            val perfilEnZip = perfil.copy(skillsTerceros = perfil.skillsTerceros.map { skills[it.nombre]?.skill ?: it })
            val contenido = jsonMotor.encodeToString(perfilEnZip)
            val aviso = revisarCopiaPerfil(jsonMotor.parseToJsonElement(contenido), LugarAviso.Archivo(rutaPerfil))
            if (aviso != null) asociar(rutaPerfil, listOf(AvisoArchivo(aviso, 1)))
            else if (agregar(ArchivoGenerado(rutaPerfil, contenido, TipoArchivo.PERFIL))) {
                asociar(rutaPerfil, omisiones(revision.avisos))
            }
        }
        agregar(ArchivoGenerado("INSTALAR.md", guiaInstalar(archivos.values.toList()), TipoArchivo.GUIA))
        agregar(ArchivoGenerado("LEEME.md", guiaLeeme(archivos.values.toList(), preguntasLeeme, skills.values.map { it.skill }), TipoArchivo.GUIA))

        val tokens = archivos.mapValues { (_, archivo) -> EstimadorTokens.estimar(archivo.contenido) }
        for (archivo in archivos.values) {
            if (archivo.tipo == TipoArchivo.REGLAS && tokens.getValue(archivo.ruta) > 6_000) {
                asociar(archivo.ruta, listOf(AvisoArchivo(Aviso(
                    Gravedad.ADVERTENCIA, CategoriaAviso.LIMITE, "El archivo de reglas es largo",
                    "«${archivo.ruta}» ocupa unos ${tokens.getValue(archivo.ruta)} tokens.",
                    "La IA relee este archivo en cada turno. Cuanto más largo, más consume.",
                    "Desactiva lo que no uses o deja fuera los porqués en Exportar.",
                    LugarAviso.Archivo(archivo.ruta),
                ))))
            }
        }
        return Exportacion(
            archivos.values.toList(), avisos.distinct(), tokens, resueltas, avisosPorArchivo.mapValues { it.value.toList() },
        )
    }

    private fun revisarCopiaPerfil(
        elemento: JsonElement,
        lugar: LugarAviso,
    ): Aviso? {
        fun revisar(texto: String, donde: LugarAviso) =
            avisoSeguridad("Se omitió la copia del perfil por un dato marcado", donde, texto)?.let {
                if (donde is LugarAviso.Archivo) it.copy(
                    comoSeArregla = "Vuelve a importar una copia corregida o desactiva «Incluir perfil» en Exportar.",
                ) else it
            }
        return when (elemento) {
            is JsonObject -> elemento.entries.firstNotNullOfOrNull { (clave, valor) ->
                val donde = if (clave == "nombreZip" && lugar is LugarAviso.Archivo) LugarAviso.Campo("nombreZip") else lugar
                revisar(clave, donde) ?: revisarCopiaPerfil(valor, donde)
            }
            is JsonArray -> elemento.firstNotNullOfOrNull { revisarCopiaPerfil(it, lugar) }
            is JsonPrimitive -> elemento.takeIf { it.isString }?.let { revisar(it.content, lugar) }
        }
    }
}
