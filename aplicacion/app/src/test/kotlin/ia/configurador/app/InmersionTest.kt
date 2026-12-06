package ia.configurador.app

import androidx.compose.runtime.remember
import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import com.github.takahirom.roborazzi.captureRoboImage
import ia.configurador.app.datos.FiltroSkills
import ia.configurador.app.datos.RepositorioPerfiles
import ia.configurador.app.datos.filtrarSkills
import ia.configurador.app.estado.EstadoEditor
import ia.configurador.app.ui.PantallaSkills
import ia.configurador.app.ui.editor.AccionesEditor
import ia.configurador.app.ui.editor.ContenidoEditor
import ia.configurador.app.ui.tema.TemaConfigurador
import ia.configurador.motor.Motor
import ia.configurador.motor.catalogo.CargadorSkills
import org.junit.Assert.assertTrue
import org.junit.Before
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
    /** La app no trae la lista de skills: se deja guardada como si ya se hubiera deslizado la lista. */
    @Before
    fun listaGuardada() = guardarListaEnElTelefono()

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
        // La lista viene en el orden por defecto del filtro («Recomendadas»).
        val skills = catalogoDelRepositorio.filtrarSkills("", FiltroSkills(), emptySet())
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

    /** Pedido del usuario (01/12/2026): al tocar la X del buscador terminaba agarrando la barra lateral. */
    @Test
    fun laXDelBuscadorBorraSinQueLaBarraSeLaQuede() {
        compose.setContent {
            TemaConfigurador(colorDinamico = false) {
                PantallaSkills(RepositorioPerfiles(temporal.root), remember { SnackbarHostState() }, red = remember { RedSkillsFalsa() })
            }
        }
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Buscar skills").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Buscar skills").performTextInput("pruebas")
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Limpiar búsqueda").performClick()
        compose.waitForIdle()
        assertTrue(
            "La X no borró la búsqueda",
            compose.onAllNodesWithContentDescription("Limpiar búsqueda").fetchSemanticsNodes().isEmpty(),
        )
    }

    /** Aun con la barra visible y el pulgar arriba (recién desplazada la lista), la X sigue respondiendo. */
    @Test
    fun laXFuncionaConLaBarraVisible() {
        compose.setContent {
            TemaConfigurador(colorDinamico = false) {
                PantallaSkills(RepositorioPerfiles(temporal.root), remember { SnackbarHostState() }, red = remember { RedSkillsFalsa() })
            }
        }
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Buscar skills").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("Buscar skills").performTextInput("a")
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        compose.onRoot().performTouchInput { swipeUp(startY = bottom * 0.7f, endY = bottom * 0.62f) }
        compose.mainClock.advanceTimeBy(300)
        compose.onRoot().performTouchInput { swipeDown(startY = bottom * 0.5f, endY = bottom * 0.8f) }
        compose.mainClock.advanceTimeBy(300)
        val barra = compose.onNodeWithContentDescription("Barra de desplazamiento rápido", useUnmergedTree = true)
        assertTrue("La barra debería verse recién desplazada", barra.fetchSemanticsNode().boundsInRoot.height > 0f)
        compose.onNodeWithContentDescription("Limpiar búsqueda").performClick()
        compose.mainClock.advanceTimeBy(500)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        assertTrue(
            "Con la barra visible, la X no borró la búsqueda",
            compose.onAllNodesWithContentDescription("Limpiar búsqueda").fetchSemanticsNodes().isEmpty(),
        )
    }

    /** Con la barra escondida, tocar el borde derecho no mueve la lista: la barra sólo se agarra después de desplazar. */
    @Test
    fun tocarElBordeConLaBarraEscondidaNoSaltaLaLista() {
        val skills = catalogoDelRepositorio.filtrarSkills("", FiltroSkills(), emptySet())
        compose.setContent {
            TemaConfigurador(colorDinamico = false) {
                PantallaSkills(RepositorioPerfiles(temporal.root), remember { SnackbarHostState() }, red = remember { RedSkillsFalsa() })
            }
        }
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Buscar skills").fetchSemanticsNodes().isNotEmpty() }
        compose.mainClock.advanceTimeBy(3_000)
        compose.onRoot().performTouchInput { click(androidx.compose.ui.geometry.Offset(right - 6f, bottom * 0.9f)) }
        compose.waitForIdle()
        assertTrue("Tocar el borde movió la lista", visible("Buscar skills"))
        assertTrue(!visible(skills.last().titulo))
    }

    /** Después de desplazar, el pulgar visible se arrastra y lleva la lista hacia abajo. */
    @Test
    fun elPulgarSeArrastraDespuesDeDesplazar() {
        compose.setContent {
            TemaConfigurador(colorDinamico = false) {
                PantallaSkills(RepositorioPerfiles(temporal.root), remember { SnackbarHostState() }, red = remember { RedSkillsFalsa() })
            }
        }
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Buscar skills").fetchSemanticsNodes().isNotEmpty() }
        // Un desplazamiento corto hace aparecer la barra con el pulgar arriba.
        compose.onRoot().performTouchInput { swipeUp(startY = bottom * 0.7f, endY = bottom * 0.6f) }
        compose.waitForIdle()
        // Con la lista casi arriba, el pulgar está al principio de la pista (8 dp de margen y 40 dp de alto mínimo).
        val pista = compose.onNodeWithContentDescription("Barra de desplazamiento rápido", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        compose.onRoot().performTouchInput {
            val x = pista.right - 8.dp.toPx()
            down(androidx.compose.ui.geometry.Offset(x, pista.top + 28.dp.toPx()))
            moveTo(androidx.compose.ui.geometry.Offset(x, pista.bottom - 4.dp.toPx()))
            up()
        }
        compose.waitForIdle()
        assertTrue("Arrastrar el pulgar no bajó la lista", !visible("Buscar skills"))
    }

    private fun visible(texto: String): Boolean = compose.onAllNodesWithText(texto).fetchSemanticsNodes().any { nodo ->
        val limites = nodo.boundsInRoot
        limites.bottom > 0f && limites.height > 0f
    }
}
