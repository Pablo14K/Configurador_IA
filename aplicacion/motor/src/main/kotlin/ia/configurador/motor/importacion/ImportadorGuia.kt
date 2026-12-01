package ia.configurador.motor.importacion

import ia.configurador.motor.modelo.Catalogo
import ia.configurador.motor.modelo.FilaDelegacion
import ia.configurador.motor.modelo.Obligacion
import ia.configurador.motor.modelo.Perfil
import ia.configurador.motor.modelo.ReglaPropia
import ia.configurador.motor.reglas.Aviso
import ia.configurador.motor.reglas.CategoriaAviso
import ia.configurador.motor.reglas.Gravedad
import ia.configurador.motor.reglas.LugarAviso
import ia.configurador.motor.reglas.avisoSeguridad
import ia.configurador.motor.reglas.revisarPerfil
import java.text.Normalizer
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive

data class ResultadoImportacion(val perfil: Perfil, val avisos: List<Aviso>, val resumen: ResumenImportacion)

data class ResumenImportacion(
    val reglasPorSeccion: Map<String, Int>,
    val filasDelegacion: Int,
    val omisiones: List<Aviso>,
)

internal object ImportadorGuia {
    private const val LIMITE_REGLAS = 400

    fun importar(c: Catalogo, texto: String, nombreArchivo: String, id: String, fecha: String): ResultadoImportacion {
        val guia = leerGuia(texto)
        val nombre = guia.nombre ?: nombreArchivo.replace('\\', '/').substringAfterLast('/')
            .substringBeforeLast('.').ifBlank { "Guía importada" }
        val avisos = mutableListOf<Aviso>()
        val reglas = mutableListOf<ReglaPropia>()
        val delegacion = mutableListOf<FilaDelegacion>()
        var recortadas = 0
        for (seccion in guia.secciones) {
            val destino = asociarSeccion(c, seccion.titulo)
            val lugar = LugarAviso.Seccion(destino)
            val titulo = seccion.titulo ?: "Inicio de la guía"
            var tablasOmitidas = 0
            for (tabla in seccion.tablas) {
                val filas = leerDelegacion(tabla)
                if (filas == null) tablasOmitidas++ else delegacion.addAll(filas)
            }
            if (tablasOmitidas + seccion.bloquesCodigo > 0) {
                val tablas = if (tablasOmitidas == 1) "1 tabla" else "$tablasOmitidas tablas"
                val bloques = if (seccion.bloquesCodigo == 1) "1 bloque de código"
                else "${seccion.bloquesCodigo} bloques de código"
                avisos.add(Aviso(
                    Gravedad.INFORMACION, CategoriaAviso.ARCHIVO, "Contenido sin convertir",
                    "En «$titulo» quedaron fuera $tablas y $bloques.",
                    "La app guarda reglas, no tablas ni código.",
                    "Si los necesitas, edita la sección a mano.", lugar,
                ))
            }
            if (seccion.vinietas.isNotEmpty() && seccion.parrafos.isNotEmpty()) {
                val omision = if (seccion.parrafos.size == 1) "quedó fuera 1 párrafo"
                else "quedaron fuera ${seccion.parrafos.size} párrafos"
                avisos.add(Aviso(
                    Gravedad.INFORMACION, CategoriaAviso.ARCHIVO, "Párrafos fuera de la lista",
                    "En «$titulo» $omision.",
                    "Al importar una sección con viñetas, cada viñeta se convierte en una regla.",
                    "Para conservar esos párrafos, agrégalos como reglas propias o edita la sección a mano.", lugar,
                ))
            }
            for (original in seccion.vinietas.ifEmpty { seccion.parrafos }) {
                val regla = leerRegla(original, destino, reglas.size + 1)
                val aviso = avisoSeguridad(
                    "Se omitió una regla de «$titulo»", lugar,
                    listOfNotNull(regla.texto, regla.porque).joinToString("\n"), original,
                )
                if (aviso != null) {
                    val fragmento = aviso.quePaso.substringAfter("Se detectó este texto: ")
                    avisos.add(aviso.copy(quePaso = "No se importó la regla. Se detectó este texto: $fragmento"))
                } else if (regla.texto.isNotBlank()) {
                    if (reglas.size < LIMITE_REGLAS) reglas.add(regla) else recortadas++
                }
            }
        }

        val perfil = Perfil(
            id = id, nombre = nombre, descripcion = guia.descripcion.orEmpty(),
            creadoEl = fecha, modificadoEl = fecha, destinoPrincipal = destinoPrincipal(c, nombreArchivo),
            selecciones = c.modulos.flatMap { it.opciones }.filter {
                it.porDefecto != JsonNull && it.porDefecto != JsonPrimitive(false)
            }.associate { it.id to JsonNull },
            reglasPropias = reglas, delegacion = delegacion,
        )
        if (recortadas > 0) {
            avisos.add(Aviso(
                Gravedad.INFORMACION, CategoriaAviso.LIMITE, "Se alcanzó el límite de reglas",
                "Quedaron fuera $recortadas reglas.",
                "La importación admite hasta $LIMITE_REGLAS reglas por guía.",
                "Divide la guía en archivos más pequeños e impórtalos por separado.", LugarAviso.Campo("reglasPropias"),
            ))
        }
        val revision = revisarPerfil(c, perfil)
        avisos.addAll(revision.avisos.map { aviso ->
            aviso.copy(quePaso = aviso.quePaso.replace("La exportación", "La importación").replace("en la exportación", "en la importación"))
        })
        val revisado = revision.perfil
        return ResultadoImportacion(revisado, avisos, ResumenImportacion(
            revisado.reglasPropias.groupingBy { it.seccion }.eachCount(), revisado.delegacion.size, avisos,
        ))
    }
}

