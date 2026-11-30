package ia.configurador.motor.reglas

import ia.configurador.motor.catalogo.acepta
import ia.configurador.motor.catalogo.titulosReferencias
import ia.configurador.motor.generadores.Slug
import ia.configurador.motor.modelo.Catalogo
import ia.configurador.motor.modelo.Fragmento
import ia.configurador.motor.modelo.Obligacion
import ia.configurador.motor.modelo.Perfil
import ia.configurador.motor.modelo.Seccion
import ia.configurador.motor.modelo.SkillTercero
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
    val reglasPorVariable: Map<String, Set<String>> = emptyMap(),
)

data class SeccionResuelta(val seccion: Seccion, val reglas: List<ReglaResuelta>, val textoEditado: String?)
data class ReglaResuelta(
    val origen: String,
    val texto: String,
    val obligacion: Obligacion,
    val porque: String?,
    val titulo: String = "Regla",
)

internal const val REGLA_SKILLS_TERCEROS = "skillsTerceros"

object Resolutor {
    fun resolver(c: Catalogo, p: Perfil, destinoId: String): ConfiguracionResuelta =
        resolver(c, revisarPerfil(c, p), destinoId, p.modificadoEl)

    internal fun resolver(
        c: Catalogo, revision: PerfilRevisado, destinoId: String, fecha: String,
        skillsIncluidas: List<SkillTercero> = emptyList(),
    ): ConfiguracionResuelta {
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
        val avisoFecha = avisoSeguridad("Se omitió la fecha usada en las variables", LugarAviso.Campo("variables"), fecha)
        avisoFecha?.let(avisos::add)
        val variablesOmitidas = if (avisoFecha == null) revision.variablesOmitidas else revision.variablesOmitidas + "fecha"
        val variables = p.variables + mapOf(
            "proyecto" to (p.variables["proyecto"]?.takeIf { it.isNotBlank() } ?: p.nombre),
            "fecha" to fecha,
            "rama" to (p.variables["rama"]?.takeIf { it.isNotBlank() } ?: "main"),
            "nombre" to Slug.de(p.nombre),
        )
        // Las llaves van escapadas: el motor de expresiones de Android (ICU) rechaza «}» suelto, aunque Java lo acepte.
        val patronVariable = Regex("""\{\{([^\{\}]+)\}\}""")
        val reglasPorVariable = linkedMapOf<String, MutableSet<String>>()

        fun completar(texto: String, titulo: String, lugar: LugarAviso, valor: String? = null, tituloRegla: String = titulo): String =
            patronVariable.replace(texto) { coincidencia ->
                val variable = coincidencia.groupValues[1]
                if (variable != "valor" || valor == null) {
                    reglasPorVariable.getOrPut(variable) { linkedSetOf() }.add(tituloRegla)
                }
                when {
                    variable == "valor" && valor != null -> valor
                    variable in variablesOmitidas -> coincidencia.value
                    else -> variables[variable]?.takeIf { it.isNotBlank() } ?: coincidencia.value.also {
                        avisos.add(Aviso(
                            Gravedad.ADVERTENCIA, CategoriaAviso.VARIABLE, "Falta un valor para una variable",
                            "El texto de «$titulo» conserva el marcador $it.",
                            "La regla de «$titulo» usa $it y la configuración no le da valor.",
                            "Completa el dato en «Datos de tu proyecto», en el paso IA.",
                            lugar, variable = variable,
                        ))
                    }
                }
            }

        val prioridades = p.prioridades.mapIndexedNotNull { i, prioridad ->
            if (prioridad.isBlank()) return@mapIndexedNotNull null
            val lugar = LugarAviso.Campo("prioridades")
            val texto = completar(prioridad, "Qué manda ante un conflicto", lugar)
            val aviso = avisoSeguridad("Se omitió una prioridad tras sustituir sus variables (línea ${i + 1})", lugar, texto)
            aviso?.let(avisos::add)
            texto.takeIf { aviso == null }
        }
        if (prioridades.isNotEmpty() && secciones.none { it.id == "prioridades" }) {
            secciones.add(0, Seccion("prioridades", "Qué manda ante un conflicto", Int.MIN_VALUE))
        }
        if (skillsIncluidas.isNotEmpty() && secciones.none { it.id == "terceros" }) {
            secciones.add(Seccion("terceros", "Skills y plugins de terceros", Int.MAX_VALUE))
        }
        val reglas = secciones.associate { it.id to mutableListOf<ReglaResuelta>() }

        fun sinSeccion(titulo: String, lugar: LugarAviso) = Aviso(
            Gravedad.ADVERTENCIA, CategoriaAviso.CATALOGO, "Se omitió una regla",
            "La regla de «$titulo» quedó fuera del archivo.",
            "La sección que le corresponde no está disponible.",
            if (lugar == LugarAviso.Campo("reglasPropias")) "Edita la regla y elige una sección disponible."
            else "Desactiva esa opción o prueba con una versión actualizada de la app.",
            lugar,
        )

        fun reemplazo(titulo: String, seccion: String, lugar: LugarAviso) {
            avisos.add(Aviso(
                Gravedad.INFORMACION, CategoriaAviso.COMBINACION, "Se reemplazó una regla",
                "La regla de «$titulo» quedó fuera de «$seccion».",
                "El texto que elegiste para esa sección reemplaza las reglas que se incluyen ahí.",
                "Quita ese texto o incorpora la regla a la sección editada.", lugar,
            ))
        }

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
            val esOpcion = !origen.startsWith("herramienta:")
            val lugar = if (esOpcion) LugarAviso.Opcion(origen) else LugarAviso.Herramienta(origen.substringAfter(':'))
            val idSeccion = fragmento.seccion ?: seccion
            if (idSeccion == "prioridades" && prioridades.isNotEmpty()) {
                reemplazo(titulo, "Qué manda ante un conflicto", LugarAviso.Campo("prioridades"))
                return
            }
            val lista = reglas[idSeccion]
            if (lista == null) {
                avisos.add(sinSeccion(titulo, lugar))
                return
            }
            val tituloRegla = titulos[origen] ?: titulo
            val texto = completar(fragmento.texto, titulo, lugar, valor, tituloRegla)
            val aviso = avisoSeguridad("Se omitió una regla de «$titulo» tras sustituir sus variables", lugar, texto)
            if (aviso != null) {
                avisos.add(aviso)
                return
            }
            fun revisarPorque(motivo: String?, omision: String): String? {
                val completo = motivo?.let { completar(it, titulo, lugar, valor, tituloRegla) } ?: return null
                val avisoPorque = avisoSeguridad(omision, lugar, "$texto\n$completo") ?: return completo
                avisos.add(avisoPorque)
                return null
            }
            val motivo = if (p.exportacion.incluirPorques) {
                revisarPorque(p.porques[origen].takeIf { esOpcion }, "Se omitió el porqué personalizado de «$titulo»")
                    ?: revisarPorque(fragmento.porque ?: porque, "Se omitió el porqué del catálogo de «$titulo»")
            } else null
            lista.add(ReglaResuelta(
                origen,
                texto,
                p.obligaciones[origen].takeIf { esOpcion } ?: fragmento.obligacion ?: obligacion,
                motivo,
                titulo,
            ))
        }

