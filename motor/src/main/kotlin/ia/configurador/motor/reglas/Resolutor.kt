package ia.configurador.motor.reglas

import ia.configurador.motor.catalogo.acepta
import ia.configurador.motor.catalogo.titulosReferencias
import ia.configurador.motor.generadores.Slug
import ia.configurador.motor.modelo.Catalogo
import ia.configurador.motor.modelo.Fragmento
import ia.configurador.motor.modelo.Obligacion
import ia.configurador.motor.modelo.Perfil
import ia.configurador.motor.modelo.Seccion
import ia.configurador.motor.modelo.TipoOpcion
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull

data class ConfiguracionResuelta(
    val secciones: List<SeccionResuelta>,
    val conflictos: List<Conflicto>,
    val faltantes: List<Faltante>,
    val sugerencias: List<Sugerencia>,
    val avisos: List<Aviso>,
)

data class SeccionResuelta(val seccion: Seccion, val reglas: List<ReglaResuelta>, val textoEditado: String?)
data class ReglaResuelta(val origen: String, val texto: String, val obligacion: Obligacion, val porque: String?)
data class Conflicto(val a: String, val b: String, val mensaje: String)
data class Faltante(val origen: String, val referencia: String, val mensaje: String)
data class Sugerencia(val origen: String, val referencia: String, val mensaje: String)
data class Aviso(val mensaje: String)

object Resolutor {
    fun resolver(c: Catalogo, p: Perfil, destinoId: String): ConfiguracionResuelta =
        resolver(c, revisarPerfil(c, p), destinoId, p.modificadoEl)

