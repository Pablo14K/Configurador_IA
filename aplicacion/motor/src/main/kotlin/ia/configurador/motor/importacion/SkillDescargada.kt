package ia.configurador.motor.importacion

import ia.configurador.motor.catalogo.hashSkill
import ia.configurador.motor.catalogo.problemaLimitesSkill
import ia.configurador.motor.catalogo.rutasCatalogadasValidas
import ia.configurador.motor.generadores.Slug
import ia.configurador.motor.modelo.SkillCatalogada
import ia.configurador.motor.modelo.SkillTercero
import ia.configurador.motor.reglas.Aviso
import ia.configurador.motor.reglas.CategoriaAviso
import ia.configurador.motor.reglas.Gravedad
import java.security.MessageDigest

/** Conserva el origen de las skills de GitHub que ya están guardadas en perfiles. */
fun SkillCatalogada.origenCatalogo(): String =
    if (fuente == "github") "Catálogo · $repositorio" else "Catálogo · $fuente/$repositorio"

internal fun leerSkillDescargada(skill: SkillCatalogada, archivos: Map<String, ByteArray>): LecturaSkills {
    fun error(titulo: String, motivo: String, categoria: CategoriaAviso = CategoriaAviso.ARCHIVO) =
        LecturaSkills(emptyList(), emptyList(), listOf(Aviso(
            Gravedad.ERROR, categoria, titulo, "No se guardó la skill.", motivo,
            "Vuelve a intentarlo cuando se actualice el catálogo.", ubicacionSkills,
        )))

    val nombre = Slug.de(skill.id)
    if (!nombreSkillValido(nombre) || skill.archivos.isEmpty() || !rutasCatalogadasValidas(skill)) {
        return error("La skill tiene rutas inválidas", "La carpeta o los archivos del catálogo no son válidos.")
    }
    problemaLimitesSkill(skill)?.let { return error("La skill supera el límite de tamaño", it, CategoriaAviso.LIMITE) }

    fun cambio(motivo: String) = error("El archivo cambió desde la revisión: no se instala", motivo)
    val sha256 = MessageDigest.getInstance("SHA-256")
    val verificados = linkedMapOf<String, ByteArray>()
    for (declarado in skill.archivos) {
        val bytes = archivos[declarado.ruta]
            ?: return cambio("Falta «${declarado.ruta}» en la descarga.")
        if (bytes.size.toLong() != declarado.tam || !hashSkill.matches(declarado.sha256) ||
            !sha256.digest(bytes).toHexString().equals(declarado.sha256, ignoreCase = true)
        ) return cambio("«${declarado.ruta}» no coincide con el tamaño o el SHA-256 revisado.")
        verificados[declarado.ruta] = bytes
    }
    if (archivos.size != verificados.size) return cambio("La descarga contiene archivos que no figuran en el catálogo.")

    val aviso = revisarArchivosSkill(nombre, verificados) ?: avisoTextoSkill(nombre, "descripción", skill.descripcion)
    if (aviso != null) {
        return LecturaSkills(emptyList(), emptyList(), listOf(aviso.copy(
            gravedad = Gravedad.ERROR, comoSeArregla = "Elige otra skill o espera una nueva revisión del catálogo.",
        )))
    }

    val scripts = contarScriptsSkill(verificados)
    val traeScripts = skill.traeScripts || scripts > 0
    val leida = SkillTercero(nombre, skill.descripcion, skill.origenCatalogo(),
        verificados.keys.toList(), traeScripts = traeScripts, evadeDeteccion = skill.evadeDeteccion)
    return LecturaSkills(listOf(SkillLeida(leida, verificados)), emptyList(),
        if (traeScripts) listOf(avisoScriptsSkill(nombre, scripts)) else emptyList())
}
