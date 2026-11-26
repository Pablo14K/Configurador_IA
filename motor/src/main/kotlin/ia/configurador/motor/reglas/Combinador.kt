package ia.configurador.motor.reglas

import ia.configurador.motor.catalogo.acepta
import ia.configurador.motor.catalogo.errorModelo
import ia.configurador.motor.modelo.AporteObjetivo
import ia.configurador.motor.modelo.Catalogo
import ia.configurador.motor.modelo.HerramientaPerfil
import ia.configurador.motor.modelo.Objetivo
import ia.configurador.motor.modelo.Opcion
import ia.configurador.motor.modelo.Perfil
import ia.configurador.motor.modelo.TipoOpcion
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

data class ResultadoCombinacion(
    val perfil: Perfil,
    val choques: List<Choque>,
    val cambios: List<Choque> = choques,
    val otrosCambios: List<Aviso> = emptyList(),
)
data class Choque(
    val opcionId: String,
    val anterior: JsonElement,
    val nuevo: JsonElement,
    val mensaje: String,
    val porque: String,
    val comoSeArregla: String,
)
data class ProblemaPerfil(val ruta: String, val mensaje: String, val comoSeArregla: String)
data class PerfilCompatible(val perfil: Perfil, val problemas: List<ProblemaPerfil>)
data class DetalleObjetivo(val moduloTitulo: String, val opcionTitulo: String, val valorLegible: String, val paso: Int)

object Combinador {
    fun nuevoPerfil(c: Catalogo, id: String, nombre: String, destinoPrincipal: String, fecha: String): Perfil {
        require(c.destinos.any { it.id == destinoPrincipal }) { "No existe el destino «$destinoPrincipal»." }
        return Perfil(id = id, nombre = nombre, creadoEl = fecha, modificadoEl = fecha, destinoPrincipal = destinoPrincipal)
    }

    fun aplicarObjetivo(c: Catalogo, p: Perfil, objetivoId: String): ResultadoCombinacion {
        val objetivo = c.objetivo(objetivoId)
        if (objetivoId in p.objetivos) return ResultadoCombinacion(p, emptyList())
        val resultado = combinar(c, p, objetivo.selecciones, objetivo.herramientas.map { HerramientaPerfil(it) },
            listOf(objetivo.id), objetivo.titulo)
        val aporte = AporteObjetivo(
            anteriores = objetivo.selecciones.keys.associateWith { p.selecciones[it] ?: JsonNull },
            herramientasAgregadas = (resultado.perfil.herramientas - p.herramientas.toSet()).map { it.id },
        )
        return resultado.copy(perfil = resultado.perfil.copy(
            aportesObjetivos = p.aportesObjetivos + (objetivoId to aporte),
        ))
    }

