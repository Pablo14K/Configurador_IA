package ia.configurador.motor.importacion

import ia.configurador.motor.catalogo.commitGitHub
import ia.configurador.motor.catalogo.repositorioSkillValido
import ia.configurador.motor.modelo.ArchivoCatalogado
import ia.configurador.motor.modelo.SkillCatalogada

object UrlsSkills {
    const val HOST = "raw.githubusercontent.com"

    fun archivo(skill: SkillCatalogada, archivo: ArchivoCatalogado): String {
        require(repositorioSkillValido(skill.repositorio) && commitGitHub.matches(skill.commit))
        require(skill.ruta.isEmpty() || rutaSkill(skill.ruta) == skill.ruta)
        require(rutaSkill(archivo.ruta) == archivo.ruta)
        val segmentos = buildList {
            addAll(skill.repositorio.split('/'))
            add(skill.commit)
            if (skill.ruta.isNotEmpty()) addAll(skill.ruta.split('/'))
            addAll(archivo.ruta.split('/'))
        }
        return segmentos.joinToString("/", prefix = "https://$HOST/", transform = ::codificar)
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
