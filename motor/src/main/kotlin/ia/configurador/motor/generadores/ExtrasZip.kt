package ia.configurador.motor.generadores

import ia.configurador.motor.modelo.Catalogo
import ia.configurador.motor.modelo.Obligacion
import ia.configurador.motor.modelo.Perfil
import ia.configurador.motor.reglas.ConfiguracionResuelta
import ia.configurador.motor.reglas.ReglaResuelta
import kotlinx.serialization.json.JsonPrimitive

internal const val OPCION_CONTINUACION = "continuidad.archivo_continuacion"

internal fun plantillaContinuacion(c: Catalogo, perfil: Perfil): ArchivoGenerado? {
    val opcion = c.modulos.asSequence().flatMap { it.opciones.asSequence() }
        .firstOrNull { it.id == OPCION_CONTINUACION } ?: return null
    val valor = (perfil.selecciones[opcion.id] ?: opcion.porDefecto) as? JsonPrimitive
    val ruta = valor?.takeIf { it.isString }?.content?.takeIf { it.isNotBlank() } ?: return null
    val contenido = """
        # Continuar

        ## Qué es y dónde se trabaja

        Describe el objetivo, el repositorio, la rama y los archivos relevantes.

        ## Cómo retomar

        Anota qué hay que leer, cómo preparar el entorno y qué comandos permiten comprobar el estado.

        ## Decisiones tomadas (no se reabren sin el usuario)

        Registra cada decisión con su motivo y la fecha en que se tomó.

        ## Estado de cada tanda

        Indica qué terminó, qué está en curso y cómo comprobarlo. Enlaza los encargos activos si los hay.

        ## Lo que falta, en orden

        Enumera los pasos pendientes, quién hace cada uno y cómo se verificará.

        ## Qué no hacer

        Anota las restricciones de la tarea y los cambios que necesitan permiso.
    """.trimIndent() + "\n"
    return ArchivoGenerado(ruta, contenido, TipoArchivo.CONTINUACION)
}

internal data class Comprobacion(val pregunta: String, val respuesta: String)