    fun quitarObjetivo(c: Catalogo, p: Perfil, objetivoId: String): ResultadoCombinacion {
        if (objetivoId !in p.objetivos) return ResultadoCombinacion(p, emptyList())
        val objetivo = c.objetivo(objetivoId)
        val elegidos = p.objetivos - objetivoId
        val catalogoObjetivos = c.objetivos.associateBy { it.id }
        val otros = elegidos.mapNotNull(catalogoObjetivos::get)
        val posteriores = p.objetivos.drop(p.objetivos.indexOf(objetivoId) + 1).mapNotNull(catalogoObjetivos::get)
        val aporte = p.aportesObjetivos[objetivoId]
        val aportes = (p.aportesObjetivos - objetivoId).toMutableMap()
        val selecciones = p.selecciones.toMutableMap()

        for (opcion in c.modulos.flatMap { it.opciones }) {
            val id = opcion.id
            val fijado = objetivo.selecciones[id] ?: continue
            val actual = p.selecciones[id]
            val anterior = aporte?.anteriores?.get(id)
            val otrosValores = otros.mapNotNull { it.selecciones[id] }
            val valorAnterior = anterior?.takeIf { it != JsonNull && opcion.acepta(it) }
            val nuevo = when {
                anterior == null -> if (actual == fijado && otrosValores.isEmpty()) null else actual
                opcion.tipo == TipoOpcion.MULTIPLE -> quitarValores(opcion, actual, valorAnterior, fijado, otrosValores)
                actual == fijado -> otrosValores.lastOrNull() ?: valorAnterior
                else -> actual
            }
            if (nuevo == null) selecciones.remove(id) else selecciones[id] = nuevo

            if (anterior == null) continue
            // Actualiza lo que encontrarán los objetivos posteriores cuando también se quiten.
            val sucesores = posteriores.filter { id in it.selecciones }
            for (sucesor in if (opcion.tipo == TipoOpcion.MULTIPLE) sucesores else sucesores.take(1)) {
                val siguienteAporte = aportes[sucesor.id] ?: continue
                val guardado = siguienteAporte.anteriores[id] ?: continue
                val explicito = guardado.takeUnless { it == JsonNull }
                val ajustado = if (opcion.tipo == TipoOpcion.MULTIPLE) {
                    val previos = otros.takeWhile { it.id != sucesor.id }.mapNotNull { it.selecciones[id] }
                    quitarValores(opcion, explicito, valorAnterior, fijado, previos)
                } else if (guardado == fijado) valorAnterior else explicito
                val ajustadoGuardado = ajustado ?: JsonNull
                if (guardado != ajustadoGuardado) aportes[sucesor.id] = siguienteAporte.copy(
                    anteriores = siguienteAporte.anteriores + (id to ajustadoGuardado),
                )
            }
        }

        val herramientas = p.herramientas.filter { herramienta ->
            val id = herramienta.id
            if (id !in aporte?.herramientasAgregadas.orEmpty() || herramienta != HerramientaPerfil(id)) {
                true
            } else {
                val sucesor = otros.firstOrNull { id in it.herramientas }
                if (sucesor != null) {
                    val siguienteAporte = aportes[sucesor.id] ?: AporteObjetivo()
                    aportes[sucesor.id] = siguienteAporte.copy(
                        herramientasAgregadas = (siguienteAporte.herramientasAgregadas + id).distinct(),
                    )
                }
                sucesor != null
            }
        }
        return ResultadoCombinacion(p.copy(
            objetivos = elegidos, selecciones = selecciones, herramientas = herramientas, aportesObjetivos = aportes,
        ), emptyList())
    }

    private fun quitarValores(
        opcion: Opcion, actual: JsonElement?, anterior: JsonElement?, fijado: JsonElement, otros: List<JsonElement>,
    ): JsonElement? {
        val base = anterior ?: opcion.porDefecto
        val agregados = (fijado as? JsonArray).orEmpty().toSet() - (base as? JsonArray).orEmpty().toSet()
        val compartidos = otros.flatMap { (it as? JsonArray).orEmpty() }.toSet()
        if (actual == sumarValores(base, fijado) && agregados.none { it in compartidos }) return anterior
        val restante = if (actual is JsonArray) JsonArray(actual - (agregados - compartidos)) else actual
        val coincideConBase = restante == base || (base == JsonNull && (restante as? JsonArray)?.isEmpty() == true)
        return if (restante != actual && coincideConBase) anterior else restante
    }

    fun detalleObjetivo(c: Catalogo, objetivoId: String): List<DetalleObjetivo> {
        val objetivo = c.objetivo(objetivoId)
        return buildList {
            for (modulo in c.modulos) {
                for (opcion in modulo.opciones) {
                    val valor = objetivo.selecciones[opcion.id] ?: continue
                    add(DetalleObjetivo(modulo.titulo, opcion.titulo, opcion.etiqueta(valor, completa = true), paso = 3))
                }
            }
            for (herramienta in c.herramientas) {
                if (herramienta.id in objetivo.herramientas) {
                    add(DetalleObjetivo("Herramientas", "Herramienta", herramienta.nombre, paso = 4))
                }
            }
        }
    }

    private fun Catalogo.objetivo(id: String): Objetivo =
        requireNotNull(objetivos.find { it.id == id }) { "No existe el objetivo «$id»." }

