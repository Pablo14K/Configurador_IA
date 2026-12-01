package ia.configurador.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import ia.configurador.app.ui.Aplicacion

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val contenedor = (application as ConfiguradorApp).contenedor
        val version = packageManager.getPackageInfo(packageName, 0).versionName.orEmpty()
        setContent { Aplicacion(contenedor, version) }
    }
}
