package ia.configurador.motor.reglas

import ia.configurador.motor.modelo.Catalogo
import ia.configurador.motor.modelo.Perfil
import ia.configurador.motor.modelo.TipoOpcion
import ia.configurador.motor.seguridad.ControlSeguridad
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive

internal data class PerfilRevisado(
    val perfil: Perfil,
    val variablesOmitidas: Set<String>,
    val avisos: List<Aviso>,
)

internal fun avisoSeguridad(omision: String, vararg textos: String?): Aviso? {
    val hallazgos = textos.filterNotNull().flatMap(ControlSeguridad::revisar).distinct()
    return if (hallazgos.isEmpty()) null else Aviso("$omision ${hallazgos.joinToString(" ") { it.mensaje }}")
}

internal fun revisarPerfil(c: Catalogo, p: Perfil): PerfilRevisado {
    val avisos = mutableListOf<Aviso>()
    fun marcado(omision: String, vararg textos: String?): Boolean {
        val aviso = avisoSeguridad(omision, *textos) ?: return false
        avisos.add(aviso)
        return true
    }

    val opciones = c.modulos.flatMap { it.opciones }.associateBy { it.id }
    val secciones = c.secciones.associateBy { it.id }
    val herramientasCatalogo = c.herramientas.associateBy { it.id }
    val nombre = p.nombre.takeUnless { marcado("Se omitió el nombre del perfil.", it) } ?: "Configuración"
    val descripcion = p.descripcion.takeUnless { marcado("Se omitió la descripción del perfil.", it) }.orEmpty()
    val porques = p.porques.filterNot { (id, porque) ->
        val titulo = opciones[id]?.let { " de «${it.titulo}»" }.orEmpty()
        marcado("Se omitió el porqué personalizado$titulo.", porque)
    }
    val variables = p.variables.filterNot { (clave, valor) ->
        marcado("Se omitió una clave de variable.", clave) ||
            marcado("Se omitió el valor de la variable «$clave».", valor)
    }
    val selecciones = p.selecciones.mapValues { (id, valor) ->
        val opcion = opciones[id]
        if (opcion?.tipo == TipoOpcion.TEXTO && valor is JsonPrimitive && valor.isString &&
            marcado("Se omitió la selección de texto de «${opcion.titulo}».", valor.content)
        ) JsonNull else valor
    }
    val ediciones = p.ediciones.filterNot { (id, edicion) ->
        val titulo = secciones[id]?.let { " de «${it.titulo}»" }.orEmpty()
        marcado("Se omitió la edición$titulo.", edicion)
    }
    val prioridades = p.prioridades.filterIndexed { i, prioridad ->
        !marcado("Se omitió la prioridad ${i + 1}.", prioridad)
    }
    val delegacion = p.delegacion.filterIndexed { i, fila ->
        !marcado("Se omitió la fila ${i + 1} de delegación.",
            fila.situacion, fila.quien, fila.modelo, fila.razonamiento, fila.nota)
    }
    val herramientas = p.herramientas.mapIndexed { i, herramienta ->
        val titulo = herramientasCatalogo[herramienta.id]?.let { "«${it.nombre}»" } ?: "la herramienta ${i + 1}"
        herramienta.copy(
            notas = herramienta.notas.takeUnless { marcado("Se omitieron las notas de $titulo.", it) }.orEmpty(),
            modeloFijo = herramienta.modeloFijo?.takeUnless { marcado("Se omitió el modelo fijo de $titulo.", it) },
            razonamientoFijo = herramienta.razonamientoFijo?.takeUnless {
                marcado("Se omitió el razonamiento fijo de $titulo.", it)
            },
            usos = herramienta.usos.filterIndexed { j, uso ->
                !marcado("Se omitió la fila ${j + 1} de usos de $titulo.",
                    uso.caso, uso.modelo, uso.razonamiento, uso.nota)
            },
        )
    }
    val reglasPropias = p.reglasPropias.mapIndexedNotNull { i, regla ->
        if (marcado("Se omitió la regla propia ${i + 1}.", regla.id, regla.seccion)) return@mapIndexedNotNull null
        val titulo = "Regla propia «${regla.id}»"
        val porqueVisible = regla.porque.takeIf { p.exportacion.incluirPorques }
        if (marcado("$titulo excluida.", listOfNotNull(regla.texto, porqueVisible).joinToString("\n"))) {
            null
        } else if (porqueVisible == null && marcado("Se omitió el porqué de la regla propia «${regla.id}».", regla.porque)) {
            regla.copy(porque = null)
        } else regla
    }
    val perfil = p.copy(
        nombre = nombre, descripcion = descripcion, porques = porques, variables = variables, selecciones = selecciones,
        ediciones = ediciones, prioridades = prioridades, delegacion = delegacion, herramientas = herramientas,
        reglasPropias = reglasPropias,
    )
    return PerfilRevisado(perfil, p.variables.keys - variables.keys, avisos.toList())
}
