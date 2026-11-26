package ia.configurador.motor.importacion

internal data class GuiaLeida(
    val nombre: String?,
    val descripcion: String?,
    val secciones: List<SeccionGuia>,
)

internal class SeccionGuia(val titulo: String?) {
    val parrafos = mutableListOf<String>()
    val vinietas = mutableListOf<String>()
    val tablas = mutableListOf<List<List<String>>>()
    var bloquesCodigo = 0
}

private val encabezado = Regex("""^ {0,3}(#{1,6})[ \t]+(.+?)(?:[ \t]+#+)?[ \t]*$""")
private val vinieta = Regex("""^\s*(?:[-+*]|\d+[.)])\s+(?:\[[ xX]]\s+)?(.+)$""")
private val cerca = Regex("""^\s*(`{3,}|~{3,}).*$""")
private val separadorTabla = Regex(""":?-{3,}:?""")
private val claveYaml = Regex("""^([\w-]+):(?:\s*(.*))$""")
private val codigoIndentado = Regex("""^(?: {4}|\t)""")
private val separador = Regex("""^\s*(?:-{3,}|\*{3,}|_{3,})\s*$""")
private val separadorCeldas = Regex("""(?<!\\)\|""")

internal fun leerGuia(texto: String): GuiaLeida {
    val lineas = texto.removePrefix("\uFEFF").lineSequence().toList()
    val finYaml = finMetadatos(lineas)
    val metadatos = metadatosGuia(lineas, finYaml)
    var nombre = metadatos["name"]
    var seccion = SeccionGuia(null)
    val secciones = mutableListOf(seccion)
    var indice = (finYaml ?: -1) + 1

    fun esInicioDeTabla(i: Int): Boolean {
        if (i + 1 >= lineas.size || !separadorCeldas.containsMatchIn(lineas[i])) return false
        val divisiones = celdas(lineas[i + 1])
        return divisiones.all(separadorTabla::matches) && divisiones.size == celdas(lineas[i]).size
    }

    while (indice < lineas.size) {
        val linea = lineas[indice]
        val titulo = encabezado.matchEntire(linea)
        val marca = cerca.matchEntire(linea)?.groupValues?.get(1)
        val item = vinieta.matchEntire(linea)
        when {
            titulo != null -> {
                val textoTitulo = limpiarEstilo(titulo.groupValues[2])
                when (titulo.groupValues[1].length) {
                    1 -> if (nombre == null) nombre = textoTitulo
                    2, 3 -> {
                        seccion = SeccionGuia(textoTitulo)
                        secciones.add(seccion)
                    }
                }
                indice++
            }
            marca != null -> {
                seccion.bloquesCodigo++
                indice++
                while (indice < lineas.size) {
                    val cierre = lineas[indice++].trim()
                    if (cierre.length >= marca.length && cierre.all { it == marca.first() }) break
                }
            }
            esInicioDeTabla(indice) -> {
                val tabla = mutableListOf(celdas(linea))
                indice += 2
                while (indice < lineas.size && separadorCeldas.containsMatchIn(lineas[indice]) &&
                    !encabezado.matches(lineas[indice]) && !vinieta.matches(lineas[indice]) &&
                    !cerca.matches(lineas[indice]) && !esInicioDeTabla(indice)
                ) {
                    tabla.add(celdas(lineas[indice++]))
                }
                seccion.tablas.add(tabla)
            }
            linea.isBlank() || separador.matches(linea) -> indice++
            codigoIndentado.containsMatchIn(linea) && item == null -> {
                seccion.bloquesCodigo++
                do {
                    indice++
                } while (indice < lineas.size && (lineas[indice].isBlank() || codigoIndentado.containsMatchIn(lineas[indice])))
            }
            else -> {
                val partes = mutableListOf(item?.groupValues?.get(1) ?: linea.trim().removePrefix("> ").trim())
                indice++
                while (indice < lineas.size) {
                    val siguiente = lineas[indice]
                    if (siguiente.isBlank() || encabezado.matches(siguiente) || cerca.matches(siguiente) ||
                        vinieta.matches(siguiente) || separador.matches(siguiente) || esInicioDeTabla(indice) ||
                        (item == null && codigoIndentado.containsMatchIn(siguiente))
                    ) break
                    partes.add(siguiente.trim().removePrefix("> ").trim())
                    indice++
                }
                val reglas = if (item != null) seccion.vinietas else seccion.parrafos
                reglas.add(partes.joinToString(" "))
            }
        }
    }
    return GuiaLeida(nombre, metadatos["description"], secciones)
}

private fun celdas(linea: String): List<String> =
    linea.trim().removePrefix("|").removeSuffix("|").split(separadorCeldas)
        .map { it.trim().replace("\\|", "|") }

internal fun metadatosGuia(texto: String): Map<String, String> {
    val lineas = texto.removePrefix("\uFEFF").lines()
    return metadatosGuia(lineas, finMetadatos(lineas))
}

private fun finMetadatos(lineas: List<String>): Int? =
    if (lineas.firstOrNull()?.trim() == "---") {
        (1 until lineas.size).firstOrNull { lineas[it].trimEnd() in listOf("---", "...") }
    } else null

private fun metadatosGuia(lineas: List<String>, fin: Int?): Map<String, String> =
    if (fin == null) emptyMap() else leerMetadatos(lineas.subList(1, fin))

private fun leerMetadatos(lineas: List<String>): Map<String, String> = buildMap {
    var indice = 0
    while (indice < lineas.size) {
        val campo = claveYaml.matchEntire(lineas[indice++]) ?: continue
        val (clave, valor) = campo.destructured
        if (clave !in setOf("name", "description")) continue
        val limpio = valor.trim()
        val texto = if (limpio.matches(Regex("""[|>][+-]?(?:\s+#.*)?"""))) {
            val partes = mutableListOf<String>()
            while (indice < lineas.size && (lineas[indice].isBlank() || lineas[indice].first().isWhitespace())) {
                partes.add(lineas[indice++].trim())
            }
            partes.joinToString(if (limpio.startsWith('|')) "\n" else " ")
        } else leerEscalar(limpio)
        if (texto.isNotBlank()) put(clave, texto.trim())
    }
}

private fun leerEscalar(valor: String): String {
    val simple = Regex("""^'((?:''|[^'])*)'\s*(?:#.*)?$""").matchEntire(valor)
    if (simple != null) return simple.groupValues[1].replace("''", "'")
    val doble = Regex("""^("(?:\\.|[^"\\])*")\s*(?:#.*)?$""").matchEntire(valor)
    if (doble != null) {
        val literal = doble.groupValues[1]
        return runCatching { kotlinx.serialization.json.Json.parseToJsonElement(literal) }
            .getOrNull()?.let { (it as? kotlinx.serialization.json.JsonPrimitive)?.content } ?: literal.trim('"')
    }
    return valor.replace(Regex("""\s+#.*$"""), "").takeUnless { it.lowercase() in setOf("null", "~") }.orEmpty()
}

private val estilo = Regex("""(`+)(.+?)\1|(\*{1,3}|(?<!\w)_{1,3}|~~)(?=\S)(.+?)(?<=\S)\3""")

internal fun limpiarEstilo(texto: String): String =
    estilo.replace(texto) { marca -> marca.groups[4]?.value ?: marca.value }.trim()
