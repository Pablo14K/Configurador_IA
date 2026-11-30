package ia.configurador.app

import androidx.compose.runtime.remember
import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import com.github.takahirom.roborazzi.captureRoboImage
import ia.configurador.app.datos.RepositorioPerfiles
import ia.configurador.app.estado.EstadoEditor
import ia.configurador.app.ui.PantallaSkills
import ia.configurador.app.ui.editor.AccionesEditor
import ia.configurador.app.ui.editor.ContenidoEditor
import ia.configurador.app.ui.tema.TemaConfigurador
import ia.configurador.motor.Motor
import ia.configurador.motor.catalogo.CargadorSkills
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Encabezado inmersivo del editor y barra lateral de desplazamiento rápido (pedidos del usuario, 30/11/2026). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xhdpi")
class InmersionTest {
    @get:Rule
    val compose = createComposeRule()

    @get:Rule
    val temporal = TemporaryFolder()

    @Test
    fun elEncabezadoSeEscondeAlBajarYVuelveAlSubir() {
        val catalogo = Motor.catalogoIncluido().copy(categorias = emptyList())
        val plantilla = catalogo.plantillas.first { it.id == "director_codex_gemini" }
        val perfil = Motor.aplicarPlantilla(
            catalogo, Motor.nuevoPerfil(catalogo, plantilla.id, plantilla.titulo, plantilla.destinoPrincipal, "2026-11-30"), plantilla.id,
        ).perfil
        val exportacion = Motor.exportar(catalogo, perfil, "2026-11-30")
        val estado = EstadoEditor(
            catalogo, perfil, 2, resuelta = exportacion.resueltas[perfil.destinoPrincipal], exportacion = exportacion,
            rutasExportables = exportacion.archivos.map { it.ruta }, calculando = false,
        )
        compose.setContent { TemaConfigurador(colorDinamico = false) { ContenidoEditor(estado, AccionesEditor()) } }
        compose.onNodeWithText("Paso 3 de 6").assertIsDisplayed()

        compose.onRoot().performTouchInput { swipeUp(startY = bottom * 0.75f, endY = top + bottom * 0.15f) }
        compose.waitForIdle()
        assertTrue("el encabezado se esconde al bajar", !visible("Paso 3 de 6"))
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/editor_inmersivo_escondido.png")

        compose.onRoot().performTouchInput { swipeDown(startY = top + bottom * 0.3f, endY = top + bottom * 0.5f) }
        compose.waitForIdle()
        compose.onNodeWithText("Paso 3 de 6").assertIsDisplayed()
    }

    @Test
    fun laBarraLateralLlevaAlFinalDelCatalogo() {
        val skills = CargadorSkills.incluido().skills
        compose.setContent {
            TemaConfigurador(colorDinamico = false) {
                PantallaSkills(RepositorioPerfiles(temporal.root), remember { SnackbarHostState() }, red = remember { RedSkillsFalsa() })
            }
        }
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Buscar skills").fetchSemanticsNodes().isNotEmpty() }
        val barra = compose.onNodeWithContentDescription("Barra de desplazamiento rápido", useUnmergedTree = true)
        barra.assert(SemanticsMatcher("tiene «Ir al final»") { nodo ->
            nodo.config.getOrNull(SemanticsActions.CustomActions).orEmpty().any { it.label == "Ir al final" }
        })
        val irAlFinal = barra.fetchSemanticsNode().config[SemanticsActions.CustomActions].first { it.label == "Ir al final" }
        compose.runOnUiThread { irAlFinal.action() }
        compose.waitForIdle()
        compose.onNodeWithText(skills.last().titulo).assertIsDisplayed()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/skills_barra_final.png")
    }

    private fun visible(texto: String): Boolean = compose.onAllNodesWithText(texto).fetchSemanticsNodes().any { nodo ->
        val limites = nodo.boundsInRoot
        limites.bottom > 0f && limites.height > 0f
    }
}
