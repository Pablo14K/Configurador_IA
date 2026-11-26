package ia.configurador.app

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import ia.configurador.app.ui.PantallaInicio
import ia.configurador.app.ui.tema.TemaConfigurador
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Capturas de las pantallas para revisarlas sin emulador. Salen en app/build/outputs/roborazzi/. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xhdpi")
class CapturasTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun inicio() {
        compose.setContent { TemaConfigurador(colorDinamico = false) { PantallaInicio() } }
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/inicio.png")
    }

    @Test
    @Config(qualifiers = "+night")
    fun inicioOscuro() {
        compose.setContent { TemaConfigurador(colorDinamico = false) { PantallaInicio() } }
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/inicio_oscuro.png")
    }
}