    fun aplicarPlantilla(c: Catalogo, p: Perfil, plantillaId: String): ResultadoCombinacion {
        val plantilla = requireNotNull(c.plantillas.find { it.id == plantillaId }) { "No existe la plantilla «$plantillaId»." }
        val resultado = combinar(c, p, plantilla.selecciones, plantilla.herramientas, plantilla.objetivos, plantilla.titulo)
        val perfil = resultado.perfil.copy(
            destinoPrincipal = plantilla.destinoPrincipal,
            delegacion = plantilla.delegacion.ifEmpty { p.delegacion },
            prioridades = plantilla.prioridades.ifEmpty { p.prioridades },
            reglasPropias = p.reglasPropias + plantilla.reglasPropias,
        )
        val cambios = buildList {
            if (perfil.destinoPrincipal != p.destinoPrincipal) {
                val destino = c.destinos.first { it.id == perfil.destinoPrincipal }
                add(cambioDeCombinacion(plantilla.titulo, "Se eligió «${destino.nombre}» como destino principal.", LugarAviso.Campo("destinoPrincipal")))
            }
            if (perfil.delegacion != p.delegacion) add(cambioDeCombinacion(
                plantilla.titulo, "Cambió la tabla de delegación.", LugarAviso.Campo("delegacion"),
            ))
            if (perfil.prioridades != p.prioridades) add(cambioDeCombinacion(
                plantilla.titulo, "Cambió el orden de prioridades.", LugarAviso.Campo("prioridades"),
            ))
            if (plantilla.reglasPropias.isNotEmpty()) add(cambioDeCombinacion(
                plantilla.titulo, "Se agregaron reglas propias.", LugarAviso.Campo("reglasPropias"),
            ))
        }
        return resultado.copy(perfil = perfil, otrosCambios = resultado.otrosCambios + cambios)
    }

    private fun cambioDeCombinacion(origen: String, cambio: String, lugar: LugarAviso): Aviso = Aviso(
        Gravedad.INFORMACION, CategoriaAviso.COMBINACION, "Cambio de configuración", cambio,
        "«$origen» incluye ese ajuste.", "Si prefieres tu configuración anterior, usa «Deshacer».", lugar,
    )

    private fun combinar(
        c: Catalogo,
        p: Perfil,
        nuevas: Map<String, JsonElement>,
        herramientas: List<HerramientaPerfil>,
        objetivos: List<String>,
        titulo: String,
    ): ResultadoCombinacion {
        val opciones = c.modulos.flatMap { it.opciones }.associateBy { it.id }
        val selecciones = p.selecciones.toMutableMap()
        val choques = mutableListOf<Choque>()
        val cambios = mutableListOf<Choque>()
        for ((id, nuevo) in nuevas) {
            val opcion = requireNotNull(opciones[id]) { "Una opción de «$titulo» no está disponible." }
            require(opcion.acepta(nuevo)) { "Valor inválido para «${opcion.titulo}»." }
            val anterior = p.selecciones[id] ?: opcion.porDefecto
            val efectivo = if (opcion.tipo == TipoOpcion.MULTIPLE) sumarValores(anterior, nuevo) else nuevo
            selecciones[id] = efectivo
            if (anterior != efectivo) {
                val cambio = Choque(
                    id, anterior, efectivo, "Cambió «${opcion.titulo}».",
                    "«$titulo» deja «${opcion.titulo}» en «${opcion.etiqueta(efectivo)}». Antes tenías «${opcion.etiqueta(anterior)}».",
                    "Si prefieres tu valor anterior, usa «Deshacer».",
                )
                cambios.add(cambio)
                if (id in p.selecciones && opcion.tipo != TipoOpcion.MULTIPLE) choques.add(cambio)
            }
        }
        val ids = p.herramientas.mapTo(mutableSetOf()) { it.id }
        val agregadas = herramientas.filter { ids.add(it.id) }
        val otrosCambios = agregadas.mapNotNull { seleccion ->
            c.herramientas.find { it.id == seleccion.id }?.let {
                cambioDeCombinacion(titulo, "Se agregó «${it.nombre}».", LugarAviso.Herramienta(it.id))
            }
        }
        return ResultadoCombinacion(p.copy(
            selecciones = selecciones,
            herramientas = p.herramientas + agregadas,
            objetivos = (p.objetivos + objetivos).distinct(),
        ), choques, cambios, otrosCambios)
    }

    private fun sumarValores(anterior: JsonElement, nuevo: JsonElement): JsonElement {
        val actuales = anterior as? JsonArray
        return if (nuevo == JsonNull && actuales == null) JsonNull
        else JsonArray((actuales.orEmpty() + (nuevo as? JsonArray).orEmpty()).distinct())
    }

