package ia.configurador.app

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import ia.configurador.app.datos.FiltroSkills
import ia.configurador.app.datos.OrdenSkills
import ia.configurador.app.datos.RepositorioPerfiles
import ia.configurador.app.datos.filtrarSkills
import ia.configurador.app.ui.LocalFiltroSkills
import ia.configurador.app.ui.PantallaSkills
import ia.configurador.app.ui.PreferenciaFiltroSkills
import ia.configurador.app.ui.tema.TemaConfigurador
import ia.configurador.motor.catalogo.CargadorSkills
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Botón «Filtros» y su hoja en Skills de terceros (pedido del usuario, 01/12/2026). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xhdpi")
class FiltrosCapturasTest {
    /** La app no trae la lista de skills: se deja guardada como si ya se hubiera deslizado la lista. */
    @Before
    fun listaGuardada() = guardarListaEnElTelefono()

    @get:Rule
    val compose = createComposeRule()

    @get:Rule
    val temporal = TemporaryFolder()

    private val catalogo = catalogoDelRepositorio
    private var guardado = FiltroSkills()

    private fun abrirSkills() {
        compose.setContent {
            var filtro by remember { mutableStateOf(FiltroSkills()) }
            TemaConfigurador(colorDinamico = false) {
                CompositionLocalProvider(LocalFiltroSkills provides PreferenciaFiltroSkills(filtro) { filtro = it; guardado = it }) {
                    PantallaSkills(RepositorioPerfiles(temporal.root), remember { SnackbarHostState() }, red = remember { RedSkillsFalsa() })
                }
            }
        }
        compose.waitUntil(5_000) { compose.onAllNodesWithText("Buscar skills").fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun porDefectoArribaLaRecomendadaYSinChips() {
        abrirSkills()
        val primera = catalogo.filtrarSkills("", FiltroSkills(), emptySet()).first()
        compose.onNodeWithText("${catalogo.skills.size} skills · Recomendadas").assertIsDisplayed()
        compose.onNodeWithText(primera.titulo).assertIsDisplayed()
        // Los chips de antes ya no están.
        assertTrue(compose.onAllNodesWithText("Todas (${catalogo.skills.size})").fetchSemanticsNodes().isEmpty())
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/skills_filtros_lista.png")
    }

    @Test
    @OptIn(ExperimentalRoborazziApi::class)
    fun laHojaCambiaOrdenCategoriaYMinimosYSeGuarda() {
        abrirSkills()
        compose.onNodeWithText("Filtros").performClick()
        compose.onNodeWithText("Ordenar por").assertIsDisplayed()
        captureScreenRoboImage("build/outputs/roborazzi/skills_filtros_hoja.png")
        compose.onNodeWithText("Más descargas").performClick()
        val diversion = catalogo.categorias.first { it.id == "diversion" }
        val cantidad = catalogo.skills.count { it.categoria == "diversion" }
        compose.onNodeWithText("${diversion.titulo} ($cantidad)").performScrollTo().performClick()
        compose.waitForIdle()
        assertEquals(OrdenSkills.DESCARGAS, guardado.orden)
        assertEquals(setOf("diversion"), guardado.categorias)
        compose.onNodeWithText("Ver $cantidad skills").performScrollTo()
        captureScreenRoboImage("build/outputs/roborazzi/skills_filtros_hoja_abajo.png")
        compose.onNodeWithText("Ver $cantidad skills").performClick()
        compose.waitForIdle()
        val primera = catalogo.filtrarSkills("", guardado, emptySet()).first()
        assertEquals("diversion", primera.categoria)
        compose.onNodeWithText("$cantidad skills · Más descargas").assertIsDisplayed()
        compose.onNodeWithText(primera.titulo).assertIsDisplayed()
        compose.onNodeWithText("2").assertIsDisplayed() // número de ajustes cambiados en el botón
        // «Restablecer» vuelve a lo de fábrica.
        compose.onNodeWithText("Filtros").performClick()
        compose.onNodeWithText("Restablecer").performClick()
        compose.waitForIdle()
        assertEquals(FiltroSkills(), guardado)
    }
}
