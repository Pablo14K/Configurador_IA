package ia.configurador.app.estado

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ia.configurador.app.datos.ImportacionInvalida
import ia.configurador.app.datos.RepositorioPerfiles
import ia.configurador.app.datos.leerPerfil
import ia.configurador.motor.Motor
import ia.configurador.motor.modelo.Catalogo
import ia.configurador.motor.modelo.Perfil
import java.time.LocalDate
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
)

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
        if (estado.value.importando) return
        cerrarProblemasImportacion()
        mutable.update { it.copy(importando = true) }
        viewModelScope.launch {
            try {
                val perfil = leerPerfil(resolver, uri)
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
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (problema: ImportacionInvalida) {
                informarProblemaImportacion(problema.message.orEmpty())
            } catch (_: Exception) {
                informarProblemaImportacion("La app no pudo abrir el archivo seleccionado. Elige una copia que puedas leer en Archivos.")
            } finally {
                mutable.update { it.copy(importando = false) }
            }
        }
    }

    fun importarCompatible() {
        if (estado.value.importando) return
        val perfil = importacionPendiente ?: return
        cerrarProblemasImportacion()
        mutable.update { it.copy(importando = true) }
        viewModelScope.launch {
            try {
                guardarImportado(perfil)
            } finally {
                mutable.update { it.copy(importando = false) }
            }
        }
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
        mutable.update { it.copy(problemasImportacion = emptyList(), puedeImportarCompatible = false) }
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