    fun cambiarReferencia(c: Catalogo, perfil: Perfil, referencia: String, activar: Boolean, texto: String? = null): Perfil {
        if (referencia.startsWith("herramienta:")) {
            val id = referencia.substringAfter(':')
            val elegidas = perfil.herramientas
            val herramientas = when {
                !activar -> elegidas.filterNot { it.id == id }
                elegidas.any { it.id == id } || c.herramientas.none { it.id == id } -> elegidas
                else -> elegidas + HerramientaPerfil(id)
            }
            return perfil.copy(herramientas = herramientas)
        }
        val id = referencia.substringBefore('=')
        val valor = referencia.substringAfter('=', "")
        val opcion = c.modulos.firstNotNullOfOrNull { modulo -> modulo.opciones.find { it.id == id } }
            ?: return perfil
        val seleccion = perfil.selecciones[id] ?: opcion.porDefecto
        val nuevo = when (opcion.tipo) {
            TipoOpcion.INTERRUPTOR -> JsonPrimitive(activar)
            TipoOpcion.UNICA -> when {
                activar -> valorElegible(opcion, valor)
                valor.isEmpty() || (seleccion as? JsonPrimitive)?.contentOrNull == valor -> JsonNull
                else -> seleccion
            }
            TipoOpcion.MULTIPLE -> {
                val actuales = (seleccion as? JsonArray).orEmpty()
                if (activar) {
                    val elegido = valorElegible(opcion, valor)
                    val agregados = if (elegido is JsonArray) elegido else listOf(elegido).filterNot { it == JsonNull }
                    JsonArray((actuales + agregados).distinct())
                } else {
                    JsonArray(if (valor.isEmpty()) emptyList() else actuales - JsonPrimitive(valor))
                }
            }
            TipoOpcion.NUMERO -> when {
                !activar -> JsonNull
                opcion.porDefecto != JsonNull -> opcion.porDefecto
                else -> JsonPrimitive(0.coerceIn(opcion.minimo ?: Int.MIN_VALUE, opcion.maximo ?: Int.MAX_VALUE))
            }
            TipoOpcion.TEXTO -> when {
                !activar -> JsonNull
                !texto.isNullOrBlank() -> JsonPrimitive(texto)
                !(opcion.porDefecto as? JsonPrimitive)?.contentOrNull.isNullOrBlank() -> opcion.porDefecto
                else -> return perfil
            }
        }
        return if (nuevo == seleccion) perfil else perfil.copy(selecciones = perfil.selecciones + (id to nuevo))
    }

    private fun valorElegible(opcion: Opcion, valor: String): JsonElement = when {
        valor.isNotEmpty() -> JsonPrimitive(valor)
        opcion.porDefecto != JsonNull && (opcion.porDefecto as? JsonArray)?.isEmpty() != true -> opcion.porDefecto
        else -> opcion.valores.firstOrNull()?.let { JsonPrimitive(it.id) } ?: JsonNull
    }

    private fun Opcion.etiqueta(valor: JsonElement, completa: Boolean = false): String {
        fun titulo(elemento: JsonElement): String =
            valores.find { it.id == (elemento as? JsonPrimitive)?.content }?.titulo ?: "Selección anterior"
        if (valor == JsonNull) return "Sin selección"
        return when (tipo) {
            TipoOpcion.INTERRUPTOR -> when (valor) {
                JsonPrimitive(true) -> "Activada"
                JsonPrimitive(false) -> "Desactivada"
                else -> "Valor anterior"
            }
            TipoOpcion.UNICA -> titulo(valor)
            TipoOpcion.MULTIPLE -> (valor as? JsonArray).orEmpty().joinToString(", ", transform = ::titulo)
                .ifEmpty { "Sin selección" }
            TipoOpcion.NUMERO, TipoOpcion.TEXTO -> (valor as? JsonPrimitive)?.content?.let {
                if (completa) it else it.take(60)
            } ?: "Valor anterior"
        }
    }

    fun validarPerfil(c: Catalogo, p: Perfil): List<ProblemaPerfil> = prepararImportacion(c, p).problemas

