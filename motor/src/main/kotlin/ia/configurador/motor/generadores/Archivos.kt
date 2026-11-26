package ia.configurador.motor.generadores

import ia.configurador.motor.reglas.Aviso
import ia.configurador.motor.reglas.ConfiguracionResuelta
import java.text.Normalizer

data class ArchivoGenerado(
    val ruta: String,
    val contenido: String,
    val tipo: TipoArchivo,
    val ejecutable: Boolean = false,
    val bytes: ByteArray? = null,
)

enum class TipoArchivo { REGLAS, HERRAMIENTA, INSTALADOR, GUIA, SCRIPT, FRAGMENTO, PERFIL, CONTINUACION, SKILL_TERCERO }

data class Exportacion(
    val archivos: List<ArchivoGenerado>,
    val avisos: List<Aviso>,
    val tokensPorArchivo: Map<String, Int>,
    val resueltas: Map<String, ConfiguracionResuelta>,
    val avisosPorArchivo: Map<String, List<AvisoArchivo>> = emptyMap(),
)

data class AvisoArchivo(val aviso: Aviso, val cantidadOmitida: Int = 0)

object Slug {
    fun de(nombre: String): String = Normalizer.normalize(nombre, Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "")
        .lowercase()
        .replace(Regex("[^a-z0-9]+"), "_")
        .trim('_')
        .take(40)
        .trimEnd('_')
        .ifEmpty { "configuracion" }
}

object EstimadorTokens {
    fun estimar(texto: String): Int = texto.length / 4 + if (texto.length % 4 == 0) 0 else 1
}

internal fun rutaRelativa(ruta: String): Boolean =
    ruta.split('/').all { parte ->
        parte.isNotEmpty() && parte != "." && parte != ".." &&
            parte.none { it.isISOControl() || it in "\\:*?\"<>|" }
    }
