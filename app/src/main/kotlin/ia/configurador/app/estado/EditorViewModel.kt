package ia.configurador.app.estado

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ia.configurador.app.datos.RepositorioPerfiles
import ia.configurador.motor.Motor
import ia.configurador.motor.generadores.Exportacion
import ia.configurador.motor.generadores.Slug
import ia.configurador.motor.modelo.Catalogo
import ia.configurador.motor.modelo.FormatoInstalador
import ia.configurador.motor.modelo.HerramientaPerfil
import ia.configurador.motor.modelo.ModoHerramienta
import ia.configurador.motor.modelo.Obligacion
import ia.configurador.motor.modelo.Opcion
import ia.configurador.motor.modelo.OpcionesExportacion
import ia.configurador.motor.modelo.Perfil
import ia.configurador.motor.modelo.ReglaPropia
import ia.configurador.motor.modelo.TipoOpcion
import ia.configurador.motor.modelo.UsoModelo
import ia.configurador.motor.reglas.Choque
import ia.configurador.motor.reglas.ConfiguracionResuelta
import ia.configurador.motor.reglas.Conflicto
import ia.configurador.motor.reglas.Sugerencia
import ia.configurador.motor.seguridad.ControlSeguridad
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

data class EstadoEditor(
    val catalogo: Catalogo,
    val perfil: Perfil? = null,
    val paso: Int = 0,
    val modoAvanzado: Boolean = false,
    val resuelta: ConfiguracionResuelta? = null,
    val exportacion: Exportacion? = null,
    val rutasExportables: List<String> = emptyList(),
    val calculando: Boolean = true,
    val puedeDeshacer: Boolean = false,
    val puedeRehacer: Boolean = false,
    val choques: List<Choque> = emptyList(),
    val sugerenciasDescartadas: Set<Sugerencia> = emptySet(),
    val errorCarga: String? = null,
    val errorGuardado: String? = null,
    val errorCalculo: String? = null,
) {
    val sugerencias: List<Sugerencia>
        get() = resuelta?.sugerencias.orEmpty().filterNot { it in sugerenciasDescartadas }
}

