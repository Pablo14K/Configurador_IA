package ia.configurador.app.ui.editor

import ia.configurador.motor.modelo.Catalogo
import ia.configurador.motor.modelo.Categoria

internal fun <T> Catalogo.agruparPorCategoria(
    elementos: List<T>,
    categoriaDe: (T) -> String,
): List<Pair<Categoria, List<T>>> {
    val ordenadas = categorias.sortedBy { it.orden }
    val primera = ordenadas.firstOrNull() ?: return emptyList()
    val porCategoria = elementos.groupBy { categoriaDe(it).ifEmpty { primera.id } }
    return ordenadas.mapNotNull { categoria ->
        porCategoria[categoria.id]?.let { categoria to it }
    }
}
