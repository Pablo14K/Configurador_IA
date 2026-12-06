package ia.configurador.app

import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.junit.Assert.assertTrue
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import com.github.takahirom.roborazzi.captureRoboImage
import ia.configurador.app.datos.RedSkills
import ia.configurador.app.datos.RepositorioPerfiles
import ia.configurador.app.datos.URL_CATALOGO
import ia.configurador.app.datos.olvidarListaDeSkills
import ia.configurador.app.ui.PantallaSkills
import ia.configurador.app.ui.tema.TemaConfigurador
import ia.configurador.motor.catalogo.CargadorSkills
import kotlinx.coroutines.CompletableDeferred
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Deslizar la lista de Skills hacia abajo trae el catálogo publicado en GitHub (pedido del usuario, 01/12/2026). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xhdpi")
class ActualizarListaTest {
    /** La app no trae la lista de skills: se deja guardada como si ya se hubiera deslizado la lista. */
    @Before
    fun listaGuardada() = guardarListaEnElTelefono()

    @get:Rule
    val compose = createComposeRule()

    @get:Rule
    val temporal = TemporaryFolder()

    @Test
    fun deslizarHaciaAbajoMuestraLaRuedaYTraeLaEdicionNueva() {
        val incluido = catalogoDelRepositorio
        val extra = skillDePrueba("Revisa el diseño.".encodeToByteArray())
        val publicado = incluido.copy(edicion = incluido.edicion + 1, skills = incluido.skills + extra)
        val respuesta = CompletableDeferred<ByteArray>()
        val pedidos = mutableListOf<String>()
        val red = RedSkills { url, _ -> pedidos += url; respuesta.await() }
        compose.setContent {
            val mensajes = remember { SnackbarHostState() }
            TemaConfigurador(colorDinamico = false, animaciones = false) {
                Box(Modifier.fillMaxSize()) {
                    PantallaSkills(RepositorioPerfiles(temporal.root), mensajes, red = red)
                    SnackbarHost(mensajes, Modifier.align(Alignment.BottomCenter))
                }
            }
        }
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("${incluido.skills.size} skills · Recomendadas").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onRoot().performTouchInput { swipeDown(startY = top + 250f, endY = top + 1_200f, durationMillis = 600) }
        compose.waitUntil(5_000) { pedidos.isNotEmpty() }
        assertEquals(listOf(URL_CATALOGO), pedidos)
        compose.onNodeWithContentDescription("Actualizando la lista de skills", useUnmergedTree = true).assertExists()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/skills_actualizando.png")

        respuesta.complete(Json.encodeToString(publicado).encodeToByteArray())
        val total = incluido.skills.size + 1
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("$total skills · Recomendadas").fetchSemanticsNodes().isNotEmpty()
        }
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("Lista actualizada: $total skills (1 nueva).").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/skills_actualizada.png")
        // Sin botones para volver al catálogo incluido ni para buscar otro (pedido del usuario, 01/12/2026).
        assertTrue(compose.onAllNodesWithText("Volver al catálogo incluido").fetchSemanticsNodes().isEmpty())
        assertTrue(compose.onAllNodesWithText("Buscar catálogo nuevo").fetchSemanticsNodes().isEmpty())
    }

    /** La app no trae la lista (pedido del usuario, 06/12/2026): la primera vez invita a deslizar y la trae del repositorio. */
    @Test
    fun sinListaInvitaADeslizarYLaTraeDelRepositorio() {
        olvidarListaDeSkills(carpetaListaEnElTelefono())
        val publicado = catalogoDelRepositorio
        val pedidos = mutableListOf<String>()
        val red = RedSkills { url, _ -> pedidos += url; Json.encodeToString(publicado).encodeToByteArray() }
        compose.setContent {
            val mensajes = remember { SnackbarHostState() }
            TemaConfigurador(colorDinamico = false, animaciones = false) {
                Box(Modifier.fillMaxSize()) {
                    PantallaSkills(RepositorioPerfiles(temporal.root), mensajes, red = red)
                    SnackbarHost(mensajes, Modifier.align(Alignment.BottomCenter))
                }
            }
        }
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("Todavía no hay lista de skills").fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(pedidos.isEmpty())
        compose.onNodeWithText("Desliza la lista hacia abajo", substring = true).assertExists()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/skills_sin_lista.png")
        compose.onRoot().performTouchInput { swipeDown(startY = top + 250f, endY = top + 1_200f, durationMillis = 600) }
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("${publicado.skills.size} skills · Recomendadas").fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals(listOf(URL_CATALOGO), pedidos)
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("Lista cargada: ${publicado.skills.size} skills.").fetchSemanticsNodes().isNotEmpty()
        }
    }

    /** TalkBack no puede hacer el gesto: la lista ofrece la acción «Actualizar la lista». */
    @Test
    fun laAccionAccesibleActualizaSinPreguntar() {
        val incluido = catalogoDelRepositorio
        val publicado = incluido.copy(edicion = incluido.edicion + 1, skills = incluido.skills + skillDePrueba("x".encodeToByteArray()))
        val red = RedSkills { _, _ -> Json.encodeToString(publicado).encodeToByteArray() }
        compose.setContent {
            TemaConfigurador(colorDinamico = false, animaciones = false) {
                PantallaSkills(RepositorioPerfiles(temporal.root), remember { SnackbarHostState() }, red = red)
            }
        }
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("${incluido.skills.size} skills · Recomendadas").fetchSemanticsNodes().isNotEmpty()
        }
        val nodo = compose.onNode(SemanticsMatcher("tiene «Actualizar la lista»") { n ->
            n.config.getOrNull(SemanticsActions.CustomActions).orEmpty().any { it.label == "Actualizar la lista" }
        })
        val accion = nodo.fetchSemanticsNode().config[SemanticsActions.CustomActions].first { it.label == "Actualizar la lista" }
        compose.runOnUiThread { accion.action() }
        // Sin diálogos de por medio: la lista nueva aparece sola.
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("${incluido.skills.size + 1} skills · Recomendadas").fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(compose.onAllNodesWithText("Se necesita Internet").fetchSemanticsNodes().isEmpty())
    }
}
