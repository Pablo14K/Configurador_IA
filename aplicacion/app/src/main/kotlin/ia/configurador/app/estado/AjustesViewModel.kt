package ia.configurador.app.estado

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import ia.configurador.app.ui.legal.VERSION_LEGAL
import ia.configurador.app.datos.Ajustes
import ia.configurador.app.datos.GrupoModelos
import ia.configurador.app.datos.ModeloPropio
import ia.configurador.app.datos.ModeloPropioInvalido
import ia.configurador.app.datos.RepositorioModelosPropios
import ia.configurador.app.datos.Tema
import ia.configurador.app.datos.TemaVisual
import ia.configurador.app.datos.ValoresAjustes
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import ia.configurador.app.datos.FiltroSkills
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AjustesViewModel internal constructor(
    private val ajustes: Ajustes,
    val version: String,
    private val modelos: RepositorioModelosPropios,
) : ViewModel() {
    val estado = ajustes.valores.stateIn(viewModelScope, SharingStarted.Eagerly, null as ValoresAjustes?)
    private val canal = Channel<String>(Channel.BUFFERED)
    val mensajes = canal.receiveAsFlow()

    fun cambiarTema(tema: Tema) = guardar { ajustes.cambiarTema(tema) }
    fun cambiarColorDinamico(activar: Boolean) = guardar { ajustes.cambiarColorDinamico(activar) }
    fun cambiarModoAvanzado(activar: Boolean) = guardar { ajustes.cambiarModoAvanzado(activar) }
    fun cambiarAvisoInternetSkills(activar: Boolean) = guardar { ajustes.cambiarAvisoInternetSkills(activar) }
    fun alternarSkillFavorita(id: String) = guardar { ajustes.alternarSkillFavorita(id) }
    fun cambiarTemaVisual(visual: TemaVisual) = guardar { ajustes.cambiarTemaVisual(visual) }
    fun cambiarAnimaciones(activar: Boolean) = guardar { ajustes.cambiarAnimaciones(activar) }
    // Filtro de skills de esta sesión (pedido del usuario, 01/12/2026): sigue al cambiar de pestaña o girar el teléfono y
    // vuelve a «Recomendadas» sin filtros cada vez que la app se cierra y se abre (no se guarda en el teléfono).
    private val filtro = MutableStateFlow(FiltroSkills())
    val filtroSkills = filtro.asStateFlow()
    fun cambiarFiltroSkills(nuevo: FiltroSkills) {
        filtro.value = nuevo
    }

    init {
        guardar { ajustes.olvidarFiltroGuardado() }
    }
    fun aceptarDocumentosLegales() = guardar {
        ajustes.aceptarDocumentosLegales(VERSION_LEGAL, java.time.LocalDate.now().toString())
    }
    fun terminarBienvenida() = guardar { ajustes.cambiarBienvenidaVista(true) }
    fun verBienvenidaOtraVez() = guardar { ajustes.cambiarBienvenidaVista(false) }

    internal suspend fun guardarModelo(grupo: GrupoModelos, anterior: ModeloPropio?, nuevo: ModeloPropio): String? =
        cambiarModelos {
            modelos.actualizar { datos ->
                val lista = datos.de(grupo)
                if (anterior != null && anterior !in lista) {
                    throw ModeloPropioInvalido("Vuelve a abrir el modelo para editar su versión actual.")
                }
                datos.con(grupo, if (anterior == null) lista + nuevo else lista.map {
                    if (it == anterior) nuevo else it
                })
            }
        }

    internal suspend fun borrarModelo(grupo: GrupoModelos, modelo: ModeloPropio): String? = cambiarModelos {
        modelos.actualizar { datos -> datos.con(grupo, datos.de(grupo) - modelo) }
    }

    internal suspend fun restaurarModelo(grupo: GrupoModelos, modelo: ModeloPropio, indice: Int): String? =
        cambiarModelos {
            modelos.actualizar { datos ->
                val lista = datos.de(grupo).toMutableList()
                lista.add(indice.coerceAtMost(lista.size), modelo)
                datos.con(grupo, lista)
            }
        }

    private suspend fun cambiarModelos(operacion: suspend () -> Unit): String? = try {
        operacion()
        null
    } catch (cancelacion: CancellationException) {
        throw cancelacion
    } catch (error: ModeloPropioInvalido) {
        error.message
    } catch (_: Exception) {
        "El almacenamiento no aceptó el cambio. Comprueba que tengas espacio y vuelve a intentarlo."
    }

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
