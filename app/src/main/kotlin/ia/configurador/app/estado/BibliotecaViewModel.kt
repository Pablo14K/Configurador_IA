package ia.configurador.app.estado

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ia.configurador.app.datos.ArchivoImportado
import ia.configurador.app.datos.ImportacionInvalida
import ia.configurador.app.datos.RepositorioPerfiles
import ia.configurador.app.datos.avisoCopia
import ia.configurador.app.datos.guardarZip
import ia.configurador.app.datos.leerArchivo
import ia.configurador.app.datos.leerCopia
import ia.configurador.app.datos.leerQrDeImagen
import ia.configurador.app.datos.perfilDesdeTextoQr
import ia.configurador.app.datos.motivoEscritura
import ia.configurador.motor.Motor
import ia.configurador.motor.importacion.ResultadoImportacion
import ia.configurador.motor.modelo.Catalogo
import ia.configurador.motor.modelo.Perfil
import ia.configurador.motor.reglas.Aviso
import ia.configurador.motor.reglas.CategoriaAviso
import ia.configurador.motor.reglas.Gravedad
import java.io.IOException
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ResumenPerfil(val perfil: Perfil, val iaPrincipal: String, val cantidadReglas: Int)

data class EstadoBiblioteca(
    val perfiles: List<ResumenPerfil> = emptyList(),
    val cargando: Boolean = true,
    val consulta: String = "",
    val importando: Boolean = false,
    val problemasImportacion: List<String> = emptyList(),
    val importado: String? = null,
    val puedeImportarCompatible: Boolean = false,
    val perfilesDanados: List<String> = emptyList(),
    val guiaPendiente: ResultadoImportacion? = null,
    /** Qué salió mal al leer un QR; se muestra en la hoja de lectura para probar con otra foto. */
    val errorQr: String? = null,
    val exportandoCopia: Boolean = false,
    val resultadoCopia: ResultadoCopia? = null,
    val errorCarga: Aviso? = null,
    val errorOperacion: Aviso? = null,
)

data class ResultadoCopia(val importadas: Int, val omisiones: List<Aviso>)

internal data class MensajeBiblioteca(val texto: String, val perfilBorrado: ArchivoImportado.Configuracion? = null)

