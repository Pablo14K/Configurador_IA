package ia.configurador.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.net.Uri
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.lifecycle.viewModelScope
import com.github.takahirom.roborazzi.captureRoboImage
import ia.configurador.app.datos.RepositorioPerfiles
import ia.configurador.app.datos.TemaVisual
import ia.configurador.app.datos.TextoQr
import ia.configurador.app.datos.imagenQr
import ia.configurador.app.datos.leerQrDeImagen
import ia.configurador.app.datos.textoQr
import ia.configurador.app.estado.BibliotecaViewModel
import ia.configurador.app.ui.componentes.DialogoCompartirQr
import ia.configurador.app.ui.componentes.HojaLeerQr
import ia.configurador.app.ui.tema.TemaConfigurador
import ia.configurador.motor.Motor
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Lectura del QR desde una foto o captura y su paso por la revisión de importación (pedido del usuario, 01/12/2026). */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], qualifiers = "w360dp-h800dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class QrImportacionTest {
    @get:Rule
    val temporal = TemporaryFolder()

    @get:Rule
    val compose = createComposeRule()

    private val catalogo = Motor.catalogoIncluido()
    private val plantilla = catalogo.plantillas.first { it.id == "documentacion" }
    private val perfil = Motor.aplicarPlantilla(
        catalogo,
        Motor.nuevoPerfil(catalogo, "perfil-qr", "Documentación del equipo", plantilla.destinoPrincipal, "2026-12-01"),
        plantilla.id,
    ).perfil
    private var biblioteca: BibliotecaViewModel? = null

    @Before
    fun preparar() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun limpiar() {
        biblioteca?.viewModelScope?.cancel()
        Dispatchers.resetMain()
    }

    /** Simula una foto grande: el QR ocupa una parte de una imagen de 4000 px, como sale de la cámara. */
    private fun fotoConQr(texto: String): File {
        val qr = imagenQr(texto, 900)
        val foto = Bitmap.createBitmap(4000, 3000, Bitmap.Config.ARGB_8888)
        Canvas(foto).apply {
            drawColor(Color.rgb(200, 200, 190))
            drawBitmap(qr, 1500f, 1000f, null)
        }
        return temporal.newFile("foto.png").apply { outputStream().use { foto.compress(Bitmap.CompressFormat.PNG, 100, it) } }
    }

    @Test
    fun leeElQrDeUnaFotoGrande() = runBlocking<Unit> {
        val texto = (perfil.textoQr() as TextoQr.Listo).texto
        val resolver = RuntimeEnvironment.getApplication().contentResolver
        assertEquals(texto, leerQrDeImagen(resolver, Uri.fromFile(fotoConQr(texto))))
        val vacia = temporal.newFile("vacia.png").apply {
            outputStream().use { Bitmap.createBitmap(300, 300, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        assertNull(leerQrDeImagen(resolver, Uri.fromFile(vacia)))
    }

    @Test
    fun importaDesdeElQrConLaMismaRevisionQueUnArchivo() = runBlocking<Unit> {
        val repositorio = RepositorioPerfiles(temporal.newFolder("perfiles"))
        val vm = BibliotecaViewModel(catalogo, repositorio).also { biblioteca = it }
        val resolver = RuntimeEnvironment.getApplication().contentResolver
        vm.importarDesdeQr(resolver, Uri.fromFile(fotoConQr((perfil.textoQr() as TextoQr.Listo).texto)))
        val revisado = withTimeout(20_000) { vm.estado.first { !it.importando && it.problemasImportacion.isNotEmpty() } }
        assertTrue(revisado.puedeImportarCompatible)
        assertTrue(revisado.problemasImportacion.any { "skills de terceros no se incluyen en el QR." in it })
        vm.importarCompatible()
        val importado = withTimeout(20_000) { vm.estado.first { it.importado != null } }
        val guardado = repositorio.obtener(checkNotNull(importado.importado))
        assertEquals(perfil.nombre, guardado?.nombre)
        assertEquals(perfil.selecciones, guardado?.selecciones)
        assertEquals(perfil.objetivos, guardado?.objetivos)
    }

    @Test
    fun avisaCuandoLaImagenNoTraeUnQr() = runBlocking<Unit> {
        val vm = BibliotecaViewModel(catalogo, RepositorioPerfiles(temporal.newFolder("perfiles"))).also { biblioteca = it }
        val vacia = temporal.newFile("sin_qr.png").apply {
            outputStream().use { Bitmap.createBitmap(300, 300, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        vm.importarDesdeQr(RuntimeEnvironment.getApplication().contentResolver, Uri.fromFile(vacia))
        val estado = withTimeout(20_000) { vm.estado.first { !it.importando && it.errorQr != null } }
        assertTrue("No se encontró un QR" in estado.errorQr.orEmpty())
        assertTrue(estado.problemasImportacion.isEmpty())
    }

    @Test
    fun capturasDelDialogoYDeLaHoja() {
        val imagen = imagenQr((perfil.textoQr() as TextoQr.Listo).texto, 960).asImageBitmap()
        compose.setContent {
            TemaConfigurador(colorDinamico = false, visual = TemaVisual.CLAUDE, animaciones = false) {
                DialogoCompartirQr(perfil.nombre, imagen, demasiadoGrande = false, alCompartirArchivo = {}, alCerrar = {})
            }
        }
        compose.onNodeWithText(perfil.nombre).assertExists()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/qr_compartir.png")
    }

    @Test
    fun capturaDeLaHojaDeLectura() {
        compose.setContent {
            TemaConfigurador(colorDinamico = false, visual = TemaVisual.GEMINI, animaciones = false) {
                HojaLeerQr(leyendo = false, error = "No se encontró un QR en la imagen.", alTomarFoto = {}, alElegirImagen = {}, alCerrar = {})
            }
        }
        compose.onNodeWithText("Tomar una foto del QR").assertExists()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/qr_leer.png")
    }
}
