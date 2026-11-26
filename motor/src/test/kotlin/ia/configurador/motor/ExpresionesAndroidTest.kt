package ia.configurador.motor

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Las pruebas corren sobre el Java de la computadora, pero en el teléfono las expresiones regulares las interpreta ICU,
 * que rechaza construcciones que Java acepta (la 0.4.0 falló en Android por un «}» sin escapar). Esta prueba revisa
 * cada expresión literal del código de la app y del motor con las reglas de ICU que Java no exige.
 */
class ExpresionesAndroidTest {
    private val literal = Regex("(?:Regex|toRegex|Pattern\\.compile)\\(\\s*(\"\"\"(.*?)\"\"\"|\"((?:\\\\.|[^\"\\\\])*)\")", RegexOption.DOT_MATCHES_ALL)

    @Test
    fun `expresiones regulares validas tambien en Android`() {
        val carpetas = listOf(File("src/main/kotlin"), File("../app/src/main/kotlin"))
        val problemas = mutableListOf<String>()
        for (archivo in carpetas.flatMap { it.walkTopDown().filter { f -> f.extension == "kt" }.toList() }) {
            val texto = archivo.readText()
            for (m in literal.findAll(texto)) {
                val patron = m.groupValues[2].ifEmpty { desescapar(m.groupValues[3]) }
                problemaIcu(patron)?.let { problemas += "${archivo.path}: «$patron» → $it" }
            }
        }
        assertTrue(problemas.isEmpty(), problemas.joinToString("\n"))
    }

    @Test
    fun `detecta construcciones que ICU rechaza`() {
        assertTrue(problemaIcu("""\{\{([^{}]+)}}""") != null)
        assertTrue(problemaIcu("(?U)\\w+") != null)
        assertTrue(problemaIcu("\\p{javaLowerCase}") != null)
        assertTrue(problemaIcu("""\{\{([^{}]+)\}\}""") == null)
        assertTrue(problemaIcu("#{1,6}|a{2}|b{3,}") == null)
        assertTrue(problemaIcu("\\p{M}+|[\\p{L}\\p{N}]") == null)
    }

    private fun desescapar(s: String) = s.replace("\\\\", "\u0000").replace("\\\"", "\"").replace("\\$", "$")
        .replace("\\n", "\n").replace("\\t", "\t").replace("\u0000", "\\")

    /** Devuelve el problema o null. Llaves sueltas fuera de un cuantificador, `(?U)` y clases propias de Java. */
    private fun problemaIcu(p: String): String? {
        if ("(?U)" in p) return "ICU no admite la bandera (?U)"
        if (Regex("\\\\p\\{(?:java|Is)").containsMatchIn(p)) return "clase de caracteres propia de Java"
        var i = 0
        var enClase = 0
        while (i < p.length) {
            val c = p[i]
            when {
                c == '\\' -> {
                    // \p{…}, \P{…}, \x{…} y \N{…} llevan llaves propias: se saltan enteras.
                    if (i + 2 < p.length && p[i + 1] in "pPxN" && p[i + 2] == '{') {
                        val cierre = p.indexOf('}', i + 3)
                        if (cierre < 0) return "propiedad sin cerrar en la posición $i"
                        i = cierre
                    } else {
                        i++
                    }
                }
                c == '[' -> enClase++
                c == ']' && enClase > 0 -> enClase--
                enClase == 0 && c == '{' -> {
                    val cuantificador = Regex("\\{\\d+(?:,\\d*)?\\}").matchAt(p, i)
                    if (cuantificador == null) return "«{» sin escapar en la posición $i"
                    i += cuantificador.value.length - 1
                }
                enClase == 0 && c == '}' -> return "«}» sin escapar en la posición $i"
            }
            i++
        }
        return null
    }
}
