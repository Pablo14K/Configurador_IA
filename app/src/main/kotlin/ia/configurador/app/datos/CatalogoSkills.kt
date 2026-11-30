package ia.configurador.app.datos

import ia.configurador.motor.Motor
import ia.configurador.motor.catalogo.CargadorSkills
import ia.configurador.motor.catalogo.ValidadorSkills
import ia.configurador.motor.generadores.ArchivoGenerado
import ia.configurador.motor.generadores.Slug
import ia.configurador.motor.generadores.TipoArchivo
import ia.configurador.motor.importacion.LecturaSkills
import ia.configurador.motor.importacion.LimitesSkills
import ia.configurador.motor.importacion.SkillLeida
import ia.configurador.motor.importacion.UrlsSkills
import ia.configurador.motor.importacion.nombreSkillDisponible
import ia.configurador.motor.modelo.CatalogoSkills
import ia.configurador.motor.modelo.Perfil
import ia.configurador.motor.modelo.SkillCatalogada
import java.io.IOException
import java.text.Normalizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

internal val catalogoSkillsLocal: Result<CatalogoSkills> by lazy {
    runCatching { CargadorSkills.incluido().also { check(ValidadorSkills.validar(it).isEmpty()) } }
}

private val marcas = Regex("\\p{M}+")
private fun normalizarBusqueda(texto: String): String =
    Normalizer.normalize(texto, Normalizer.Form.NFD).replace(marcas, "").lowercase()

/** Busca por título, repositorio, descripción y categoría; con [favoritas] se queda sólo con esos ids. */
internal fun CatalogoSkills.buscarSkills(
    consulta: String, categoria: String?, favoritas: Set<String>? = null,
): List<SkillCatalogada> {
    val busqueda = normalizarBusqueda(consulta.trim())
    val categorias = categorias.associate { it.id to it.titulo }
    return skills.filter { skill ->
        (favoritas == null || skill.id in favoritas) &&
        (categoria == null || skill.categoria == categoria) && (busqueda.isEmpty() ||
            listOf(skill.titulo, skill.repositorio, skill.nombreRepositorio, skill.descripcion, categorias[skill.categoria].orEmpty())
                .any { busqueda in normalizarBusqueda(it) })
    }
}

internal suspend fun descargarSkill(
    red: RedSkills, skill: SkillCatalogada, progreso: (Int, Int) -> Unit = { _, _ -> },
): LecturaSkills {
    val archivos = linkedMapOf<String, ByteArray>()
    val total = skill.archivos.size
    val contexto = currentCoroutineContext()
    for ((indice, archivo) in skill.archivos.withIndex()) {
        contexto.ensureActive()
        progreso(indice, total)
        val bytes = try {
            red.bajar(UrlsSkills.archivo(skill, archivo), LimitesSkills.ARCHIVO)
        } catch (error: IOException) {
            throw error.comoFalloDescarga()
        }
        if (bytes.size.toLong() != archivo.tam) throw FalloDescargaSkill(
            "$SKILL_CAMBIADA. «${archivo.ruta}» tiene un tamaño distinto al revisado. Espera una actualización del catálogo.",
        )
        archivos[archivo.ruta] = bytes
    }
    contexto.ensureActive()
    progreso(total, total)
    val lectura = withContext(Dispatchers.Default) { Motor.skillDesdeDescarga(skill, archivos) }
    if (lectura.skills.isEmpty()) {
        val aviso = lectura.avisos.first()
        throw FalloDescargaSkill("${aviso.mensaje} ${aviso.comoSeArregla}")
    }
    return lectura
}

internal const val AVISO_DETECCION =
    "Aviso: aunque exista una skill para que el texto no parezca de IA, no sirve como garantía: los detectores " +
        "de IA pueden seguir marcándolo."

internal fun zipSkill(skill: SkillCatalogada, leida: SkillLeida): ZipParaDescargar {
    val nombre = leida.skill.nombre
    val archivos = leida.archivos.map { (ruta, bytes) ->
        ArchivoGenerado("$nombre/$ruta", "", TipoArchivo.SKILL_TERCERO, bytes = bytes)
    }
    val origen = """
        Repositorio: ${skill.repositorio}
        Commit: ${skill.commit}
        Licencia: ${skill.licencia}
        Enlace: ${skill.enlace}
    """.trimIndent() + "\n" + if (skill.evadeDeteccion) "\n$AVISO_DETECCION\n" else ""
    return ZipParaDescargar("$nombre.zip", archivos + ArchivoGenerado("ORIGEN.txt", origen, TipoArchivo.SKILL_TERCERO))
}

// El separador doble distingue los nombres asignados por colisión de los ids del catálogo.
private const val SEPARADOR_CATALOGO = "__"

internal fun nombreSkillCatalogoDisponible(base: String, ocupados: Set<String>): String =
    nombreSkillDisponible(base, ocupados, separador = SEPARADOR_CATALOGO)

internal fun SkillCatalogada.estaAgregada(perfil: Perfil): Boolean {
    val nombre = Slug.de(id)
    val prefijo = nombre + SEPARADOR_CATALOGO
    return perfil.skillsTerceros.any {
        it.origen == "Catálogo · $repositorio" && (it.nombre == nombre ||
            (it.nombre.startsWith(prefijo) && (it.nombre.removePrefix(prefijo).toIntOrNull() ?: 0) >= 2))
    }
}
