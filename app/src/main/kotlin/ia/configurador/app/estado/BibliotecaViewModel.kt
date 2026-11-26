package ia.configurador.app.estado

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ia.configurador.app.datos.ArchivoImportado
import ia.configurador.app.datos.ImportacionInvalida
import ia.configurador.app.datos.RepositorioPerfiles
import ia.configurador.app.datos.archivosCopia
import ia.configurador.app.datos.avisoCopia
import ia.configurador.app.datos.guardarZip
import ia.configurador.app.datos.leerArchivo
import ia.configurador.app.datos.leerCopia
import ia.configurador.app.datos.motivoEscritura
import ia.configurador.motor.Motor
import ia.configurador.motor.importacion.ResultadoImportacion
import ia.configurador.motor.modelo.Catalogo
import ia.configurador.motor.modelo.Perfil
import ia.configurador.motor.reglas.Aviso
import ia.configurador.motor.reglas.CategoriaAviso
import ia.configurador.motor.reglas.Gravedad
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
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
    val exportandoCopia: Boolean = false,
    val resultadoCopia: ResultadoCopia? = null,
)

data class ResultadoCopia(val importadas: Int = 0, val omisiones: List<Aviso> = emptyList(), val error: Aviso? = null)

data class MensajeBiblioteca(val texto: String, val perfilBorrado: Perfil? = null)

class BibliotecaViewModel(
    val catalogo: Catalogo,
    private val repositorio: RepositorioPerfiles,
) : ViewModel() {
    private val mutable = MutableStateFlow(EstadoBiblioteca())
    val estado = mutable.asStateFlow()
    private val canal = Channel<MensajeBiblioteca>(Channel.UNLIMITED)
    val mensajes = canal.receiveAsFlow()
    private var importacionPendiente: Perfil? = null

    init {
        viewModelScope.launch {
            repositorio.cambios.collectLatest {
                operar("No se pudieron leer las configuraciones guardadas. Vuelve a abrir la app o importa una copia desde Inicio.") {
                    val inventario = repositorio.inventario()
                    val resumenes = withContext(Dispatchers.Default) { inventario.perfiles.map { resumirPerfil(catalogo, it) } }
                    mutable.update { it.copy(perfiles = resumenes, perfilesDanados = inventario.danados, cargando = false) }
                }
                mutable.update { it.copy(cargando = false) }
            }
        }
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
        val perfil = checkNotNull(repositorio.borrar(id))
        canal.send(MensajeBiblioteca("Configuración borrada.", perfilBorrado = perfil))
    }

    fun deshacerBorrado(perfil: Perfil) = ejecutar("No se pudo recuperar la configuración.") {
        repositorio.importar(perfil)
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
                is ArchivoImportado.Configuracion -> revisarPerfilImportado(archivo.perfil)
            }
        }
    }

    private suspend fun revisarPerfilImportado(perfil: Perfil) {
        val revision = withContext(Dispatchers.Default) { Motor.prepararImportacion(catalogo, perfil) }
        val problemas = buildList {
            if (perfil.nombre.isBlank()) add("El perfil no trae nombre. Se guardará como «Configuración importada» y puedes renombrarlo.")
            revision.problemas.forEach { add("${it.mensaje} ${it.comoSeArregla}") }
        }
        if (problemas.isEmpty()) guardarImportado(perfil)
        else {
            importacionPendiente = revision.perfil.copy(nombre = perfil.nombre.ifBlank { "Configuración importada" })
            mutable.update { it.copy(problemasImportacion = problemas, puedeImportarCompatible = true) }
        }
    }

    fun exportarCopia(resolver: ContentResolver, uri: Uri) {
        if (estado.value.exportandoCopia || estado.value.importando) return
        mutable.update { it.copy(exportandoCopia = true) }
        viewModelScope.launch {
            try {
                val inventario = repositorio.inventario()
                val archivos = withContext(Dispatchers.Default) { archivosCopia(inventario.perfiles) }
                guardarZip(resolver, uri, archivos)
                val mensaje = if (inventario.danados.isEmpty()) "Copia de configuraciones guardada."
                else "Copia guardada. Quedaron fuera ${inventario.danados.size} archivos guardados que la app no pudo leer."
                canal.send(MensajeBiblioteca(mensaje))
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (problema: ImportacionInvalida) {
                canal.send(MensajeBiblioteca(problema.message.orEmpty()))
            } catch (problema: Exception) {
                canal.send(MensajeBiblioteca(motivoEscritura(problema, compartiendo = false)))
            } finally {
                mutable.update { it.copy(exportandoCopia = false) }
            }
        }
    }

    fun importarCopia(resolver: ContentResolver, uri: Uri) {
        if (estado.value.importando || estado.value.exportandoCopia) return
        cerrarResultadoCopia()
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
        val aviso = Aviso(
            Gravedad.ERROR, CategoriaAviso.ARCHIVO, "No se pudo importar la copia",
            "La app no importó configuraciones del archivo.", mensaje,
            "Elige un ZIP guardado con «Exportar todas».",
        )
        mutable.update { it.copy(resultadoCopia = ResultadoCopia(error = aviso)) }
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
        val perfil = estado.value.guiaPendiente?.perfil ?: importacionPendiente ?: return
        cerrarProblemasImportacion()
        ejecutarImportacion(::informarProblemaImportacion) { guardarImportado(perfil) }
    }

    private suspend fun guardarImportado(perfil: Perfil) {
        try {
            val importado = repositorio.importar(perfil.copy(modificadoEl = LocalDate.now().toString()))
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
        viewModelScope.launch { operar(error, operacion) }
    }

    private suspend fun operar(error: String, operacion: suspend () -> Unit) {
        try {
            operacion()
        } catch (cancelacion: CancellationException) {
            throw cancelacion
        } catch (_: Exception) {
            canal.send(MensajeBiblioteca(error))
        }
    }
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
