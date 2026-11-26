package ia.configurador.app.estado

private fun indiceDeSugerencia(texto: List<String>, sugerencia: List<String>): Int =
    texto.windowed(sugerencia.size).indexOfFirst { partes -> partes.map(String::trim) == sugerencia }

internal fun tieneSugerencia(texto: String, sugerencia: String): Boolean =
    sugerencia.isNotBlank() && indiceDeSugerencia(texto.split(','), sugerencia.split(',').map(String::trim)) >= 0

internal fun alternarSugerenciaTexto(texto: String, sugerencia: String): String {
    if (sugerencia.isBlank()) return texto
    val partes = sugerencia.split(',').map(String::trim)
    val restantes = texto.split(',').toMutableList()
    var indice = indiceDeSugerencia(restantes, partes)
    if (indice < 0) {
        return listOf(texto.trim().trimEnd(',').trimEnd(), sugerencia.trim()).filter(String::isNotEmpty).joinToString(", ")
    }
    while (indice >= 0) {
        restantes.subList(indice, indice + partes.size).clear()
        indice = indiceDeSugerencia(restantes, partes)
    }
    return restantes.joinToString(",").trim()
}