class EditorViewModel(
    private val catalogo: Catalogo,
    private val repositorio: RepositorioPerfiles,
    private val alcanceGuardado: CoroutineScope,
    perfilId: String? = null,
    plantillaId: String? = null,
    modoAvanzado: Boolean = false,
    pasoInicial: Int = 0,
    private val calculo: CoroutineDispatcher = Dispatchers.Default,
    private val restauracion: SavedStateHandle? = null,
) : ViewModel() {
    private val mutable = MutableStateFlow(EstadoEditor(
        catalogo,
        paso = (restauracion?.get<Int>("paso") ?: pasoInicial).coerceIn(0, 5),
        modoAvanzado = restauracion?.get<Boolean>("modoAvanzado") ?: modoAvanzado,
    ))
    val estado = mutable.asStateFlow()
    private val opciones = catalogo.modulos.flatMap { it.opciones }.associateBy { it.id }
    private val anteriores = ArrayDeque<Perfil>()
    private val siguientes = ArrayDeque<Perfil>()
    private var revision = 0L
    private var guardada = 0L
    private val escritura = Mutex()
    private var tareaCalculo: Job? = null
    private var tareaAutoguardado: Job? = null

    init {
        viewModelScope.launch {
            try {
                val idBorrador = restauracion?.get<String>("borrador")
                val existente = (perfilId ?: idBorrador)?.let { repositorio.obtener(it) }
                if (perfilId != null && existente == null) error("No se encontró la configuración.")
                val perfil = existente ?: run {
                    val plantilla = plantillaId?.let { id ->
                        catalogo.plantillas.firstOrNull { it.id == id } ?: error("No se encontró la plantilla.")
                    }
                    val nuevo = Motor.nuevoPerfil(
                        catalogo, idBorrador ?: UUID.randomUUID().toString(), plantilla?.titulo.orEmpty(),
                        plantilla?.destinoPrincipal ?: catalogo.ias.first().destino, hoy(),
                    )
                    if (plantilla == null) nuevo else {
                        Motor.aplicarPlantilla(catalogo, nuevo, plantilla.id).perfil
                            .copy(descripcion = plantilla.descripcion)
                    }
                }
                if (perfilId == null) restauracion?.set("borrador", perfil.id)
                presentar(perfil, guardar = existente == null && plantillaId != null, inmediato = true)
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (_: Exception) {
                mutable.update { it.copy(errorCarga = "No se pudo abrir la configuración.", calculando = false) }
            }
        }
    }

    fun irAlPaso(paso: Int) {
        val elegido = paso.coerceIn(0, 5)
        restauracion?.set("paso", elegido)
        mutable.update { it.copy(paso = elegido) }
    }

    fun cambiarModoAvanzado(activar: Boolean) {
        restauracion?.set("modoAvanzado", activar)
        mutable.update { it.copy(modoAvanzado = activar) }
    }

    fun cambiarNombre(nombre: String) = editar { it.copy(nombre = nombre) }
    fun cambiarDescripcion(descripcion: String) = editar { it.copy(descripcion = descripcion) }

    fun elegirIa(destino: String) = editar {
        it.copy(destinoPrincipal = destino, destinosExtra = it.destinosExtra - destino)
    }

    fun alternarDestinoExtra(destino: String) = editar {
        if (destino == it.destinoPrincipal) it
        else it.copy(destinosExtra = alternar(it.destinosExtra, destino))
    }

    fun alternarObjetivo(id: String) {
        val actual = estado.value.perfil ?: return
        if (id in actual.objetivos) {
            editar { it.copy(objetivos = it.objetivos - id) }
        } else {
            val resultado = Motor.aplicarObjetivo(catalogo, actual, id)
            editar(resultado.choques) { resultado.perfil }
        }
    }

    fun cambiarOpcion(id: String, valor: JsonElement) = editar { seleccionar(it, id, valor) }

    fun cambiarObligacion(id: String, obligacion: Obligacion) = editar {
        it.copy(obligaciones = it.obligaciones + (id to obligacion))
    }

    fun resolverConflicto(conflicto: Conflicto, conservarA: Boolean) = editar {
        modificarReferencia(it, if (conservarA) conflicto.b else conflicto.a, activar = false)
    }

    fun activarReferencia(referencia: String, texto: String? = null) = editar {
        modificarReferencia(it, referencia, activar = true, texto = texto)
    }

    fun descartarSugerencia(sugerencia: Sugerencia) {
        mutable.update { it.copy(sugerenciasDescartadas = it.sugerenciasDescartadas + sugerencia) }
    }

    suspend fun agregarRegla(texto: String, seccion: String, obligacion: Obligacion): String? =
        guardarRegla(ReglaPropia(UUID.randomUUID().toString(), texto, seccion, obligacion))

    suspend fun editarRegla(regla: ReglaPropia): String? = guardarRegla(regla)

    fun borrarRegla(id: String) = editar {
        it.copy(reglasPropias = it.reglasPropias.filterNot { regla -> regla.id == id })
    }

    private suspend fun guardarRegla(regla: ReglaPropia): String? {
        val actual = estado.value.perfil ?: return "No se pudo abrir la configuración."
        if (regla.texto.isBlank()) return "Escribe el texto de la regla."
        val error = withContext(calculo) {
            val directo = ControlSeguridad.revisar(listOfNotNull(regla.texto, regla.porque).joinToString("\n"))
            if (directo.isNotEmpty()) {
                directo.joinToString(" ") { it.mensaje }
            } else {
                // El motor también comprueba el texto luego de completar sus variables.
                val prueba = actual.copy(
                    reglasPropias = listOf(regla),
                    exportacion = actual.exportacion.copy(incluirPorques = true),
                )
                Motor.resolver(catalogo, prueba, actual.destinoPrincipal).avisos.firstOrNull {
                    it.mensaje.startsWith("Regla propia «${regla.id}» excluida")
                }?.mensaje?.substringAfter("excluida")?.trimStart('.', ' ')
            }
        }
        if (error != null) return error
        editar { perfil ->
            val reglas = perfil.reglasPropias
            perfil.copy(reglasPropias = if (reglas.any { it.id == regla.id }) {
                reglas.map { if (it.id == regla.id) regla else it }
            } else reglas + regla)
        }
        return null
    }

    fun alternarHerramienta(id: String) = editar { perfil ->
        elegirHerramienta(perfil, id, perfil.herramientas.none { it.id == id })
    }

    fun cambiarInstalacion(id: String, instalar: Boolean) =
        editarHerramienta(id) { it.copy(instalar = instalar) }

    fun cambiarModoHerramienta(id: String, modo: ModoHerramienta) =
        editarHerramienta(id) { it.copy(modo = modo) }

    fun cambiarModeloFijo(id: String, modelo: String?) = editarHerramienta(id) { seleccion ->
        val herramienta = catalogo.herramientas.first { it.id == id }
        val modeloEfectivo = modelo ?: herramienta.modeloFijo
        val razonamientos = herramienta.modelos
            .filter { modeloEfectivo == null || it.id == modeloEfectivo }.flatMap { it.razonamientos }
        val razonamiento = seleccion.razonamientoFijo ?: herramienta.razonamientoFijo
        seleccion.copy(
            modeloFijo = modelo,
            razonamientoFijo = if (razonamiento == null || razonamiento in razonamientos) {
                seleccion.razonamientoFijo
            } else razonamientos.firstOrNull(),
        )
    }

    fun cambiarRazonamientoFijo(id: String, razonamiento: String?) =
        editarHerramienta(id) { it.copy(razonamientoFijo = razonamiento) }

    fun cambiarModeloUso(id: String, indice: Int, modelo: String) = editarUsos(id, indice) { uso ->
        val niveles = catalogo.herramientas.first { it.id == id }.modelos.first { it.id == modelo }.razonamientos
        uso.copy(modelo = modelo, razonamiento = uso.razonamiento.takeIf { it in niveles } ?: niveles.firstOrNull().orEmpty())
    }

    fun cambiarRazonamientoUso(id: String, indice: Int, razonamiento: String) =
        editarUsos(id, indice) { it.copy(razonamiento = razonamiento) }

    fun cambiarFormatoInstalador(formato: FormatoInstalador) = editarExportacion { it.copy(instalador = formato) }
    fun cambiarIncluirPerfil(incluir: Boolean) = editarExportacion { it.copy(incluirPerfil = incluir) }
    fun cambiarIncluirPorques(incluir: Boolean) = editarExportacion { it.copy(incluirPorques = incluir) }
    fun cambiarNombreZip(nombre: String) = editarExportacion { it.copy(nombreZip = nombre) }

    fun alternarArchivo(ruta: String) = editarExportacion { it.copy(excluidos = alternar(it.excluidos, ruta)) }

    fun deshacer() {
        val actual = estado.value.perfil ?: return
        val anterior = anteriores.removeLastOrNull() ?: return
        siguientes.addLast(actual)
        presentar(anterior.copy(modificadoEl = hoy()), guardar = true)
    }

    fun rehacer() {
        val actual = estado.value.perfil ?: return
        val siguiente = siguientes.removeLastOrNull() ?: return
        apilarAnterior(actual)
        presentar(siguiente.copy(modificadoEl = hoy()), guardar = true)
    }

    fun guardarAhora(): Job? {
        tareaAutoguardado?.cancel()
        tareaAutoguardado = null
        if (revision == guardada) return null
        return alcanceGuardado.launch {
            escritura.withLock {
                if (revision == guardada) return@withLock
                val perfil = estado.value.perfil ?: return@withLock
                val version = revision
                try {
                    repositorio.guardar(perfil)
                    guardada = version
                    mutable.update { it.copy(errorGuardado = null) }
                } catch (cancelacion: CancellationException) {
                    throw cancelacion
                } catch (_: Exception) {
                    mutable.update { it.copy(errorGuardado = "No se pudieron guardar los cambios.") }
                }
            }
        }
    }

    override fun onCleared() {
        guardarAhora()
        super.onCleared()
    }

    private fun editar(choques: List<Choque> = emptyList(), cambio: (Perfil) -> Perfil) {
        val actual = estado.value.perfil ?: return
        val siguiente = cambio(actual)
        if (actual == siguiente) return
        apilarAnterior(actual)
        siguientes.clear()
        presentar(siguiente.copy(modificadoEl = hoy()), guardar = true, choques = choques)
    }

    private fun apilarAnterior(perfil: Perfil) {
        anteriores.addLast(perfil)
        if (anteriores.size > 30) anteriores.removeFirst()
    }

    private fun presentar(
        perfil: Perfil,
        guardar: Boolean,
        inmediato: Boolean = false,
        choques: List<Choque> = emptyList(),
    ) {
        mutable.update {
            it.copy(
                perfil = perfil, calculando = true, puedeDeshacer = anteriores.isNotEmpty(),
                puedeRehacer = siguientes.isNotEmpty(), choques = choques, errorCalculo = null,
            )
        }
        tareaCalculo?.cancel()
        tareaCalculo = viewModelScope.launch {
            if (!inmediato) delay(180)
            try {
                val fecha = hoy()
                val (exportacion, rutas) = withContext(calculo) {
                    val exportacion = Motor.exportar(catalogo, perfil, fecha)
                    val disponibles = if (perfil.exportacion.excluidos.isEmpty()) exportacion else {
                        val completo = perfil.copy(exportacion = perfil.exportacion.copy(excluidos = emptyList()))
                        Motor.exportar(catalogo, completo, fecha)
                    }
                    exportacion to disponibles.archivos.map { it.ruta }
                }
                mutable.update {
                    it.copy(
                        resuelta = exportacion.resueltas[perfil.destinoPrincipal],
                        exportacion = exportacion, rutasExportables = rutas, calculando = false,
                    )
                }
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (_: Exception) {
                mutable.update {
                    it.copy(
                        resuelta = null, exportacion = null, rutasExportables = emptyList(),
                        calculando = false, errorCalculo = "No se pudieron generar los archivos.",
                    )
                }
            }
        }
        if (guardar) {
            revision++
            tareaAutoguardado?.cancel()
            tareaAutoguardado = viewModelScope.launch {
                delay(600)
                tareaAutoguardado = null
                guardarAhora()
            }
        }
    }

    private fun editarHerramienta(id: String, cambio: (HerramientaPerfil) -> HerramientaPerfil) = editar { perfil ->
        perfil.copy(herramientas = perfil.herramientas.map { if (it.id == id) cambio(it) else it })
    }

    private fun editarUsos(
        id: String,
        indice: Int,
        cambio: (UsoModelo) -> UsoModelo,
    ) = editarHerramienta(id) { seleccion ->
        val usos = seleccion.usos.ifEmpty { catalogo.herramientas.first { it.id == id }.usosSugeridos }
        seleccion.copy(usos = usos.mapIndexed { i, uso -> if (i == indice) cambio(uso) else uso })
    }

    private fun editarExportacion(cambio: (OpcionesExportacion) -> OpcionesExportacion) =
        editar { it.copy(exportacion = cambio(it.exportacion)) }

    private fun modificarReferencia(perfil: Perfil, referencia: String, activar: Boolean, texto: String? = null): Perfil {
        if (referencia.startsWith("herramienta:")) {
            return elegirHerramienta(perfil, referencia.substringAfter(':'), activar)
        }
        val id = referencia.substringBefore('=')
        val valor = referencia.substringAfter('=', "")
        val opcion = opciones[id] ?: return perfil
        val seleccion = perfil.selecciones[id] ?: opcion.porDefecto
        val nuevo = when (opcion.tipo) {
            TipoOpcion.INTERRUPTOR -> JsonPrimitive(activar)
            TipoOpcion.UNICA -> if (activar) valorElegible(opcion, valor) else JsonNull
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
        return seleccionar(perfil, id, nuevo)
    }

    private fun valorElegible(opcion: Opcion, valor: String): JsonElement = when {
        valor.isNotEmpty() -> JsonPrimitive(valor)
        opcion.porDefecto != JsonNull && (opcion.porDefecto as? JsonArray)?.isEmpty() != true -> opcion.porDefecto
        else -> opcion.valores.firstOrNull()?.let { JsonPrimitive(it.id) } ?: JsonNull
    }

    private fun seleccionar(perfil: Perfil, id: String, valor: JsonElement): Perfil =
        perfil.copy(selecciones = perfil.selecciones + (id to valor))

    private fun elegirHerramienta(perfil: Perfil, id: String, activar: Boolean): Perfil {
        val herramientas = perfil.herramientas
        return perfil.copy(herramientas = when {
            !activar -> herramientas.filterNot { it.id == id }
            herramientas.any { it.id == id } -> herramientas
            else -> herramientas + HerramientaPerfil(id)
        })
    }

    private fun <T> alternar(lista: List<T>, valor: T): List<T> =
        if (valor in lista) lista - valor else lista + valor

    private fun hoy() = LocalDate.now().toString()
}

internal fun Perfil.nombreArchivoZip(): String {
    val solicitado = exportacion.nombreZip.trim().replace(Regex("(?i)\\.zip$"), "")
    val seguro = solicitado.map { if (it.isISOControl() || it in "/\\:*?\"<>|") '_' else it }
        .joinToString("").take(60).trim(' ', '.')
    return "${seguro.ifEmpty { Slug.de(nombre) }}.zip"
}