    internal fun resolver(c: Catalogo, revision: PerfilRevisado, destinoId: String, fecha: String): ConfiguracionResuelta {
        val p = revision.perfil
        val secciones = c.secciones.sortedBy { it.orden }.toMutableList()
        val avisos = revision.avisos.toMutableList()
        val conflictos = mutableListOf<Conflicto>()
        val faltantes = mutableListOf<Faltante>()
        val sugerencias = mutableListOf<Sugerencia>()
        val herramientas = c.herramientas.associateBy { it.id }
        val titulos = c.titulosReferencias()
        val activas = mutableSetOf<String>()
        val vinculos = mutableListOf<Vinculos>()
        val avisoFecha = avisoSeguridad("Se omitió la fecha usada en las variables.", fecha)
        avisoFecha?.let(avisos::add)
        val variablesOmitidas = if (avisoFecha == null) revision.variablesOmitidas else revision.variablesOmitidas + "fecha"
        val variables = p.variables + mapOf(
            "proyecto" to (p.variables["proyecto"] ?: p.nombre),
            "fecha" to fecha,
            "rama" to (p.variables["rama"] ?: "main"),
            "nombre" to Slug.de(p.nombre),
        )
        val patronVariable = Regex("""\{\{([^{}]+)}}""")

        fun completar(texto: String, titulo: String, valor: String? = null): String =
            patronVariable.replace(texto) { coincidencia ->
                val variable = coincidencia.groupValues[1]
                when {
                    variable == "valor" && valor != null -> valor
                    variable in variablesOmitidas -> coincidencia.value
                    else -> variables[variable] ?: coincidencia.value.also {
                        avisos.add(Aviso("La variable «$it» de «$titulo» no tiene un valor definido."))
                    }
                }
            }

        val prioridades = p.prioridades.mapIndexedNotNull { i, prioridad ->
            val texto = completar(prioridad, "Qué manda ante un conflicto")
            val aviso = avisoSeguridad("Se omitió una prioridad tras sustituir sus variables (línea ${i + 1} revisada).", texto)
            aviso?.let(avisos::add)
            texto.takeIf { aviso == null }
        }
        if (prioridades.isNotEmpty() && secciones.none { it.id == "prioridades" }) {
            secciones.add(0, Seccion("prioridades", "Qué manda ante un conflicto", Int.MIN_VALUE))
        }
        val reglas = secciones.associate { it.id to mutableListOf<ReglaResuelta>() }

        fun agregar(
            fragmento: Fragmento,
            origen: String,
            titulo: String,
            seccion: String?,
            obligacion: Obligacion = Obligacion.SIEMPRE,
            porque: String? = null,
            valor: String? = null,
        ) {
            if (fragmento.soloDestinos.isNotEmpty() && destinoId !in fragmento.soloDestinos) return
            val idSeccion = fragmento.seccion ?: seccion
            if (idSeccion == "prioridades" && prioridades.isNotEmpty()) return
            val lista = reglas[idSeccion]
            if (lista == null) {
                avisos.add(Aviso("La regla de «$titulo» no tiene una sección disponible."))
                return
            }
            val texto = completar(fragmento.texto, titulo, valor)
            val aviso = avisoSeguridad("Se omitió una regla de «$titulo» tras sustituir sus variables.", texto)
            if (aviso != null) {
                avisos.add(aviso)
                return
            }
            val esOpcion = !origen.startsWith("herramienta:")
            fun revisarPorque(motivo: String?, omision: String): String? {
                val completo = motivo?.let { completar(it, titulo, valor) } ?: return null
                val avisoPorque = avisoSeguridad(omision, "$texto\n$completo") ?: return completo
                avisos.add(avisoPorque)
                return null
            }
            val motivo = if (p.exportacion.incluirPorques) {
                revisarPorque(p.porques[origen].takeIf { esOpcion }, "Se omitió el porqué personalizado de «$titulo».")
                    ?: revisarPorque(fragmento.porque ?: porque, "Se omitió el porqué del catálogo de «$titulo».")
            } else null
            lista.add(ReglaResuelta(
                origen,
                texto,
                p.obligaciones[origen].takeIf { esOpcion } ?: fragmento.obligacion ?: obligacion,
                motivo,
            ))
        }

        for (modulo in c.modulos.sortedBy { it.orden }) {
            for (opcion in modulo.opciones) {
                val valor = p.selecciones[opcion.id] ?: opcion.porDefecto
                if (valor == JsonNull || !opcion.acepta(valor)) continue
                val primitivo = valor as? JsonPrimitive
                val seleccionados = when (opcion.tipo) {
                    TipoOpcion.UNICA -> setOf((valor as JsonPrimitive).content)
                    TipoOpcion.MULTIPLE -> (valor as JsonArray).map { (it as JsonPrimitive).content }.toSet()
                    else -> emptySet()
                }
                val activa = when (opcion.tipo) {
                    TipoOpcion.INTERRUPTOR -> primitivo?.booleanOrNull == true
                    TipoOpcion.UNICA, TipoOpcion.MULTIPLE -> seleccionados.isNotEmpty()
                    TipoOpcion.NUMERO -> true
                    TipoOpcion.TEXTO -> primitivo?.content?.isNotEmpty() == true
                }
                if (!activa) continue
                activas.add(opcion.id)
                vinculos.add(Vinculos(opcion.id, opcion.requiere, opcion.excluye, opcion.sugiere))
                val seccion = opcion.seccion ?: modulo.seccion
                if (opcion.tipo == TipoOpcion.UNICA || opcion.tipo == TipoOpcion.MULTIPLE) {
                    for (elegido in opcion.valores.filter { it.id in seleccionados }) {
                        val ref = "${opcion.id}=${elegido.id}"
                        activas.add(ref)
                        vinculos.add(Vinculos(ref, elegido.requiere, elegido.excluye, elegido.sugiere))
                        for (fragmento in elegido.reglas) {
                            agregar(fragmento, opcion.id, titulos.getValue(ref), seccion, opcion.obligacion, opcion.porque)
                        }
                    }
                } else {
                    val contenido = primitivo?.content?.takeIf { opcion.tipo != TipoOpcion.INTERRUPTOR }
                    for (fragmento in opcion.reglas) {
                        agregar(fragmento, opcion.id, opcion.titulo, seccion, opcion.obligacion, opcion.porque, contenido)
                    }
                }
            }
        }

        val seccionHerramientas = secciones.find { it.id == "herramientas" }
            ?: secciones.find { it.id == "delegacion" }
            ?: secciones.firstOrNull { it.id != "prioridades" }
            ?: secciones.firstOrNull()
        for (seleccion in p.herramientas) {
            val herramienta = herramientas[seleccion.id] ?: continue
            val ref = "herramienta:${herramienta.id}"
            activas.add(ref)
            for (fragmento in herramienta.reglasDeUso) {
                agregar(fragmento, ref, herramienta.nombre, seccionHerramientas?.id)
            }
        }

        for (regla in p.reglasPropias) {
            val titulo = "Regla propia «${regla.id}»"
            val texto = completar(regla.texto, titulo)
            val porque = regla.porque?.takeIf { p.exportacion.incluirPorques }?.let { completar(it, titulo) }
            val aviso = avisoSeguridad("$titulo excluida.", listOfNotNull(texto, porque).joinToString("\n"))
            val lista = reglas[regla.seccion]
            when {
                aviso != null -> avisos.add(aviso)
                lista == null -> avisos.add(Aviso("$titulo excluida porque no hay una sección disponible."))
                regla.seccion == "prioridades" && prioridades.isNotEmpty() -> Unit
                else -> lista.add(ReglaResuelta("propia:${regla.id}", texto, regla.obligacion, porque))
            }
        }

        for (prioridad in prioridades) {
            reglas.getValue("prioridades").add(ReglaResuelta("prioridades", prioridad, Obligacion.SIEMPRE, null))
        }

        val pares = mutableSetOf<Set<String>>()
        for ((origen, requiere, excluye, sugiere) in vinculos) {
            val titulo = titulos.getValue(origen)
            for (referencia in excluye) {
                if (referencia in activas && pares.add(setOf(origen, referencia))) {
                    conflictos.add(Conflicto(origen, referencia,
                        "«$titulo» es incompatible con «${titulos.getValue(referencia)}»."))
                }
            }
            for (referencia in requiere) {
                if (referencia !in activas && referencia in titulos) {
                    faltantes.add(Faltante(origen, referencia, "«$titulo» requiere «${titulos.getValue(referencia)}»."))
                }
            }
            for (referencia in sugiere) {
                if (referencia !in activas && referencia in titulos) {
                    sugerencias.add(Sugerencia(origen, referencia,
                        "Para acompañar «$titulo» se sugiere activar «${titulos.getValue(referencia)}»."))
                }
            }
        }

        val resueltas = secciones.mapNotNull { seccion ->
            val lista = reglas.getValue(seccion.id)
            val editado = p.ediciones[seccion.id]
            if (lista.isEmpty() && editado == null) null else SeccionResuelta(seccion, lista.toList(), editado)
        }
        return ConfiguracionResuelta(resueltas, conflictos, faltantes.distinct(), sugerencias.distinct(), avisos.distinct())
    }

    private data class Vinculos(
        val origen: String,
        val requiere: List<String>,
        val excluye: List<String>,
        val sugiere: List<String>,
    )
}
