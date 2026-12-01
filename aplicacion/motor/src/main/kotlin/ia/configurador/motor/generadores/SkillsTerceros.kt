package ia.configurador.motor.generadores

import ia.configurador.motor.importacion.LimitesSkills
import ia.configurador.motor.importacion.avisoArchivoSkill
import ia.configurador.motor.importacion.avisoTextoSkill
import ia.configurador.motor.importacion.nombreSkillDisponible
import ia.configurador.motor.importacion.nombreSkillValido
import ia.configurador.motor.importacion.revisarArchivosSkill
import ia.configurador.motor.importacion.rutasSkillCompatibles
import ia.configurador.motor.importacion.textoUtf8
import ia.configurador.motor.modelo.Perfil
import ia.configurador.motor.modelo.SkillTercero
import ia.configurador.motor.reglas.Aviso
import ia.configurador.motor.reglas.CategoriaAviso
import ia.configurador.motor.reglas.Gravedad
import ia.configurador.motor.reglas.LugarAviso

const val CARPETA_SKILLS_CLAUDE = ".claude/skills"
const val CARPETA_SKILLS_TERCEROS = "skills_terceros"

internal data class SkillExportada(val skill: SkillTercero, val archivos: List<ArchivoGenerado>) {
    fun vaEn(carpeta: String): Boolean = archivos.any { it.ruta.startsWith("$carpeta/") }
}

internal fun skillsExportadas(
    perfil: Perfil,
    slug: String,
    carpetas: Set<String>,
    archivosTerceros: Map<String, Map<String, ByteArray>>,
    avisos: MutableList<Aviso>,
): Map<String, SkillExportada> = buildMap {
    if (carpetas.isEmpty()) return@buildMap
    val ocupados = perfil.skillsTerceros.mapTo(mutableSetOf()) { it.nombre }
    val excluidos = perfil.exportacion.excluidos.toSet()
    var cantidad = 0
    var total = 0L
    for (skill in perfil.skillsTerceros.distinctBy { it.nombre }.filter { it.incluirEnZip }) {
        val nombre = skill.nombre
        val archivos = archivosTerceros[nombre].orEmpty()
        if (archivos.isEmpty() || !archivos.keys.containsAll(skill.archivos)) {
            avisos.add(Aviso(Gravedad.ADVERTENCIA, CategoriaAviso.ARCHIVO,
                "No se encontraron los archivos de \"$nombre\": vuelve a subirla",
                "La skill quedó fuera del ZIP.", "Faltan archivos de la carga en este perfil.",
                "Vuelve a subir la skill desde Módulos.", LugarAviso.Opcion("terceros.lista")))
            continue
        }
        if (!nombreSkillValido(nombre) || !rutasSkillCompatibles(archivos.keys)) {
            avisos.add(avisoArchivoSkill("Se omitió la skill «$nombre»", "La skill quedó fuera del ZIP.",
                "El nombre o alguna de sus rutas no es válido."))
            continue
        }
        val nombreZip = if (CARPETA_SKILLS_CLAUDE in carpetas && nombre == slug) nombreSkillDisponible(nombre, ocupados)
            else nombre
        val rutasIncluidas = archivos.keys.filter { ruta -> carpetas.any { "$it/$nombreZip/$ruta" !in excluidos } }
        if (rutasIncluidas.isEmpty()) continue
        val tamano = archivos.values.sumOf { it.size.toLong() }
        val exceso = LimitesSkills.exceso(cantidad + archivos.size, total + tamano)
            ?: "Se admiten hasta 2 MB por archivo.".takeIf { archivos.values.any { it.size > LimitesSkills.ARCHIVO } }
            ?: "Se admiten hasta 20 skills.".takeIf { size >= LimitesSkills.SKILLS }
        if (exceso != null) {
            avisos.add(avisoArchivoSkill("Se omitió la skill «$nombre»", "La skill quedó fuera del ZIP.", exceso, CategoriaAviso.LIMITE))
            continue
        }
        val aviso = revisarArchivosSkill(nombre, archivos) ?: avisoTextoSkill(nombre, "descripción", skill.descripcion)
        if (aviso != null) {
            avisos.add(aviso)
            continue
        }
        if (nombreZip != nombre) {
            avisos.add(Aviso(
                Gravedad.INFORMACION, CategoriaAviso.ARCHIVO, "Se renombró la skill «$nombre»",
                "La skill se incluyó como «$nombreZip».", "La skill principal ya usa el nombre «$nombre».",
                "Busca la skill de terceros con su nuevo nombre dentro del ZIP.", LugarAviso.Opcion("terceros.lista"),
            ))
        }
        val generados = archivos.flatMap { (ruta, bytes) ->
            val texto = textoUtf8(bytes)
            carpetas.mapNotNull { carpeta ->
                val completa = "$carpeta/$nombreZip/$ruta"
                if (completa in excluidos) null
                else ArchivoGenerado(completa, texto.orEmpty(), TipoArchivo.SKILL_TERCERO, bytes = bytes.takeIf { texto == null })
            }
        }
        put(nombre, SkillExportada(skill.copy(nombre = nombreZip, archivos = rutasIncluidas), generados))
        cantidad += archivos.size
        total += tamano
    }
}