    fun prepararImportacion(c: Catalogo, p: Perfil): PerfilCompatible {
        val opciones = c.modulos.flatMap { it.opciones }.associateBy { it.id }
        val herramientas = c.herramientas.associateBy { it.id }
        val destinos = c.destinos.map { it.id }.toSet()
        val secciones = c.secciones.map { it.id }.toSet()
        val objetivos = c.objetivos.map { it.id }.toSet()
        val problemas = mutableListOf<ProblemaPerfil>()
        fun aviso(ruta: String, mensaje: String, solucion: String) {
            problemas.add(ProblemaPerfil(ruta, mensaje, solucion))
        }

        val selecciones = p.selecciones.mapNotNull { (id, valor) ->
            val opcion = opciones[id]
            when {
                opcion == null -> {
                    aviso("selecciones.$id", "Una opción del perfil no existe en este catálogo.",
                        "Puedes importarlo sin esa opción.")
                    null
                }
                opcion.acepta(valor) -> id to valor
                else -> {
                    val reconocidos = if (opcion.tipo == TipoOpcion.MULTIPLE && valor is JsonArray) {
                        JsonArray(valor.filter { opcion.acepta(JsonArray(listOf(it))) })
                    } else null
                    aviso("selecciones.$id", "«${opcion.titulo}» tiene una selección que esta versión no reconoce.",
                        if (reconocidos != null) "Se conservarán sus valores compatibles."
                        else "Se usará el valor inicial de esa opción.")
                    reconocidos?.let { id to it }
                }
            }
        }.toMap()
        val principal = p.destinoPrincipal.takeIf { it in destinos } ?: run {
            val reemplazo = c.destinos.firstOrNull { it.id == c.ias.firstOrNull()?.destino } ?: c.destinos.firstOrNull()
            aviso("destinoPrincipal", "La IA principal del perfil no existe en este catálogo.",
                if (reemplazo != null) "Se usará «${reemplazo.nombre}». Puedes cambiarla en el paso IA."
                else "Actualiza la app para recuperar los destinos disponibles.")
            reemplazo?.id ?: p.destinoPrincipal
        }
        val extras = p.destinosExtra.filterIndexed { i, id ->
            if (id !in destinos) aviso("destinosExtra[$i]", "Uno de los destinos extra no existe en este catálogo.",
                "Puedes importarlo sin ese destino.")
            id in destinos
        }
        val elegidas = p.herramientas.mapIndexedNotNull { i, seleccion ->
            val herramienta = herramientas[seleccion.id]
            val ruta = "herramientas[$i]"
            if (herramienta == null) {
                aviso("$ruta.id", "Una herramienta del perfil no existe en este catálogo.",
                    "Puedes importarlo sin esa herramienta.")
                return@mapIndexedNotNull null
            }
            val fijo = herramienta.errorModelo(
                seleccion.modeloFijo ?: herramienta.modeloFijo, seleccion.razonamientoFijo ?: herramienta.razonamientoFijo,
            )
            if (fijo != null) {
                aviso("$ruta.modeloFijo", "El modelo fijo o el razonamiento de «${herramienta.nombre}» no está disponible.",
                    "Se usarán los ajustes del catálogo para esa herramienta.")
            }
            val usos = seleccion.usos.filterIndexed { j, uso ->
                val valido = herramienta.errorModelo(uso.modelo, uso.razonamiento) == null
                if (!valido) aviso("$ruta.usos[$j]",
                    "El caso de uso ${j + 1} de «${herramienta.nombre}» tiene un modelo o un razonamiento que no está disponible.",
                    "Puedes importarlo sin esa fila.")
                valido
            }
            if (fijo == null) seleccion.copy(usos = usos)
            else seleccion.copy(modeloFijo = null, razonamientoFijo = null, usos = usos)
        }
        fun reconocida(ruta: String, existe: Boolean, asunto: String): Boolean {
            if (!existe) aviso(ruta, "$asunto del perfil no está disponible en este catálogo.", "Puedes importarlo sin ese ajuste.")
            return existe
        }
        return PerfilCompatible(p.copy(
            selecciones = selecciones, destinoPrincipal = principal, destinosExtra = extras, herramientas = elegidas,
            objetivos = p.objetivos.filterIndexed { i, id -> reconocida("objetivos[$i]", id in objetivos, "Un objetivo") },
            obligaciones = p.obligaciones.filterKeys { reconocida("obligaciones.$it", it in opciones, "Una obligación") },
            porques = p.porques.filterKeys { reconocida("porques.$it", it in opciones, "Una justificación") },
            ediciones = p.ediciones.filterKeys { reconocida("ediciones.$it", it in secciones, "Una sección editada") },
            reglasPropias = p.reglasPropias.filterIndexed { i, regla ->
                reconocida("reglasPropias[$i].seccion", regla.seccion in secciones, "La sección de la regla propia ${i + 1}")
            },
        ), problemas)
    }
}