private fun destinoPrincipal(c: Catalogo, nombreArchivo: String): String {
    val ruta = nombreArchivo.replace('\\', '/').lowercase().split('/')
    val archivo = ruta.last()
    val destino = when {
        archivo == "skill.md" -> "claude-code"
        archivo == "agents.md" -> "codex"
        archivo == "gemini.md" -> "gemini"
        archivo.endsWith(".mdc") -> "cursor"
        archivo == "copilot-instructions.md" -> "copilot"
        ".windsurf" in ruta.dropLast(1) || archivo == ".windsurfrules" -> "windsurf"
        else -> "generico"
    }
    return destino.takeIf { id -> c.destinos.any { it.id == id } }
        ?: c.destinos.firstOrNull { it.id == "generico" }?.id ?: c.destinos.firstOrNull()?.id ?: "generico"
}

private val marcas = Regex("""\p{M}+""")
private val numeracion = Regex("""^\s*\d+(?:\.\d+)*[.)]?\s+""")
private val puntuacion = Regex("""[^\p{L}\p{N}]+""")

private fun normalizar(texto: String) = Normalizer.normalize(texto, Normalizer.Form.NFD)
    .replace(marcas, "").lowercase().replace(numeracion, "").replace(puntuacion, " ").trim()

private val palabrasComunes = setOf(
    "a", "al", "ante", "con", "cuando", "como", "de", "del", "el", "en", "la", "las", "lo", "los",
    "o", "para", "que", "se", "sin", "un", "una", "y", "reglas", "regla",
)

private fun palabras(texto: String) = texto.split(' ').filter { it.isNotEmpty() && it !in palabrasComunes }.toSet()

private val clavesDeSeccion = mapOf(
    "prioridades" to "prioridad prioridades conflicto conflictos precedencia",
    "direccion" to "dirige director direccion arquitecto",
    "git" to "git commit commits rama ramas versionado",
    "continuidad" to "continuacion retomar continuidad reanudar",
    "consumo" to "token tokens consumo cupo gasto gastar presupuesto",
    "delegacion" to "delegar delega delegacion agente agentes subagente subagentes",
    "terceros" to "terceros plugins skills",
    "preguntas" to "preguntar preguntas duda dudas apagar",
    "comunicacion" to "comunicacion decir entrega informar",
    "herramientas" to "herramienta herramientas codex gemini",
    "irreversibles" to "irreversible irreversibles borrar destructivas",
    "calidad" to "prueba pruebas test tests revision revisar calidad",
    "datos" to "datos privacidad credenciales secretos",
    "delicado" to "delicado delicadas critico criticas",
    "entregables" to "entregables entregable renderizado",
    "planificacion" to "plan planificar planificacion flujos tandas",
    "contexto" to "contexto memoria",
    "codigo" to "codigo estilo convenciones",
    "dependencias" to "dependencia dependencias entorno",
    "documentacion" to "documentacion documentar",
    "investigacion" to "investigacion investigar fuente fuentes referencias",
    "formato" to "formato respuesta respuestas",
    "errores" to "error errores depurar depuracion",
).mapValues { (_, claves) -> palabras(claves) }

