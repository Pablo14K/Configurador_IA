package ia.configurador.motor.catalogo

import ia.configurador.motor.modelo.Catalogo
import ia.configurador.motor.modelo.Modelo
import kotlinx.serialization.Serializable

@Serializable
data class ModelosPropios(
    val herramientas: Map<String, List<Modelo>> = emptyMap(),
    val ias: Map<String, List<Modelo>> = emptyMap(),
)

fun combinar(c: Catalogo, propios: ModelosPropios): Catalogo {
    fun modelos(incluidos: List<Modelo>, nuevos: List<Modelo>?): List<Modelo> {
        if (nuevos.isNullOrEmpty()) return incluidos
        return incluidos.associateBy { it.id }.toMutableMap().apply {
            nuevos.forEach { put(it.id, it) }
        }.values.toList()
    }

    return c.copy(
        herramientas = c.herramientas.map { it.copy(modelos = modelos(it.modelos, propios.herramientas[it.id])) },
        ias = c.ias.map { it.copy(modelos = modelos(it.modelos, propios.ias[it.id])) },
    )
}

fun validar(propios: ModelosPropios): List<String> = buildList {
    fun revisar(grupos: Map<String, List<Modelo>>, tipo: String) {
        for ((id, modelos) in grupos) {
            val ids = mutableSetOf<String>()
            for ((indice, modelo) in modelos.withIndex()) {
                val nombre = modelo.id.ifBlank { "modelo ${indice + 1}" }
                val lugar = "«$nombre» en $tipo «$id»"
                if (modelo.id.isBlank()) add("Escribe un identificador para $lugar.")
                else if (!ids.add(modelo.id)) add("El identificador de $lugar está repetido.")
                val niveles = modelo.razonamientos
                if (niveles.isEmpty() || niveles.any { it.isBlank() }) {
                    add("Agrega al menos un nivel de razonamiento y quita los niveles vacíos de $lugar.")
                }
                if (niveles.size != niveles.distinct().size) add("Hay niveles de razonamiento repetidos en $lugar.")
            }
        }
    }
    revisar(propios.herramientas, "la herramienta")
    revisar(propios.ias, "la IA")
}
