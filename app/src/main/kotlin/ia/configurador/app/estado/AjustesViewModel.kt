package ia.configurador.app.estado

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ia.configurador.app.datos.Ajustes
import ia.configurador.app.datos.Tema
import ia.configurador.app.datos.ValoresAjustes
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AjustesViewModel(private val ajustes: Ajustes, val version: String) : ViewModel() {
    val estado = ajustes.valores.stateIn(viewModelScope, SharingStarted.Eagerly, null as ValoresAjustes?)
    private val canal = Channel<String>(Channel.BUFFERED)
    val mensajes = canal.receiveAsFlow()

    fun cambiarTema(tema: Tema) = guardar { ajustes.cambiarTema(tema) }
    fun cambiarColorDinamico(activar: Boolean) = guardar { ajustes.cambiarColorDinamico(activar) }
    fun cambiarModoAvanzado(activar: Boolean) = guardar { ajustes.cambiarModoAvanzado(activar) }

    private fun guardar(operacion: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                operacion()
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (_: Exception) {
                canal.send("No se pudo guardar el ajuste.")
            }
        }
    }
}