private fun asociarSeccion(c: Catalogo, titulo: String?): String {
    if (titulo.isNullOrBlank()) return "propias"
    val normal = normalizar(titulo)
    val terminos = palabras(normal)
    c.secciones.firstOrNull { normalizar(it.titulo) == normal }?.let { return it.id }
    val similares = c.secciones.map { seccion ->
        val palabrasCatalogo = palabras(normalizar(seccion.titulo))
        val comunes = terminos.intersect(palabrasCatalogo).size
        seccion.id to if (comunes == 0) 0.0 else comunes.toDouble() / (terminos union palabrasCatalogo).size
    }
    similares.maxByOrNull { it.second }?.takeIf { it.second >= 0.5 }?.let { return it.first }
    return clavesDeSeccion.entries
        .filter { (id) -> c.secciones.any { it.id == id } }
        .map { (id, claves) -> id to terminos.intersect(claves).size }
        .maxByOrNull { it.second }?.takeIf { it.second > 0 }?.first ?: "propias"
}

private val prefijo = Regex(
    """^(siempre|nunca|must|never|(?:se )?debe|preferentemente|should|conviene|cuando convenga|may|(?:se )?puede)(?=\s|:|$)\s*:?\s*""",
    RegexOption.IGNORE_CASE,
)
private val motivo = Regex("""(?:^|\s+)[*_]{1,3}por qu[eé]\s*:\s*(.+?)[*_]{1,3}\s*$""", RegexOption.IGNORE_CASE)

private fun leerRegla(texto: String, seccion: String, numero: Int): ReglaPropia {
    val porque = motivo.find(texto)
    val regla = limpiarEstilo(porque?.let { texto.substring(0, it.range.first) } ?: texto)
    val marca = prefijo.find(regla)
    val tipo = marca?.groupValues?.get(1)?.lowercase()
    val obligacion = when (tipo) {
        "preferentemente", "should", "conviene" -> Obligacion.PREFERENTEMENTE
        "cuando convenga", "may", "puede", "se puede" -> Obligacion.SI_CONVIENE
        else -> Obligacion.SIEMPRE
    }
    val contenido = regla.drop(marca?.value?.length ?: 0)
    val instruccion = if (tipo in setOf("nunca", "never") && contenido.isNotBlank()) {
        if (tipo == "never") "Do not ${contenido.replaceFirstChar { it.lowercase() }}"
        else "No ${contenido.replaceFirstChar { it.lowercase() }}"
    } else contenido
    return ReglaPropia("importada-$numero", instruccion, seccion, obligacion,
        porque?.groupValues?.get(1)?.let(::limpiarEstilo)?.takeIf { it.isNotBlank() })
}

private val nivel = Regex("""(?<![\w-])`?(ultra|xhigh|high|medium|low|max|muy alto|alto|medio|bajo)`?(?![\w-])""", RegexOption.IGNORE_CASE)
private val encabezadosDelegacion = listOf(
    setOf("situacion", "caso", "tarea", "tipo de tarea", "cuando", "escenario"),
    setOf("quien", "quien lo hace", "responsable", "agente", "herramienta", "delegado"),
    setOf("modelo", "modelo y nivel", "modelo y razonamiento", "modelo ia"),
    setOf("razonamiento", "nivel", "nivel de razonamiento", "esfuerzo"),
    setOf("nota", "notas", "observaciones"),
)

private fun leerDelegacion(tabla: List<List<String>>): List<FilaDelegacion>? {
    val titulos = tabla.first().map { normalizar(limpiarEstilo(it)) }
    val (situacion, quien, modelo, razonamiento, nota) = encabezadosDelegacion.map { opciones ->
        titulos.indexOfFirst { it in opciones }
    }
    val combinado = modelo >= 0 && titulos[modelo] in setOf("modelo y nivel", "modelo y razonamiento")
    if (situacion < 0 || quien < 0 || modelo < 0 || (razonamiento < 0 && !combinado)) return null
    return tabla.drop(1).mapNotNull { fila ->
        fun celda(indice: Int) = fila.getOrNull(indice)?.let(::limpiarEstilo)?.replace("`", "").orEmpty()
        if (celda(situacion).isBlank() && celda(quien).isBlank()) return@mapNotNull null
        val modeloCompleto = celda(modelo)
        val nivelCombinado = if (combinado) nivel.find(modeloCompleto) else null
        val nombreModelo = nivelCombinado?.let { modeloCompleto.substring(0, it.range.first).trimEnd(' ', ',') }
        val detalle = nivelCombinado?.let { modeloCompleto.substring(it.range.last + 1).trim() }.orEmpty()
        FilaDelegacion(celda(situacion), celda(quien), nombreModelo ?: modeloCompleto,
            nivelCombinado?.value ?: celda(razonamiento), listOf(celda(nota), detalle).filter(String::isNotBlank).joinToString(" "))
    }
}
