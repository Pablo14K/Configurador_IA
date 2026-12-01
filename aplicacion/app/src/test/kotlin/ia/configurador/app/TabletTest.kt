package ia.configurador.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import ia.configurador.app.datos.TemaVisual
import ia.configurador.app.estado.EstadoBiblioteca
import ia.configurador.app.estado.EstadoEditor
import ia.configurador.app.estado.resumirPerfil
import ia.configurador.app.ui.AccionesBiblioteca
import ia.configurador.app.ui.ContenidoInicio
import ia.configurador.app.ui.ContenidoPlantillas
import ia.configurador.app.ui.SeccionPrincipal
import ia.configurador.app.ui.componentes.RielPrincipalVivo
import ia.configurador.app.ui.editor.AccionesEditor
import ia.configurador.app.ui.editor.ContenidoEditor
import ia.configurador.app.ui.efectos.FondoVivo
import ia.configurador.app.ui.tema.TemaConfigurador
import ia.configurador.motor.Motor
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Diseño para tablet y horizontal (pedido del usuario, 01/12/2026): riel lateral, pasos al costado y grillas. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TabletTest {
    @get:Rule
    val compose = createComposeRule()

    private val catalogo = Motor.catalogoIncluido().copy(categorias = emptyList())
    private val perfil = catalogo.plantillas.first { it.id == "director_codex_gemini" }.let { plantilla ->
        Motor.aplicarPlantilla(
            catalogo, Motor.nuevoPerfil(catalogo, plantilla.id, plantilla.titulo, plantilla.destinoPrincipal, "2026-12-01"), plantilla.id,
        ).perfil
    }

    @Test
    @Config(qualifiers = "w1024dp-h700dp-xhdpi")
    fun inicioConRielEnTablet() {
        compose.setContent {
            TemaConfigurador(colorDinamico = false, visual = TemaVisual.GEMINI, oscuro = true, animaciones = false) {
                Box(Modifier.fillMaxSize()) {
                    FondoVivo(Modifier.fillMaxSize())
                    Row(Modifier.fillMaxSize()) {
                        RielPrincipalVivo(SeccionPrincipal.INICIO, {}, Modifier.fillMaxHeight())
                        Box(Modifier.weight(1f)) {
                            ContenidoInicio(EstadoBiblioteca(listOf(resumirPerfil(catalogo, perfil)), cargando = false), AccionesBiblioteca(), {}, {})
                        }
                    }
                }
            }
        }
        compose.onNodeWithText("Guardadas").assertIsDisplayed()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/tablet_inicio.png")
    }

    @Test
    @Config(qualifiers = "w1024dp-h700dp-xhdpi")
    fun editorConPasosAlCostado() {
        val exportacion = Motor.exportar(catalogo, perfil, "2026-12-01")
        val estado = EstadoEditor(
            catalogo, perfil, 2, resuelta = exportacion.resueltas[perfil.destinoPrincipal], exportacion = exportacion,
            rutasExportables = exportacion.archivos.map { it.ruta }, calculando = false,
        )
        compose.setContent {
            TemaConfigurador(colorDinamico = false, visual = TemaVisual.CLAUDE, animaciones = false) {
                Box(Modifier.fillMaxSize()) {
                    FondoVivo(Modifier.fillMaxSize())
                    ContenidoEditor(estado, AccionesEditor())
                }
            }
        }
        compose.onNodeWithText("Módulos").assertIsDisplayed()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/tablet_editor.png")
    }

    @Test
    @Config(qualifiers = "w800dp-h360dp-xhdpi")
    fun plantillasEnHorizontal() {
        compose.setContent {
            TemaConfigurador(colorDinamico = false, visual = TemaVisual.CODEX, oscuro = true, animaciones = false) {
                Box(Modifier.fillMaxSize()) {
                    FondoVivo(Modifier.fillMaxSize())
                    ContenidoPlantillas(catalogo) {}
                }
            }
        }
        // En horizontal (800 dp) caben dos columnas: dos botones «Usar» en la misma fila.
        val usar = compose.onAllNodesWithText("Usar").fetchSemanticsNodes()
        assertTrue(usar.size >= 2 && usar[0].boundsInRoot.top == usar[1].boundsInRoot.top)
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/horizontal_plantillas.png")
    }
}
