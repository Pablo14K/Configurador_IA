package ia.configurador.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import ia.configurador.app.datos.TemaVisual
import ia.configurador.app.estado.EstadoBiblioteca
import ia.configurador.app.estado.resumirPerfil
import ia.configurador.app.ui.AccionesBiblioteca
import ia.configurador.app.ui.componentes.BarraPrincipalViva
import ia.configurador.app.ui.ContenidoInicio
import ia.configurador.app.ui.SeccionPrincipal
import ia.configurador.app.ui.efectos.FondoVivo
import ia.configurador.app.ui.tema.TemaConfigurador
import ia.configurador.app.ui.tema.estiloDe
import ia.configurador.motor.Motor
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Temas Normal, Codex, Claude y Gemini (pedido del usuario, 30/11/2026), en claro y oscuro, con el fondo vivo. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xhdpi")
class TemasTest {
    @get:Rule
    val compose = createComposeRule()

    private val catalogo = Motor.catalogoIncluido().copy(categorias = emptyList())
    private val biblioteca = EstadoBiblioteca(
        perfiles = listOf("director_codex_gemini", "ahorro_claude_code").map { id ->
            val plantilla = catalogo.plantillas.first { it.id == id }
            val perfil = Motor.aplicarPlantilla(
                catalogo, Motor.nuevoPerfil(catalogo, id, plantilla.titulo, plantilla.destinoPrincipal, "2026-11-30"), id,
            ).perfil
            resumirPerfil(catalogo, perfil)
        },
        cargando = false,
    )

    @Test fun normalClaro() = capturar(TemaVisual.NORMAL, oscuro = false)
    @Test fun normalOscuro() = capturar(TemaVisual.NORMAL, oscuro = true)
    @Test fun codexClaro() = capturar(TemaVisual.CODEX, oscuro = false)
    @Test fun codexOscuro() = capturar(TemaVisual.CODEX, oscuro = true)
    @Test fun claudeClaro() = capturar(TemaVisual.CLAUDE, oscuro = false)
    @Test fun claudeOscuro() = capturar(TemaVisual.CLAUDE, oscuro = true)
    @Test fun geminiClaro() = capturar(TemaVisual.GEMINI, oscuro = false)
    @Test fun geminiOscuro() = capturar(TemaVisual.GEMINI, oscuro = true)

    @Test
    fun cadaModoTieneSusAcentosYFondo() {
        for (visual in TemaVisual.entries) for (oscuro in listOf(false, true)) {
            val estilo = estiloDe(visual, oscuro)
            assertTrue("$visual: acentos", estilo.acentos.size in 2..4)
            assertTrue("$visual: fondo", estilo.fondoBase != Color.Unspecified)
        }
        val fondos = TemaVisual.entries.map { estiloDe(it, oscuro = true).fondoBase }.toSet()
        assertTrue("cada modo oscuro tiene su fondo", fondos.size == TemaVisual.entries.size)
    }

    /** Con las animaciones apagadas: el fondo queda quieto y la captura es reproducible. */
    private fun capturar(visual: TemaVisual, oscuro: Boolean) {
        compose.setContent {
            TemaConfigurador(oscuro = oscuro, colorDinamico = false, visual = visual, animaciones = false) {
                Box(Modifier.fillMaxSize()) {
                    FondoVivo(Modifier.fillMaxSize())
                    Scaffold(
                        containerColor = Color.Transparent, contentColor = MaterialTheme.colorScheme.onBackground,
                        bottomBar = { BarraPrincipalViva(SeccionPrincipal.INICIO) {} },
                    ) { relleno ->
                        Box(Modifier.padding(relleno).consumeWindowInsets(relleno)) {
                            ContenidoInicio(biblioteca, AccionesBiblioteca(), {}, {})
                        }
                    }
                }
            }
        }
        compose.onRoot().captureRoboImage(
            "build/outputs/roborazzi/tema_${visual.name.lowercase()}_${if (oscuro) "oscuro" else "claro"}.png",
        )
    }
}