        val idsOpciones = c.modulos.flatMap { modulo -> modulo.opciones.map { it.id } }.toSet()
        for (id in p.selecciones.keys - idsOpciones) {
            avisos.add(Aviso(
                Gravedad.ADVERTENCIA, CategoriaAviso.CATALOGO, "Se omitió una opción desconocida",
                "Una selección del perfil quedó fuera de la configuración.",
                "Esa opción no está en el catálogo de esta versión de la app.",
                "Quita del perfil la opción que la app no reconoce.", LugarAviso.Opcion(id),
            ))
        }
        for (modulo in c.modulos.sortedBy { it.orden }) {
            for (opcion in modulo.opciones) {
                val valor = p.selecciones[opcion.id] ?: opcion.porDefecto
                if (valor == JsonNull) continue
                if (!opcion.acepta(valor)) {
                    avisos.add(Aviso(
                        Gravedad.ADVERTENCIA, CategoriaAviso.CATALOGO, "Se omitió una selección",
                        "La opción «${opcion.titulo}» quedó fuera del archivo.",
                        "El valor guardado no está disponible para esa opción.",
                        "Elige un valor disponible o desactiva la opción.", LugarAviso.Opcion(opcion.id),
                    ))
                    continue
                }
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

        for ((indice, regla) in p.reglasPropias.withIndex()) {
            val titulo = "Regla propia ${indice + 1}"
            val lugar = LugarAviso.Campo("reglasPropias")
            val texto = completar(regla.texto, titulo, lugar)
            val porque = regla.porque?.takeIf { p.exportacion.incluirPorques }?.let { completar(it, titulo, lugar) }
            val aviso = avisoSeguridad("Se omitió una regla propia", lugar, listOfNotNull(texto, porque).joinToString("\n"))
            val lista = reglas[regla.seccion]
            when {
                aviso != null -> avisos.add(aviso)
                lista == null -> avisos.add(sinSeccion(titulo, lugar))
                regla.seccion == "prioridades" && prioridades.isNotEmpty() ->
                    reemplazo(titulo, "Qué manda ante un conflicto", LugarAviso.Campo("prioridades"))
                else -> lista.add(ReglaResuelta("propia:${regla.id}", texto, regla.obligacion, porque, titulo))
            }
        }

        for (prioridad in prioridades) {
            reglas.getValue("prioridades").add(ReglaResuelta(
                "prioridades", prioridad, Obligacion.SIEMPRE, null, "Qué manda ante un conflicto",
            ))
        }

        if (skillsIncluidas.isNotEmpty()) {
            val lista = skillsIncluidas.joinToString("; ") { skill ->
                val descripcion = skill.descripcion.lineSequence().joinToString(" ").trim()
                if (descripcion.isBlank()) "`${skill.nombre}`" else "`${skill.nombre}` ($descripcion)"
            }
            reglas.getValue("terceros").add(ReglaResuelta(
                REGLA_SKILLS_TERCEROS, "Usa las skills de terceros incluidas en este paquete según la tarea. El paquete incluye $lista.",
                Obligacion.SI_CONVIENE, null, "Skills de terceros incluidas",
            ))
            val deteccion = skillsIncluidas.filter { it.evadeDeteccion }
            if (deteccion.isNotEmpty()) {
                val nombres = deteccion.joinToString(", ") { "`${it.nombre}`" }
                reglas.getValue("terceros").add(ReglaResuelta(
                    REGLA_SKILLS_TERCEROS,
                    "Al entregar un trabajo hecho con $nombres, avisa a la persona que, aunque exista una skill para " +
                        "esto, no sirve como garantía: los detectores de IA pueden seguir marcando el texto. Aun así, " +
                        "aplica la skill como se pidió.",
                    Obligacion.SIEMPRE, null, "Aviso sobre los detectores de IA",
                ))
            }
        }

        val pares = mutableSetOf<Set<String>>()
        for ((origen, requiere, excluye, sugiere) in vinculos) {
            val titulo = titulos.getValue(origen)
            for (referencia in excluye) {
                if (referencia in activas && pares.add(setOf(origen, referencia))) {
                    conflictos.add(Conflicto(origen, referencia,
                        "«$titulo» es incompatible con «${titulos.getValue(referencia)}».",
                        "Las dos opciones le darían a la IA instrucciones incompatibles.", "Elige con cuál te quedas."))
                }
            }
            for (referencia in requiere) {
                if (referencia !in activas && referencia in titulos) {
                    val requerida = titulos.getValue(referencia)
                    faltantes.add(Faltante(
                        origen, referencia, "Falta activar «$requerida».",
                        "«$titulo» necesita que «$requerida» esté activa para tener sentido.",
                        "Activa «$requerida» o desactiva «$titulo».",
                    ))
                }
            }
            for (referencia in sugiere) {
                if (referencia !in activas && referencia in titulos) {
                    sugerencias.add(Sugerencia(origen, referencia,
                        "Puedes acompañar «$titulo» con «${titulos.getValue(referencia)}».",
                        "Las dos opciones están pensadas para complementarse.",
                        "Activa la opción sugerida si te sirve o pulsa «Descartar»."))
                }
            }
        }

        for (id in p.ediciones.keys - reglas.keys) {
            avisos.add(Aviso(
                Gravedad.ADVERTENCIA, CategoriaAviso.CATALOGO, "Se omitió una sección editada",
                "El texto de una sección editada quedó fuera del archivo.",
                "Esa sección ya no está disponible en el catálogo.",
                "Quita la edición o mueve su texto a una sección disponible.", LugarAviso.Seccion(id),
            ))
        }

        val resueltas = secciones.mapNotNull { seccion ->
            val lista = reglas.getValue(seccion.id)
            val editado = p.ediciones[seccion.id]
            if (editado != null) {
                lista.filterNot { it.origen == REGLA_SKILLS_TERCEROS }.forEach { reemplazo(it.titulo, seccion.titulo, LugarAviso.Seccion(seccion.id)) }
            }
            if (lista.isEmpty() && editado == null) null else SeccionResuelta(seccion, lista.toList(), editado)
        }
        return ConfiguracionResuelta(resueltas, conflictos, faltantes.distinct(), sugerencias.distinct(), avisos.distinct(),
            reglasPorVariable.mapValues { it.value.toSet() })
    }

    private data class Vinculos(
        val origen: String,
        val requiere: List<String>,
        val excluye: List<String>,
        val sugiere: List<String>,
    )
}
