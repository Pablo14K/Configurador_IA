package ia.configurador.app

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.github.takahirom.roborazzi.captureRoboImage
import ia.configurador.app.ui.componentes.Bienvenida
import ia.configurador.app.ui.tema.TemaConfigurador
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Capturas de las tres páginas de la bienvenida (primera vez que se abre la app) y que «Empezar» la termine. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xhdpi")
class BienvenidaCapturasTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun tresPaginas() {
        var terminada = false
        compose.setContent { TemaConfigurador(colorDinamico = false) { Bienvenida(onTerminar = { terminada = true }) } }
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/bienvenida_1.png")
        compose.onNodeWithText("Siguiente").performClick()
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/bienvenida_2.png")
        compose.onNodeWithText("Siguiente").performClick()
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/bienvenida_3.png")
        compose.onNodeWithText("Empezar").performClick()
        check(terminada) { "«Empezar» no terminó la bienvenida" }
    }

    @Test
    @Config(qualifiers = "+night")
    fun oscura() {
        compose.setContent { TemaConfigurador(colorDinamico = false) { Bienvenida(onTerminar = {}) } }
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/bienvenida_oscura.png")
    }
}