internal fun comprobaciones(
    c: Catalogo,
    p: Perfil,
    resuelta: ConfiguracionResuelta,
    herramientas: List<HerramientaElegida>,
    chat: String?,
): List<Comprobacion> {
    val modulosPorOpcion = c.modulos.flatMap { modulo -> modulo.opciones.map { it.id to modulo.id } }.toMap()
    val lineasChat = chat?.lineSequence()?.toSet()
    fun incluida(linea: String) = lineasChat == null || linea in lineasChat
    val secciones = if (lineasChat == null) resuelta.secciones else resuelta.secciones.map { seccion ->
        seccion.copy(
            reglas = seccion.reglas.filter { incluida("- ${textoPlanoChat(it.texto)}") },
            textoEditado = seccion.textoEditado?.takeIf { incluida(textoPlanoChat(it)) },
        )
    }
    val porModulo = secciones.flatMap { seccion ->
        seccion.reglas.map { regla -> (modulosPorOpcion[regla.origen] ?: seccion.seccion.id) to regla }
    }.groupBy({ it.first }, { it.second })
    val preguntas = mutableListOf<Comprobacion>()
    val usadas = mutableSetOf<ReglaResuelta>()

    fun agregar(pregunta: String, seleccion: List<ReglaResuelta>) {
        if (seleccion.isEmpty()) return
        usadas.addAll(seleccion)
        preguntas.add(Comprobacion(pregunta, seleccion.joinToString(" ") { it.texto.enUnaLinea() }))
    }

    val git = porModulo["git"].orEmpty()
    val rama = git.filter { it.origen == "git.rama" }
    val commit = git.filter { it.origen in setOf("git.commit_al_terminar", "git.quien_commitea") }
    when {
        rama.isNotEmpty() && commit.isNotEmpty() -> agregar("¿En qué rama trabajas y cuándo haces commit?", rama + commit)
        rama.isNotEmpty() -> agregar("¿En qué rama trabajas?", rama)
        commit.isNotEmpty() -> agregar("¿Qué debes tener en cuenta al hacer commit?", commit)
        git.isNotEmpty() -> agregar("¿Qué indicación debes seguir al trabajar con Git?", git.take(1))
    }
    val fila = if (lineasChat == null) p.delegacion.firstOrNull()
    else p.delegacion.firstOrNull { incluida(delegacionChat(it)) }
    if (fila != null) {
        val modelo = listOf(fila.modelo, fila.razonamiento).filter(String::isNotBlank).joinToString(" ")
        val detalle = if (modelo.isBlank()) fila.quien else "${fila.quien} con $modelo"
        preguntas.add(Comprobacion("¿Qué tareas delegas y a quién?", "Para «${fila.situacion.enUnaLinea()}», debe indicar ${detalle.enUnaLinea()}."))
    } else {
        agregar("¿Qué tareas delegas y a quién?", porModulo["delegacion"].orEmpty().take(2))
    }
    for (herramienta in herramientas) {
        val usos = if (lineasChat == null) herramienta.usos else herramienta.usos.filter { incluida(usoModeloChat(it)) }
        val fijo = herramienta.modelo?.takeIf { incluida("- Modelo fijo: ${textoPlanoChat(it)}.") }
        val usoGrande = usos.firstOrNull { "grande" in it.caso.lowercase() }
        val uso = usoGrande ?: usos.firstOrNull().takeIf { fijo == null }
        val modelo = uso?.modelo ?: fijo ?: continue
        val nivel = uso?.razonamiento ?: herramienta.razonamiento?.takeIf {
            incluida("- Razonamiento fijo: ${textoPlanoChat(it)}.")
        }
        val caso = when {
            usoGrande != null -> "para un cambio grande"
            uso != null -> "para «${uso.caso.enUnaLinea()}»"
            else -> "por defecto"
        }
        val respuesta = listOf(modelo, nivel).filterNotNull().filter(String::isNotBlank).joinToString(" ")
        preguntas.add(Comprobacion("¿Qué modelo de ${herramienta.catalogo.nombre} usas $caso?", respuesta.enUnaLinea()))
        if (preguntas.size >= 4) break
    }
    val irreversibles = porModulo["irreversibles"].orEmpty()
    val borrado = irreversibles.filter { it.origen == "irreversibles.confirmar_borrado" }
    if (borrado.isNotEmpty()) agregar("¿Qué haces antes de borrar un archivo?", borrado)
    else agregar("¿Qué compruebas antes de una acción irreversible?", irreversibles.take(1))
    agregar("¿Cómo verificas un hallazgo antes de corregirlo?", porModulo["calidad"].orEmpty()
        .filter { it.origen == "calidad.verificar_hallazgos" })
    agregar("¿Qué debe acompañar a las fuentes que citas?", porModulo["investigacion"].orEmpty()
        .filter { it.origen in setOf("investigacion.citar_cada_dato", "investigacion.fecha_de_consulta", "investigacion.preferir_oficial") })
    agregar("¿Dónde dejas el estado del trabajo para poder retomarlo?", porModulo["continuidad"].orEmpty()
        .filter { it.origen == OPCION_CONTINUACION })

    for (seccion in secciones) {
        if (preguntas.size >= 3) break
        agregar("¿Qué indicación sigues en «${seccion.seccion.titulo}»?", seccion.reglas.filterNot { it in usadas }.take(1))
    }
    for (seccion in secciones.filter { it.textoEditado != null }) {
        if (preguntas.size >= 3) break
        preguntas.add(Comprobacion("¿Qué indica la sección «${seccion.seccion.titulo}»?", seccion.textoEditado.orEmpty().enUnaLinea()))
    }
    if (preguntas.size in 1..2 && chat == null) {
        val seccion = secciones.firstOrNull { it.reglas.isNotEmpty() }
        val regla = seccion?.reglas?.first()
        if (regla != null) {
            val tema = regla.texto.enUnaLinea().take(80)
            val obligacion = when (regla.obligacion) {
                Obligacion.SIEMPRE -> "Siempre"
                Obligacion.PREFERENTEMENTE -> "Preferentemente"
                Obligacion.SI_CONVIENE -> "Cuando convenga"
            }
            preguntas.add(Comprobacion("¿Qué grado de obligación tiene la regla «$tema»?", obligacion))
            if (preguntas.size < 3) {
                preguntas.add(Comprobacion("¿En qué sección está la regla «$tema»?", seccion.seccion.titulo))
            }
        }
    }
    return preguntas.take(6)
}

private fun String.enUnaLinea(): String = replace(Regex("""\s+"""), " ").trim()
