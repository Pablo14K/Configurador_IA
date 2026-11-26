package ia.configurador.app

import android.app.Application
import ia.configurador.app.datos.Ajustes
import ia.configurador.app.datos.DatosModelosPropios
import ia.configurador.app.datos.OrigenPlantillas
import ia.configurador.app.datos.RepositorioModelosPropios
import ia.configurador.app.datos.RepositorioPerfiles
import ia.configurador.motor.Motor
import ia.configurador.motor.catalogo.combinar
import ia.configurador.motor.modelo.Catalogo
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class ConfiguradorApp : Application() {
    lateinit var contenedor: Contenedor
        private set

    override fun onCreate() {
        super.onCreate()
        contenedor = Contenedor(this)
    }
}

internal data class Catalogos(
    val incluido: Catalogo,
    val combinado: Catalogo,
    val propios: Result<DatosModelosPropios>,
)

class Contenedor(app: Application) {
    val alcance = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val perfiles = RepositorioPerfiles(File(app.filesDir, "perfiles"), File(app.filesDir, "terceros"))
    val ajustes = Ajustes(app)
    val origenPlantillas = OrigenPlantillas(app.getSharedPreferences("origen-plantillas", Application.MODE_PRIVATE))
    internal val modelos = RepositorioModelosPropios(app.filesDir)
    private val incluido = alcance.async(Dispatchers.IO) { Motor.catalogoIncluido() }
    internal val catalogo = modelos.estado.filterNotNull().map { lectura ->
        try {
            val base = incluido.await()
            val combinado = lectura.getOrNull()?.let { combinar(base, it.modelos()) } ?: base
            Result.success(Catalogos(base, combinado, lectura))
        } catch (cancelacion: CancellationException) {
            throw cancelacion
        } catch (error: Exception) {
            Result.failure(error)
        }
    }.stateIn(alcance, SharingStarted.Eagerly, null)

    init {
        alcance.launch { modelos.cargar() }
    }
}
