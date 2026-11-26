package ia.configurador.motor.reglas

import ia.configurador.motor.modelo.Catalogo
import ia.configurador.motor.modelo.Perfil
import ia.configurador.motor.modelo.ReglaPropia
import ia.configurador.motor.modelo.TipoOpcion
import ia.configurador.motor.seguridad.ControlSeguridad
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive

internal data class PerfilRevisado(
    val perfil: Perfil,
    val variablesOmitidas: Set<String>,
    val avisos: List<Aviso>,
)

private val campoReglasPropias = LugarAviso.Campo("reglasPropias")

internal fun avisoSeguridad(titulo: String, lugar: LugarAviso, vararg textos: String?): Aviso? {
    val hallazgos = textos.filterNotNull().flatMap(ControlSeguridad::revisar).distinct()
    if (hallazgos.isEmpty()) return null
    val citas = hallazgos.map { hallazgo ->
        val texto = hallazgo.fragmento
        val corto = if (texto.length <= 60) texto else texto.take(59).trimEndSurrogate() + "…"
        "«$corto»"
    }.distinct().joinToString(", ")
    val cambio = if (lugar == LugarAviso.Campo("nombre")) "El nombre en la exportación pasó a ser «Configuración»."
    else "La exportación quedó sin ${titulo.removePrefix("Se omitió ").removePrefix("Se omitieron ")}."
    return Aviso(
        Gravedad.ERROR, CategoriaAviso.SEGURIDAD, titulo,
        "$cambio Se detectó este texto: $citas.",
        hallazgos.map { it.motivo }.distinct().joinToString(" ") + " La app excluye ese tipo de pedidos.",
        "Reescríbelo describiendo cómo quieres que trabaje la IA, sin pedirle que se salte ninguna regla de seguridad.",
        lugar,
    )
}

private fun String.trimEndSurrogate(): String = if (lastOrNull()?.isHighSurrogate() == true) dropLast(1) else this

private fun avisoReglaPropia(regla: ReglaPropia, incluirPorque: Boolean): Aviso? {
    val titulo = "Se omitió una regla propia"
    val identificadorMarcado = avisoSeguridad(titulo, campoReglasPropias, regla.id)
    if (identificadorMarcado != null) return identificadorMarcado.copy(
        comoSeArregla = "Borra la regla y agrégala de nuevo para que la app le asigne un identificador válido.",
    )
    val seccionMarcada = avisoSeguridad(titulo, campoReglasPropias, regla.seccion)
    if (seccionMarcada != null) return seccionMarcada.copy(comoSeArregla = "Edita la regla y elige una sección disponible.")
    return avisoSeguridad(
        titulo, campoReglasPropias, listOfNotNull(regla.texto, regla.porque.takeIf { incluirPorque }).joinToString("\n"),
    )
}

internal fun revisarPerfil(c: Catalogo, p: Perfil): PerfilRevisado {
    val avisos = mutableListOf<Aviso>()
    fun marcado(titulo: String, lugar: LugarAviso, vararg textos: String?): Boolean {
        val aviso = avisoSeguridad(titulo, lugar, *textos) ?: return false
        avisos.add(aviso)
        return true
    }

    val opciones = c.modulos.flatMap { it.opciones }.associateBy { it.id }
    val secciones = c.secciones.associateBy { it.id }
    val herramientasCatalogo = c.herramientas.associateBy { it.id }
    val nombre = p.nombre.takeUnless { marcado("Se omitió el nombre del perfil", LugarAviso.Campo("nombre"), it) } ?: "Configuración"
    val descripcion = p.descripcion.takeUnless { marcado("Se omitió la descripción del perfil", LugarAviso.Campo("descripcion"), it) }.orEmpty()
    val porques = p.porques.filterNot { (id, porque) ->
        val titulo = opciones[id]?.let { " de «${it.titulo}»" }.orEmpty()
        marcado("Se omitió el porqué personalizado$titulo", LugarAviso.Opcion(id), porque)
    }
    val variables = p.variables.filterNot { (clave, valor) ->
        marcado("Se omitió una clave de variable", LugarAviso.Campo("variables"), clave) ||
            marcado("Se omitió el valor de la variable «$clave»", LugarAviso.Campo("variables"), valor)
    }
    val selecciones = p.selecciones.mapValues { (id, valor) ->
        val opcion = opciones[id]
        if (opcion?.tipo == TipoOpcion.TEXTO && valor is JsonPrimitive && valor.isString &&
            marcado("Se omitió la selección de texto de «${opcion.titulo}»", LugarAviso.Opcion(id), valor.content)
        ) JsonNull else valor
    }
    val ediciones = p.ediciones.filterNot { (id, edicion) ->
        val titulo = secciones[id]?.let { " de «${it.titulo}»" }.orEmpty()
        marcado("Se omitió la edición$titulo", LugarAviso.Seccion(id), edicion)
    }
    val prioridades = p.prioridades.filterIndexed { i, prioridad ->
        !marcado("Se omitió la prioridad ${i + 1}", LugarAviso.Campo("prioridades"), prioridad)
    }
    val delegacion = p.delegacion.filterIndexed { i, fila ->
        !marcado("Se omitió la fila ${i + 1} de delegación", LugarAviso.Campo("delegacion"),
            fila.situacion, fila.quien, fila.modelo, fila.razonamiento, fila.nota)
    }
    val herramientas = p.herramientas.mapIndexed { i, herramienta ->
        val titulo = herramientasCatalogo[herramienta.id]?.let { "«${it.nombre}»" } ?: "la herramienta ${i + 1}"
        val lugar = LugarAviso.Herramienta(herramienta.id)
        herramienta.copy(
            notas = herramienta.notas.takeUnless { marcado("Se omitieron las notas de $titulo", lugar, it) }.orEmpty(),
            modeloFijo = herramienta.modeloFijo?.takeUnless { marcado("Se omitió el modelo fijo de $titulo", lugar, it) },
            razonamientoFijo = herramienta.razonamientoFijo?.takeUnless {
                marcado("Se omitió el razonamiento fijo de $titulo", lugar, it)
            },
            usos = herramienta.usos.filterIndexed { j, uso ->
                !marcado("Se omitió la fila ${j + 1} de usos de $titulo", lugar,
                    uso.caso, uso.modelo, uso.razonamiento, uso.nota)
            },
        )
    }
    val reglasPropias = p.reglasPropias.mapNotNull { regla ->
        val aviso = avisoReglaPropia(regla, p.exportacion.incluirPorques)
        when {
            aviso != null -> {
                avisos.add(aviso)
                null
            }
            !p.exportacion.incluirPorques && marcado("Se omitió el porqué de una regla propia", campoReglasPropias, regla.porque) ->
                regla.copy(porque = null)
            else -> regla
        }
    }
    val perfil = p.copy(
        nombre = nombre, descripcion = descripcion, porques = porques, variables = variables, selecciones = selecciones,
        ediciones = ediciones, prioridades = prioridades, delegacion = delegacion, herramientas = herramientas,
        reglasPropias = reglasPropias,
    )
    return PerfilRevisado(perfil, p.variables.keys - variables.keys, avisos.toList())
}