class BibliotecaViewModel(
    val catalogo: Catalogo,
    private val repositorio: RepositorioPerfiles,
) : ViewModel() {
    private val mutable = MutableStateFlow(EstadoBiblioteca())
    val estado = mutable.asStateFlow()
    private val canal = Channel<MensajeBiblioteca>(Channel.UNLIMITED)
    internal val mensajes = canal.receiveAsFlow()
    private val reintentos = MutableStateFlow(0)
    private var importacionPendiente: ArchivoImportado.Configuracion? = null

    init {
        viewModelScope.launch {
            repositorio.cambios.combine(reintentos) { revision, intento -> revision to intento }.collectLatest {
                try {
                    val inventario = repositorio.inventario()
                    val resumenes = withContext(Dispatchers.Default) { inventario.perfiles.map { resumirPerfil(catalogo, it) } }
                    mutable.update { it.copy(
                        perfiles = resumenes, perfilesDanados = inventario.danados, cargando = false, errorCarga = null,
                    ) }
                } catch (cancelacion: CancellationException) {
                    throw cancelacion
                } catch (error: Exception) {
                    val motivo = when (error) {
                        is IOException, is SecurityException -> "La app no pudo acceder a la carpeta de configuraciones."
                        else -> "La app no pudo preparar la lista con los perfiles del dispositivo."
                    }
                    val aviso = avisoGuardadas(
                        "No se pudieron leer las configuraciones guardadas", motivo,
                        "Pulsa «Reintentar» o importa una copia desde Inicio.",
                    )
                    mutable.update { it.copy(errorCarga = aviso, cargando = false) }
                }
            }
        }
    }

    fun reintentarCarga() {
        mutable.update { it.copy(cargando = true, errorCarga = null, errorOperacion = null) }
        reintentos.update { it + 1 }
    }

    fun cerrarErrorOperacion() {
        mutable.update { it.copy(errorOperacion = null) }
    }

    fun buscar(consulta: String) {
        mutable.update { it.copy(consulta = consulta) }
    }

    fun duplicar(id: String) = ejecutar("No se pudo duplicar la configuración.") {
        checkNotNull(repositorio.duplicar(id))
        canal.send(MensajeBiblioteca("Configuración duplicada."))
    }

    fun renombrar(id: String, nombre: String) = ejecutar("No se pudo renombrar la configuración.") {
        if (nombre.isBlank()) return@ejecutar
        checkNotNull(repositorio.renombrar(id, nombre))
    }

    fun borrar(id: String) = ejecutar("No se pudo borrar la configuración.") {
        val perfil = checkNotNull(repositorio.borrarConAdjuntos(id))
        canal.send(MensajeBiblioteca("Configuración borrada.", perfilBorrado = perfil))
    }

    internal fun deshacerBorrado(borrado: ArchivoImportado.Configuracion) = ejecutar("No se pudo recuperar la configuración.") {
        repositorio.importar(borrado.perfil, borrado.adjuntos)
        canal.send(MensajeBiblioteca("Configuración recuperada."))
    }

    fun importar(resolver: ContentResolver, uri: Uri) {
        if (estado.value.importando || estado.value.exportandoCopia) return
        cerrarProblemasImportacion()
        ejecutarImportacion(::informarProblemaImportacion) {
            when (val archivo = leerArchivo(resolver, uri)) {
                is ArchivoImportado.Guia -> {
                    val guia = withContext(Dispatchers.Default) {
                        Motor.importarGuia(catalogo, archivo.texto, archivo.nombreArchivo,
                            UUID.randomUUID().toString(), LocalDate.now().toString())
                    }
                    mutable.update { it.copy(guiaPendiente = guia) }
                }
                is ArchivoImportado.Configuracion -> revisarPerfilImportado(archivo)
            }
        }
    }

    /**
     * Lee un QR desde una foto o captura y muestra lo que cambiará antes de guardar, con la misma revisión que un archivo
     * (el aviso de que las skills de terceros no viajan en el QR siempre está, así que siempre se confirma).
     */
    fun importarDesdeQr(resolver: ContentResolver, uri: Uri, alTerminarLectura: () -> Unit = {}) {
        if (estado.value.importando || estado.value.exportandoCopia) {
            alTerminarLectura()
            return
        }
        cerrarProblemasImportacion()
        mutable.update { it.copy(importando = true, errorQr = null) }
        viewModelScope.launch {
            try {
                val leido = try {
                    leerQrDeImagen(resolver, uri)
                } finally {
                    // La foto tomada con la cámara se borra apenas se lee (lo promete la Política de privacidad).
                    alTerminarLectura()
                }
                val texto = leido ?: throw ImportacionInvalida(
                    "No se encontró un QR en la imagen. Que el código salga entero, nítido y sin reflejos, y vuelve a intentarlo.",
                )
                val compatible = withContext(Dispatchers.Default) { perfilDesdeTextoQr(texto, catalogo) }
                importacionPendiente = ArchivoImportado.Configuracion(compatible.perfil)
                val problemas = compatible.problemas.map { problema ->
                    listOf(problema.mensaje, problema.comoSeArregla).filter(String::isNotBlank)
                        .joinToString(" ") { parte -> parte.trim().let { if (it.endsWith('.')) it else "$it." } }
                }
                mutable.update { it.copy(problemasImportacion = problemas, puedeImportarCompatible = true) }
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (problema: ImportacionInvalida) {
                mutable.update { it.copy(errorQr = problema.message.orEmpty()) }
            } catch (_: Exception) {
                mutable.update { it.copy(errorQr = "La app no pudo abrir esa imagen. Prueba con otra foto o captura del QR.") }
            } finally {
                mutable.update { it.copy(importando = false) }
            }
        }
    }

    fun informarErrorQr(mensaje: String) {
        mutable.update { it.copy(errorQr = mensaje) }
    }

    fun cerrarErrorQr() {
        mutable.update { it.copy(errorQr = null) }
    }

    private suspend fun revisarPerfilImportado(archivo: ArchivoImportado.Configuracion) {
        val perfil = archivo.perfil
        val revision = withContext(Dispatchers.Default) { Motor.prepararImportacion(catalogo, perfil) }
        val problemas = buildList {
            if (perfil.nombre.isBlank()) add("El perfil no trae nombre. Se guardará como «Configuración importada» y puedes renombrarlo.")
            revision.problemas.forEach { add("${it.mensaje} ${it.comoSeArregla}") }
        }
        if (problemas.isEmpty()) guardarImportado(archivo)
        else {
            importacionPendiente = archivo.copy(
                perfil = revision.perfil.copy(nombre = perfil.nombre.ifBlank { "Configuración importada" }),
            )
            mutable.update { it.copy(problemasImportacion = problemas, puedeImportarCompatible = true) }
        }
    }

    fun exportarCopia(resolver: ContentResolver, uri: Uri) {
        if (estado.value.exportandoCopia || estado.value.importando) return
        mutable.update { it.copy(exportandoCopia = true, errorOperacion = null) }
        viewModelScope.launch {
            try {
                val (archivos, danados) = repositorio.archivosParaCopia()
                guardarZip(resolver, uri, archivos)
                val mensaje = if (danados == 0) "Copia de configuraciones guardada."
                else "Copia guardada. Quedaron fuera $danados archivos guardados que la app no pudo leer."
                canal.send(MensajeBiblioteca(mensaje))
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (problema: ImportacionInvalida) {
                informarErrorOperacion("No se pudo guardar la copia", problema.message.orEmpty(), "Revisa la lista e intenta exportar de nuevo.")
            } catch (problema: Exception) {
                informarErrorOperacion("No se pudo guardar la copia", motivoEscritura(problema, compartiendo = false))
            } finally {
                mutable.update { it.copy(exportandoCopia = false) }
            }
        }
    }

    fun importarCopia(resolver: ContentResolver, uri: Uri) {
        if (estado.value.importando || estado.value.exportandoCopia) return
        cerrarResultadoCopia()
        cerrarErrorOperacion()
        ejecutarImportacion(::informarErrorCopia) {
            val copia = leerCopia(resolver, uri)
            val fallidas = repositorio.importarCopia(copia.perfiles)
            val omisiones = copia.omisiones + fallidas.map {
                avisoCopia(it.ruta, "El dispositivo no pudo guardar el perfil.", "Comprueba que tienes espacio y vuelve a importar ese perfil desde Inicio.")
            }
            val resultado = ResultadoCopia(copia.perfiles.size - fallidas.size, omisiones)
            mutable.update { it.copy(resultadoCopia = resultado) }
        }
    }

    fun cerrarResultadoCopia() {
        mutable.update { it.copy(resultadoCopia = null) }
    }

    private fun informarErrorCopia(mensaje: String) {
        informarErrorOperacion("No se pudo importar la copia", mensaje, "Elige un ZIP guardado con «Exportar todas».")
    }

    private fun ejecutarImportacion(informar: (String) -> Unit, operacion: suspend () -> Unit) {
        mutable.update { it.copy(importando = true) }
        viewModelScope.launch {
            try {
                operacion()
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (problema: ImportacionInvalida) {
                informar(problema.message.orEmpty())
            } catch (_: Exception) {
                informar("La app no pudo abrir el archivo seleccionado. Elige una copia que puedas leer en Archivos.")
            } finally {
                mutable.update { it.copy(importando = false) }
            }
        }
    }

    fun importarCompatible() {
        if (estado.value.importando) return
        val archivo = estado.value.guiaPendiente?.perfil?.let { ArchivoImportado.Configuracion(it) }
            ?: importacionPendiente ?: return
        cerrarProblemasImportacion()
        ejecutarImportacion(::informarProblemaImportacion) { guardarImportado(archivo) }
    }

    private suspend fun guardarImportado(archivo: ArchivoImportado.Configuracion) {
        try {
            val importado = repositorio.importar(archivo.perfil.copy(modificadoEl = LocalDate.now().toString()), archivo.adjuntos)
            mutable.update { it.copy(importado = importado.id) }
            canal.send(MensajeBiblioteca("Configuración importada."))
        } catch (cancelacion: CancellationException) {
            throw cancelacion
        } catch (_: Exception) {
            informarProblemaImportacion("El dispositivo no pudo guardar el perfil. Comprueba que tengas espacio y vuelve a importarlo.")
        }
    }

    private fun informarProblemaImportacion(mensaje: String) {
        mutable.update { it.copy(problemasImportacion = listOf(mensaje), puedeImportarCompatible = false) }
    }

    fun cerrarProblemasImportacion() {
        importacionPendiente = null
        mutable.update { it.copy(problemasImportacion = emptyList(), puedeImportarCompatible = false, guiaPendiente = null) }
    }

    fun consumirImportado() {
        mutable.update { it.copy(importado = null) }
    }

    private fun ejecutar(error: String, operacion: suspend () -> Unit) {
        viewModelScope.launch { operar(error.trimEnd('.'), operacion) }
    }

    private suspend fun operar(error: String, operacion: suspend () -> Unit) {
        try {
            operacion()
        } catch (cancelacion: CancellationException) {
            throw cancelacion
        } catch (problema: Exception) {
            val motivo = when (problema) {
                is IllegalStateException -> "La configuración ya no está disponible en el dispositivo."
                else -> "El almacenamiento no pudo completar la operación."
            }
            informarErrorOperacion(error, motivo, "Vuelve a la lista y comprueba que la configuración esté disponible.")
        }
    }

    private fun informarErrorOperacion(titulo: String, motivo: String, solucion: String = "") {
        mutable.update { it.copy(errorOperacion = avisoGuardadas(titulo, motivo, solucion)) }
    }

    private fun avisoGuardadas(titulo: String, motivo: String, solucion: String) =
        Aviso(Gravedad.ERROR, CategoriaAviso.ARCHIVO, titulo, "", motivo, solucion)
}

internal fun resumirPerfil(catalogo: Catalogo, perfil: Perfil): ResumenPerfil {
    val ia = catalogo.ias.firstOrNull { it.destino == perfil.destinoPrincipal }?.nombre
        ?: catalogo.destinos.firstOrNull { it.id == perfil.destinoPrincipal }?.nombre
        ?: "IA no disponible"
    val reglas = Motor.resolver(catalogo, perfil, perfil.destinoPrincipal).secciones.sumOf {
        if (it.textoEditado != null) 1 else it.reglas.size
    }
    return ResumenPerfil(perfil, ia, reglas)
}
