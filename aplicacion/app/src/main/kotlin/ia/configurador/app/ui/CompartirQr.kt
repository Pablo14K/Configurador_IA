package ia.configurador.app.ui

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import ia.configurador.app.datos.TextoQr
import ia.configurador.app.datos.imagenQr
import ia.configurador.app.datos.prepararPerfilCompartido
import ia.configurador.app.datos.textoQr
import ia.configurador.app.ui.componentes.DialogoCompartirQr
import ia.configurador.motor.modelo.Perfil
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Lado del QR en píxeles: nítido en pantallas grandes y liviano de generar.
private const val LADO_QR_PX = 960

private sealed interface QrGenerado {
    data class Imagen(val imagen: ImageBitmap) : QrGenerado
    data object DemasiadoGrande : QrGenerado
}

/** Genera el QR de [perfil] fuera del hilo principal y lo muestra; si no entra, ofrece compartirlo como archivo. */
@Composable
internal fun CompartirPerfilPorQr(perfil: Perfil, alCerrar: () -> Unit) {
    val contexto = LocalContext.current
    val alcance = rememberCoroutineScope()
    var generado by remember(perfil) { mutableStateOf<QrGenerado?>(null) }
    LaunchedEffect(perfil) {
        generado = withContext(Dispatchers.Default) {
            try {
                when (val qr = perfil.textoQr()) {
                    is TextoQr.Listo -> QrGenerado.Imagen(imagenQr(qr.texto, LADO_QR_PX).asImageBitmap())
                    is TextoQr.DemasiadoGrande -> QrGenerado.DemasiadoGrande
                }
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (_: Exception) {
                QrGenerado.DemasiadoGrande
            }
        }
    }
    DialogoCompartirQr(
        nombre = perfil.nombre,
        imagen = (generado as? QrGenerado.Imagen)?.imagen,
        demasiadoGrande = generado == QrGenerado.DemasiadoGrande,
        alCompartirArchivo = {
            alcance.launch {
                try {
                    val archivo = prepararPerfilCompartido(contexto.cacheDir, perfil)
                    val uri = FileProvider.getUriForFile(contexto, "${contexto.packageName}.archivos", archivo)
                    val envio = Intent(Intent.ACTION_SEND).apply {
                        type = "application/json"
                        clipData = ClipData.newRawUri(archivo.name, uri)
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    contexto.startActivity(Intent.createChooser(envio, "Compartir configuración"))
                    alCerrar()
                } catch (cancelacion: CancellationException) {
                    throw cancelacion
                } catch (_: Exception) {
                    // Sin app para recibirlo o sin espacio: el diálogo queda abierto para volver a intentar.
                }
            }
        },
        alCerrar = alCerrar,
    )
}

/** Las dos formas de leer un QR sin pedir el permiso de cámara: la app de cámara del sistema o una imagen guardada. */
internal class LectorQr(val tomarFoto: () -> Unit, val elegirImagen: () -> Unit)

@Composable
internal fun rememberLectorQr(alLeer: (Uri) -> Unit, alFallar: (String) -> Unit): LectorQr {
    val contexto = LocalContext.current
    // La ruta sobrevive si Android recrea la actividad mientras la cámara está abierta.
    var rutaFoto by rememberSaveable { mutableStateOf<String?>(null) }
    val camara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { tomada ->
        val ruta = rutaFoto
        if (tomada && ruta != null) {
            alLeer(FileProvider.getUriForFile(contexto, "${contexto.packageName}.archivos", File(ruta)))
        }
    }
    val galeria = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) alLeer(uri)
    }
    return remember(camara, galeria) {
        LectorQr(
            tomarFoto = {
                try {
                    val carpeta = File(contexto.cacheDir, "qr").apply { mkdirs() }
                    carpeta.listFiles().orEmpty().forEach { it.delete() }
                    val foto = File(carpeta, "foto_qr.jpg")
                    rutaFoto = foto.absolutePath
                    camara.launch(FileProvider.getUriForFile(contexto, "${contexto.packageName}.archivos", foto))
                } catch (_: ActivityNotFoundException) {
                    alFallar("No hay una app de cámara disponible. Saca una captura del QR y usa «Elegir una imagen».")
                } catch (_: Exception) {
                    alFallar("No se pudo abrir la cámara. Prueba con «Elegir una imagen».")
                }
            },
            elegirImagen = {
                try {
                    galeria.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                } catch (_: ActivityNotFoundException) {
                    alFallar("No hay una app para elegir imágenes en este teléfono.")
                }
            },
        )
    }
}
