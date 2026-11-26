package ia.configurador.app

import android.app.Application
import ia.configurador.app.datos.Ajustes
import ia.configurador.app.datos.RepositorioPerfiles
import ia.configurador.motor.Motor
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async

class ConfiguradorApp : Application() {
    lateinit var contenedor: Contenedor
        private set

    override fun onCreate() {
        super.onCreate()
        contenedor = Contenedor(this)
    }
}

class Contenedor(app: Application) {
    val alcance = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    val perfiles = RepositorioPerfiles(File(app.filesDir, "perfiles"))
    val ajustes = Ajustes(app)
    val catalogo = alcance.async(Dispatchers.IO) { Motor.catalogoIncluido() }
}
