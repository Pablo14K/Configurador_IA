package ia.configurador.app.datos

import ia.configurador.motor.modelo.CatalogoSkills
import ia.configurador.motor.modelo.SkillCatalogada
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.log10
import kotlinx.serialization.Serializable

/*
 * Filtro del catálogo de skills (pedido del usuario, 01/12/2026): un botón «Filtros» con orden, categorías, mínimos de
 * estrellas y de descargas y sólo favoritas. Se guarda en Ajustes y se puede restablecer.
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

@Serializable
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
 * Busca como [buscarSkills] y aplica el [filtro]: categorías, mínimos (una skill sin el dato no cumple un mínimo mayor
 * que cero) y favoritas, y la ordena según `filtro.orden`.
 */
internal fun CatalogoSkills.filtrarSkills(
    consulta: String, filtro: FiltroSkills, favoritas: Set<String>,
): List<SkillCatalogada> {
    val categoriasValidas = filtro.categorias.filterTo(mutableSetOf()) { id -> categorias.any { it.id == id } }
    val encontradas = buscarSkills(consulta, null, favoritas.takeIf { filtro.soloFavoritas }).filter { skill ->
        (categoriasValidas.isEmpty() || skill.categoria in categoriasValidas) &&
            (filtro.minEstrellas <= 0 || (skill.estrellas ?: -1L) >= filtro.minEstrellas) &&
            (filtro.minDescargas <= 0 || (skill.descargas ?: -1L) >= filtro.minDescargas)
    }
    val porNombre = compareBy<SkillCatalogada> { normalizarTitulo(it.titulo) }
    val comparador = when (filtro.orden) {
        OrdenSkills.RECOMENDADAS -> compareByDescending<SkillCatalogada> { it.puntajeRecomendadas() }.then(porNombre)
        OrdenSkills.ESTRELLAS -> compareByDescending<SkillCatalogada> { it.estrellas ?: -1L }
            .thenByDescending { it.descargas ?: -1L }.then(porNombre)
        OrdenSkills.DESCARGAS -> compareByDescending<SkillCatalogada> { it.descargas ?: -1L }
            .thenByDescending { it.estrellas ?: -1L }.then(porNombre)
        OrdenSkills.NOMBRE -> porNombre
    }
    return encontradas.sortedWith(comparador)
}

private val marcasTitulo = Regex("\\p{M}+")
private fun normalizarTitulo(texto: String): String =
    java.text.Normalizer.normalize(texto, java.text.Normalizer.Form.NFD).replace(marcasTitulo, "").lowercase()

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
