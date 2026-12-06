package ia.configurador.app.datos

import ia.configurador.motor.modelo.CatalogoSkills
import ia.configurador.motor.modelo.SkillCatalogada
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.log10

/*
 * Filtro del catálogo de skills (pedido del usuario, 01/12/2026): un botón «Filtros» con orden, categorías, mínimos de
 * estrellas y de descargas y sólo favoritas. Dura lo que la sesión: al cerrar y abrir la app vuelve a lo de fábrica.
 */

enum class OrdenSkills(val etiqueta: String, val explicacion: String) {
    RECOMENDADAS(
        "Recomendadas",
        "Primero las que suman más estrellas y más descargas a la vez (las dos cuentan lo mismo, en escala logarítmica).",
    ),
    ESTRELLAS("Más estrellas", "Por las estrellas del repositorio de origen."),
    DESCARGAS("Más descargas", "Por las instalaciones que registra skills.sh; las que no tienen datos van al final."),
    NOMBRE("Nombre", "En orden alfabético."),
}

data class FiltroSkills(
    val orden: OrdenSkills = OrdenSkills.RECOMENDADAS,
    /** Ids de categorías; vacío = todas. */
    val categorias: Set<String> = emptySet(),
    val minEstrellas: Long = 0,
    val minDescargas: Long = 0,
    val soloFavoritas: Boolean = false,
) {
    /** Cuántos ajustes difieren de los de fábrica (para el número del botón «Filtros»). */
    val activos: Int
        get() = listOf(
            orden != OrdenSkills.RECOMENDADAS, categorias.isNotEmpty(), minEstrellas > 0, minDescargas > 0, soloFavoritas,
        ).count { it }

    /** Cuántos ajustes recortan la lista (el orden no deja skills afuera). */
    val recortan: Boolean
        get() = categorias.isNotEmpty() || minEstrellas > 0 || minDescargas > 0 || soloFavoritas
}

/** Pasos de los deslizadores de mínimos (escala casi logarítmica: así se llega rápido de 10 a 100 000). */
val PASOS_ESTRELLAS: List<Long> = listOf(0, 10, 50, 100, 500, 1_000, 5_000, 10_000, 50_000, 100_000)
val PASOS_DESCARGAS: List<Long> = listOf(0, 10, 100, 500, 1_000, 5_000, 10_000, 50_000, 100_000, 500_000, 1_000_000)

/** Puntaje de «Recomendadas»: estrellas y descargas pesan igual, en escala logarítmica, para que ninguna tape a la otra. */
fun SkillCatalogada.puntajeRecomendadas(): Double =
    log10(1.0 + (estrellas ?: 0L)) + log10(1.0 + (descargas ?: 0L))

/**
 * Lo que la búsqueda y el orden necesitan de cada skill, calculado una sola vez por catálogo: el catálogo no tiene tope de
 * skills (pedido del usuario, 06/12/2026), así que al escribir en el buscador sólo se compara texto ya normalizado.
 */
internal class IndiceSkills(val catalogo: CatalogoSkills) {
    /** Título, repositorio, nombre del repositorio, descripción y categoría sin tildes ni mayúsculas, separados. */
    val textos: Array<String>
    val titulos: Array<String>
    val puntajes: DoubleArray

    init {
        val categorias = catalogo.categorias.associate { it.id to it.titulo }
        val skills = catalogo.skills
        textos = Array(skills.size) { i ->
            val s = skills[i]
            listOf(s.titulo, s.repositorio, s.nombreRepositorio, s.descripcion, categorias[s.categoria].orEmpty())
                .joinToString(SEPARADOR) { normalizarBusqueda(it) }
        }
        titulos = Array(skills.size) { normalizarBusqueda(skills[it].titulo) }
        puntajes = DoubleArray(skills.size) { skills[it].puntajeRecomendadas() }
    }
}

/** No se puede escribir en el buscador: así una búsqueda nunca une el final de un campo con el principio del siguiente. */
private const val SEPARADOR = "\u0000"

@Volatile private var ultimoIndice: IndiceSkills? = null

/** El índice del catálogo (se guarda el último: todas las pantallas comparten el mismo catálogo activo). */
internal fun CatalogoSkills.indice(): IndiceSkills =
    ultimoIndice?.takeIf { it.catalogo === this } ?: IndiceSkills(this).also { ultimoIndice = it }

/**
 * Busca como [buscarSkills] (título, repositorio, descripción y categoría) y aplica el [filtro]: categorías, mínimos (una
 * skill sin el dato no cumple un mínimo mayor que cero) y favoritas, y la ordena según `filtro.orden`.
 */
internal fun CatalogoSkills.filtrarSkills(
    consulta: String, filtro: FiltroSkills, favoritas: Set<String>,
): List<SkillCatalogada> {
    val indice = indice()
    val busqueda = normalizarBusqueda(consulta.trim()).replace(SEPARADOR, "")
    val categoriasValidas = filtro.categorias.filterTo(mutableSetOf()) { id -> categorias.any { it.id == id } }
    val elegidas = skills.indices.filter { i ->
        val skill = skills[i]
        (!filtro.soloFavoritas || skill.id in favoritas) &&
            (categoriasValidas.isEmpty() || skill.categoria in categoriasValidas) &&
            (filtro.minEstrellas <= 0 || (skill.estrellas ?: -1L) >= filtro.minEstrellas) &&
            (filtro.minDescargas <= 0 || (skill.descargas ?: -1L) >= filtro.minDescargas) &&
            (busqueda.isEmpty() || busqueda in indice.textos[i])
    }
    val porNombre = compareBy<Int> { indice.titulos[it] }
    val comparador = when (filtro.orden) {
        OrdenSkills.RECOMENDADAS -> compareByDescending<Int> { indice.puntajes[it] }.then(porNombre)
        OrdenSkills.ESTRELLAS -> compareByDescending<Int> { skills[it].estrellas ?: -1L }
            .thenByDescending { skills[it].descargas ?: -1L }.then(porNombre)
        OrdenSkills.DESCARGAS -> compareByDescending<Int> { skills[it].descargas ?: -1L }
            .thenByDescending { skills[it].estrellas ?: -1L }.then(porNombre)
        OrdenSkills.NOMBRE -> porNombre
    }
    return elegidas.sortedWith(comparador).map { skills[it] }
}

private val simbolos = DecimalFormatSymbols(Locale.forLanguageTag("es"))
private fun decimal(patron: String) = DecimalFormat(patron, simbolos)

/** «950», «1,2 mil», «12 mil», «1,2 M»: para la tarjeta y los deslizadores. */
fun cantidadCorta(n: Long): String = when {
    n < 1_000 -> n.toString()
    n < 10_000 -> "${decimal("0.#").format(n / 1_000.0)} mil"
    n < 1_000_000 -> "${n / 1_000} mil"
    n < 10_000_000 -> "${decimal("0.#").format(n / 1_000_000.0)} M"
    else -> "${n / 1_000_000} M"
}

/** «1.191.561»: para leer en voz alta o en detalle. */
fun cantidadCompleta(n: Long): String = decimal("#,##0").format(n)
