package ia.configurador.motor.reglas

import ia.configurador.motor.modelo.Catalogo
import ia.configurador.motor.modelo.FilaDelegacion
import ia.configurador.motor.modelo.Perfil

internal fun sugerirDelegacion(c: Catalogo, p: Perfil): List<FilaDelegacion> {
    val herramientas = c.herramientas.associateBy { it.id }
    val modelos = c.ias.firstOrNull { it.destino == p.destinoPrincipal }?.modelos.orEmpty()
    // El catálogo no declara tamaños. Sus familias ligeras se identifican por el nombre del modelo.
    val ligeros = setOf("haiku", "luna", "flash", "mini", "nano")
    val lector = modelos.firstOrNull { modelo -> modelo.id.split('-').any { it in ligeros } }
        ?: modelos.minByOrNull { it.contexto ?: Int.MAX_VALUE }

    fun FilaDelegacion.clave() = situacion.trim().lowercase() to quien.trim().lowercase()
    val existentes = p.delegacion.mapTo(mutableSetOf()) { it.clave() }
    return buildList {
        for (seleccion in p.herramientas) {
            val usos = seleccion.usos.ifEmpty { herramientas[seleccion.id]?.usosSugeridos.orEmpty() }
            for (uso in usos) {
                add(FilaDelegacion(uso.caso, seleccion.id, uso.modelo, uso.razonamiento, uso.nota.orEmpty()))
            }
        }
        if (lector != null) {
            add(FilaDelegacion("Buscar y leer archivos", "Agente de lectura", lector.id, lector.razonamientos.firstOrNull().orEmpty()))
        }
        add(FilaDelegacion("Diseño, decisiones, revisión, commit y entrega", "director"))
    }.filter { existentes.add(it.clave()) }
}
