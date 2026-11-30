package ia.configurador.app

import android.Manifest
import android.app.Application
import android.os.Environment
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import ia.configurador.app.datos.EstadoPermisos
import ia.configurador.app.datos.ValoresAjustes
import ia.configurador.app.datos.ZipParaDescargar
import ia.configurador.app.datos.archivoLibre
import ia.configurador.app.datos.guardarEnDescargasLegado
import ia.configurador.app.datos.necesitaPermisoAlmacenamiento
import ia.configurador.app.datos.tienePermisoAlmacenamiento
import ia.configurador.app.ui.AccionesAjustes
import ia.configurador.app.ui.ContenidoAjustes
import ia.configurador.app.ui.DialogoPermisoAlmacenamiento
import ia.configurador.app.ui.tema.TemaConfigurador
import ia.configurador.motor.generadores.ArchivoGenerado
import ia.configurador.motor.generadores.TipoArchivo
import java.io.File
import java.util.zip.ZipFile
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Permisos (pedido del usuario, 30/11/2026): almacenamiento sólo en Android 8 y 9; Internet al instalar. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xhdpi")
class PermisosTest {
    @get:Rule
    val compose = createComposeRule()

    @get:Rule
    val temporal = TemporaryFolder()

    @Test
    fun almacenamientoSoloHastaAndroid9() {
        assertTrue(necesitaPermisoAlmacenamiento(26))
        assertTrue(necesitaPermisoAlmacenamiento(28))
        assertFalse(necesitaPermisoAlmacenamiento(29))
        assertFalse(necesitaPermisoAlmacenamiento(35))
    }

    @Test
    fun archivoLibreNoPisaOtrosArchivos() {
        val carpeta = temporal.newFolder("Download")
        assertEquals("guia.zip", archivoLibre(carpeta, "guia.zip").name)
        File(carpeta, "guia.zip").writeText("x")
        assertEquals("guia (2).zip", archivoLibre(carpeta, "guia.zip").name)
        File(carpeta, "guia (2).zip").writeText("x")
        assertEquals("guia (3).zip", archivoLibre(carpeta, "guia.zip").name)
        assertEquals("notas", archivoLibre(carpeta, "notas").name)
    }

    @Test
    @Config(sdk = [28])
    fun enAndroid9ConPermisoGuardaDirectoEnDescargas() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        assertFalse(app.tienePermisoAlmacenamiento())
        shadowOf(app).grantPermissions(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        assertTrue(app.tienePermisoAlmacenamiento())
        val zip = ZipParaDescargar("guia.zip", listOf(ArchivoGenerado("LEEME.md", "Hola", TipoArchivo.GUIA)))
        val primero = guardarEnDescargasLegado(app, zip)
        val segundo = guardarEnDescargasLegado(app, zip)
        assertTrue(primero.enDescargas)
        assertEquals("guia.zip", primero.nombre)
        assertEquals("guia (2).zip", segundo.nombre)
        @Suppress("DEPRECATION")
        val archivo = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "guia.zip")
        ZipFile(archivo).use { assertEquals("Hola", it.getInputStream(it.getEntry("LEEME.md")).reader().readText()) }
    }

    @Test
    @OptIn(ExperimentalRoborazziApi::class)
    fun dialogoAntesDelPedido() {
        var permitido = false
        var carpeta = false
        compose.setContent {
            TemaConfigurador(colorDinamico = false) {
                DialogoPermisoAlmacenamiento(permitir = { permitido = true }, elegirCarpeta = { carpeta = true }, cancelar = {})
            }
        }
        compose.onNodeWithText("Permiso para guardar en Descargas").assertIsDisplayed()
        captureScreenRoboImage("build/outputs/roborazzi/permiso_almacenamiento.png")
        compose.onNodeWithText("Permitir").performClick()
        compose.onNodeWithText("Elegir carpeta").performClick()
        assertTrue(permitido && carpeta)
    }

    @Test
    fun ajustesNoHaceFalta() = capturarAjustes("ajustes_permisos", EstadoPermisos(), "Almacenamiento · No hace falta")

    @Test
    fun ajustesNoConcedido() = capturarAjustes(
        "ajustes_permisos_android9", EstadoPermisos(almacenamientoNecesario = true, almacenamientoConcedido = false),
        "Almacenamiento · No concedido", boton = "Permitir",
    )

    @Test
    fun ajustesDenegadoSiempre() = capturarAjustes(
        "ajustes_permisos_denegado",
        EstadoPermisos(almacenamientoNecesario = true, almacenamientoConcedido = false, denegadoSiempre = true),
        "Almacenamiento · No concedido",
    )

    private fun capturarAjustes(nombre: String, permisos: EstadoPermisos, estado: String, boton: String? = null) {
        var pedido = false
        var abrio = false
        compose.setContent {
            TemaConfigurador(colorDinamico = false) {
                ContenidoAjustes(ValoresAjustes(), "0.13.0", AccionesAjustes(
                    pedirAlmacenamiento = { pedido = true }, abrirPermisosAndroid = { abrio = true },
                ), permisos)
            }
        }
        compose.onNodeWithText("Internet · Concedido al instalar").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(estado).performScrollTo().assertIsDisplayed()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/$nombre.png")
        if (boton != null) {
            compose.onNodeWithText(boton).performScrollTo().performClick()
            assertTrue(pedido)
        }
        compose.onNodeWithText("Abrir los permisos de la app en Android").performScrollTo().performClick()
        assertTrue(abrio)
    }
}
