package ia.configurador.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.github.takahirom.roborazzi.captureRoboImage
import ia.configurador.app.datos.TemaVisual
import ia.configurador.app.ui.componentes.Bienvenida
import ia.configurador.app.ui.efectos.FondoVivo
import ia.configurador.app.ui.tema.TemaConfigurador
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Presentación inicial con la página «Elige tu estilo» (pedido del usuario, 01/12/2026). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xhdpi")
class BienvenidaCapturasTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun cuatroPaginasConEleccionDeTema() {
        var terminada = false
        var elegido = TemaVisual.NORMAL
        compose.setContent {
            var tema by remember { mutableStateOf(TemaVisual.NORMAL) }
            TemaConfigurador(colorDinamico = false, visual = tema, animaciones = false) {
                Box(Modifier.fillMaxSize()) {
                    FondoVivo(Modifier.fillMaxSize())
                    Bienvenida(temaActual = tema, alElegirTema = { tema = it; elegido = it }, onTerminar = { terminada = true })
                }
            }
        }
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/bienvenida_1.png")
        compose.onNodeWithText("Siguiente").performClick()
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/bienvenida_2.png")
        compose.onNodeWithText("Siguiente").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Gemini").performClick()
        compose.waitForIdle()
        check(elegido == TemaVisual.GEMINI) { "Elegir «Gemini» en la presentación no cambió el tema" }
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/bienvenida_3_tema.png")
        compose.onNodeWithText("Siguiente").performClick()
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/bienvenida_4.png")
        compose.onNodeWithText("Empezar").performClick()
        check(terminada) { "«Empezar» no terminó la bienvenida" }
    }

    @Test
    @Config(qualifiers = "+night")
    fun oscura() {
        compose.setContent {
            TemaConfigurador(colorDinamico = false, visual = TemaVisual.CODEX, animaciones = false) {
                Box(Modifier.fillMaxSize()) {
                    FondoVivo(Modifier.fillMaxSize())
                    Bienvenida(temaActual = TemaVisual.CODEX, alElegirTema = {}, onTerminar = {})
                }
            }
        }
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/bienvenida_oscura.png")
    }
}
