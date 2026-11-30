package ia.configurador.app

import android.Manifest
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import ia.configurador.app.ui.legal.DocumentoLegal
import ia.configurador.app.ui.legal.PantallaAceptacion
import ia.configurador.app.ui.legal.PantallaDocumentoLegal
import ia.configurador.app.ui.legal.secciones
import ia.configurador.app.ui.tema.TemaConfigurador
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Términos y condiciones y Política de privacidad (pedido del usuario, 30/11/2026). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xhdpi")
class LegalTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun aceptarSoloConLasDosCasillas() {
        var aceptado = 0
        var salio = false
        compose.setContent {
            TemaConfigurador(colorDinamico = false) { PantallaAceptacion(onAceptar = { aceptado++ }, onSalir = { salio = true }) }
        }
        compose.onNodeWithText("Antes de empezar").assertIsDisplayed()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/legal_aceptacion.png")
        compose.onNodeWithText("Aceptar y continuar").assertIsNotEnabled()

        compose.onNodeWithText("Leí y acepto los Términos y condiciones").performScrollTo().performClick()
        compose.onNodeWithText("Aceptar y continuar").assertIsNotEnabled()
        compose.onNodeWithText("Leí y acepto la Política de privacidad").performScrollTo().performClick()
        compose.onNodeWithText("Aceptar y continuar").assertIsEnabled()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/legal_aceptacion_marcada.png")

        compose.onNodeWithText("Aceptar y continuar").performClick()
        assertEquals(1, aceptado)
        compose.onNodeWithText("Salir").performClick()
        assertTrue(salio)
    }

    @Test
    fun leerUnDocumentoYVolverConservaLasCasillas() {
        compose.setContent { TemaConfigurador(colorDinamico = false) { PantallaAceptacion(onAceptar = {}, onSalir = {}) } }
        compose.onNodeWithText("Leí y acepto los Términos y condiciones").performScrollTo().performClick()
        compose.onNodeWithText("Leer política de privacidad").performScrollTo().performClick()
        compose.onNodeWithText("1. Resumen").assertIsDisplayed()
        compose.onNodeWithContentDescription("Volver").performClick()
        compose.onNodeWithText("Leí y acepto la Política de privacidad").performScrollTo().performClick()
        compose.onNodeWithText("Aceptar y continuar").assertIsEnabled()
    }

    @Test
    fun capturaTerminos() = capturarDocumento(DocumentoLegal.TERMINOS)

    @Test
    fun capturaPrivacidad() = capturarDocumento(DocumentoLegal.PRIVACIDAD)

    private fun capturarDocumento(documento: DocumentoLegal) {
        compose.setContent { TemaConfigurador(colorDinamico = false) { PantallaDocumentoLegal(documento) {} } }
        compose.onNodeWithText(documento.titulo).assertIsDisplayed()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/legal_${documento.name.lowercase()}.png")
    }

    @Test
    fun documentosCompletos() {
        for (documento in DocumentoLegal.entries) {
            val secciones = documento.secciones()
            assertTrue(secciones.size >= 10)
            assertTrue(secciones.all { it.titulo.isNotBlank() && it.parrafos.isNotEmpty() && it.parrafos.none(String::isBlank) })
        }
    }

    /** La Política de privacidad dice que la app sólo pide Internet y no hace copias en la nube: si eso cambia, hay que actualizarla. */
    @Test
    fun laPoliticaCoincideConElManifiesto() {
        val contexto = ApplicationProvider.getApplicationContext<android.content.Context>()
        val paquete = contexto.packageManager.getPackageInfo(contexto.packageName, PackageManager.GET_PERMISSIONS)
        // AndroidX agrega un permiso interno de la propia app (receptores no exportados): no da acceso a datos.
        val pedidos = paquete.requestedPermissions.orEmpty().filterNot { it.startsWith("${contexto.packageName}.") }.toSet()
        // Internet siempre; almacenamiento sólo hasta Android 9 (maxSdkVersion 28), según la versión simulada.
        assertTrue(Manifest.permission.INTERNET in pedidos)
        assertTrue(pedidos.all { it in setOf(Manifest.permission.INTERNET, Manifest.permission.WRITE_EXTERNAL_STORAGE) })
        assertEquals(0, contexto.applicationInfo.flags and ApplicationInfo.FLAG_ALLOW_BACKUP)
        val privacidad = DocumentoLegal.PRIVACIDAD.secciones().flatMap { it.parrafos }.joinToString(" ")
        assertTrue("raw.githubusercontent.com" in privacidad && "copias de seguridad automáticas" in privacidad)
        assertTrue("Almacenamiento, sólo en Android 8 y 9" in privacidad)
    }
}
