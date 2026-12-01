package ia.configurador.motor.importacion

import ia.configurador.motor.catalogo.commitSkill
import ia.configurador.motor.catalogo.repositorioSkillValido
import ia.configurador.motor.modelo.ArchivoCatalogado
import ia.configurador.motor.modelo.SkillCatalogada

object UrlsSkills {
    const val HOST = "raw.githubusercontent.com"
    val HOSTS: Set<String> = FuenteSkill.entries.map { it.hostArchivos }.toSet()

    fun archivo(skill: SkillCatalogada, archivo: ArchivoCatalogado): String {
        val fuente = requireNotNull(FuenteSkill.de(skill.fuente))
        require(repositorioSkillValido(fuente, skill.repositorio) && commitSkill.matches(skill.commit))
        require(skill.ruta.isEmpty() || rutaSkill(skill.ruta) == skill.ruta)
        require(rutaSkill(archivo.ruta) == archivo.ruta)
        val segmentos = buildList {
            addAll(skill.repositorio.split('/'))
            addAll(fuente.rutaArchivos)
            add(skill.commit)
            if (skill.ruta.isNotEmpty()) addAll(skill.ruta.split('/'))
            addAll(archivo.ruta.split('/'))
        }
        return segmentos.joinToString("/", prefix = "https://${fuente.hostArchivos}/", transform = ::codificar)
    }

    private fun codificar(segmento: String): String = buildString {
        val hex = "0123456789ABCDEF"
        for (byte in segmento.encodeToByteArray()) {
            val valor = byte.toInt() and 0xff
            val caracter = valor.toChar()
            if (caracter in 'a'..'z' || caracter in 'A'..'Z' || caracter in '0'..'9' || caracter in "-._~") {
                append(caracter)
            } else {
                append('%').append(hex[valor shr 4]).append(hex[valor and 15])
            }
        }
    }
}

internal enum class FuenteSkill(
    val id: String,
    val hostPagina: String,
    val hostArchivos: String = hostPagina,
    val rutaArchivos: List<String> = emptyList(),
) {
    GITHUB("github", "github.com", UrlsSkills.HOST),
    GITLAB("gitlab", "gitlab.com", rutaArchivos = listOf("-", "raw")),
    CODEBERG("codeberg", "codeberg.org", rutaArchivos = listOf("raw", "commit")),
    HUGGING_FACE("huggingface", "huggingface.co", rutaArchivos = listOf("resolve"));

    companion object {
        fun de(id: String): FuenteSkill? = entries.firstOrNull { it.id == id }
    }
}
