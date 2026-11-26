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

    init {
        viewModelScope.launch {
            repositorio.cambios.collectLatest {
                operar("No se pudieron cargar las configuraciones.") {
                    val perfiles = repositorio.listar()
                    val resumenes = withContext(Dispatchers.Default) { perfiles.map { resumirPerfil(catalogo, it) } }
                    mutable.update { it.copy(perfiles = resumenes, cargando = false) }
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
        mutable.update { it.copy(importando = true, problemasImportacion = emptyList()) }
        viewModelScope.launch {
            try {
                val perfil = leerPerfil(resolver, uri)
                val problemas = withContext(Dispatchers.Default) {
                    buildList {
                        if (perfil.formato != Motor.VERSION_FORMATO) add("La versión del perfil no es compatible.")
                        if (perfil.nombre.isBlank()) add("El perfil debe tener un nombre.")
                        Motor.validarPerfil(catalogo, perfil).forEach { add(it.mensaje) }
                    }.distinct()
                }
                if (problemas.isEmpty()) {
                    val importado = repositorio.importar(perfil.copy(modificadoEl = LocalDate.now().toString()))
                    mutable.update { it.copy(importado = importado.id) }
                    canal.send(MensajeBiblioteca("Configuración importada."))
                } else {
                    mutable.update { it.copy(problemasImportacion = problemas) }
                }
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (problema: ImportacionInvalida) {
                mutable.update { it.copy(problemasImportacion = listOf(problema.message.orEmpty())) }
            } catch (_: Exception) {
                mutable.update {
                    it.copy(problemasImportacion = listOf("No se pudo leer un perfil válido en el archivo seleccionado."))
                }
            } finally {
                mutable.update { it.copy(importando = false) }
            }
        }
    }

    fun cerrarProblemasImportacion() {
        mutable.update { it.copy(problemasImportacion = emptyList()) }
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
        ?: perfil.destinoPrincipal
    val reglas = Motor.resolver(catalogo, perfil, perfil.destinoPrincipal).secciones.sumOf {
        if (it.textoEditado != null) 1 else it.reglas.size
    }
    return ResumenPerfil(perfil, ia, reglas)
}
