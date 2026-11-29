package ia.configurador.app.ui

import android.app.DownloadManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import ia.configurador.app.datos.AUTORIDAD_DESCARGAS
import ia.configurador.app.datos.MIME_ZIP
import ia.configurador.app.datos.ZipGuardado
import ia.configurador.app.datos.ZipParaDescargar
import ia.configurador.app.datos.guardarDocumentoZip
import ia.configurador.app.datos.guardarEnDescargas
import ia.configurador.app.datos.motivoEscritura
import ia.configurador.app.estado.nombreArchivoZip
import ia.configurador.motor.generadores.Exportacion
import ia.configurador.motor.modelo.Perfil
import ia.configurador.motor.reglas.Gravedad
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

internal class DescargaNoDisponible(val explicacion: String) : Exception(explicacion)

/** La pantalla ya explicó el problema con su propio diálogo (por ejemplo, sin conexión): no se muestra otro mensaje. */
internal class DescargaYaAvisada : Exception()

internal fun prepararDescarga(perfil: Perfil, exportacion: Exportacion?): ZipParaDescargar {
    if (perfil.nombre.isBlank()) throw DescargaNoDisponible("Ponle un nombre a la configuración en el paso IA.")
    val archivos = exportacion?.archivos.orEmpty()
    if (archivos.isEmpty()) {
        val aviso = exportacion?.avisos?.firstOrNull { it.gravedad == Gravedad.ERROR }
        throw DescargaNoDisponible(aviso?.let { "${it.mensaje} ${it.comoSeArregla}" }
            ?: "Incluye al menos un archivo en Exportar y vuelve a descargar.")
    }
    return ZipParaDescargar(perfil.nombreArchivoZip(), archivos)
}

private object CrearZipEnDescargas : ActivityResultContracts.CreateDocument(MIME_ZIP) {
    override fun createIntent(context: Context, input: String): Intent =
        super.createIntent(context, input)
            .putExtra(Intent.EXTRA_LOCAL_ONLY, true)
            .putExtra(DocumentsContract.EXTRA_INITIAL_URI, DocumentsContract.buildRootUri(AUTORIDAD_DESCARGAS, "downloads"))
}

internal data class DescargaZip(val ocupada: Boolean, val iniciar: (String) -> Unit)

@Composable
internal fun recordarDescargaZip(
    mensajes: SnackbarHostState,
    errorSelector: String = "Android no pudo abrir el selector. Usa «Compartir» desde el editor para obtener el ZIP.",
    cargar: suspend (String) -> ZipParaDescargar,
): DescargaZip {
    val contexto = LocalContext.current
    val alcance = rememberCoroutineScope()
    var escribiendo by remember { mutableStateOf(false) }
    var pendiente by rememberSaveable { mutableStateOf<String?>(null) }
    var zipPendiente by remember { mutableStateOf<ZipParaDescargar?>(null) }

    fun avisar(texto: String) {
        alcance.launch { mensajes.showSnackbar(texto, duration = SnackbarDuration.Long) }
    }

    fun confirmar(zip: ZipGuardado) {
        alcance.launch {
            val texto = if (zip.enDescargas) "Se guardó en Descargas/${zip.nombre}"
                else "Se guardó «${zip.nombre}» en la carpeta que elegiste."
            val accion = mensajes.showSnackbar(texto, "Abrir", duration = SnackbarDuration.Long)
            if (accion == SnackbarResult.ActionPerformed && !abrirZip(contexto, zip)) {
                val lugar = if (zip.enDescargas) "Descargas" else "la carpeta que elegiste"
                avisar("No hay una app que pueda abrir el ZIP. Búscalo en $lugar.")
            }
        }
    }

    fun gestionar(operacion: suspend () -> Unit) {
        escribiendo = true
        alcance.launch {
            try {
                operacion()
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (_: DescargaYaAvisada) {
                // Ya se mostró el diálogo correspondiente.
            } catch (error: DescargaNoDisponible) {
                avisar(error.explicacion)
            } catch (error: Exception) {
                avisar(motivoEscritura(error, compartiendo = false, enDescargas = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q))
            } finally {
                escribiendo = false
            }
        }
    }

    val crearDocumento = rememberLauncherForActivityResult(CrearZipEnDescargas) { uri ->
        val id = pendiente
        val zip = zipPendiente
        pendiente = null
        zipPendiente = null
        if (uri != null && id != null) gestionar {
            confirmar(guardarDocumentoZip(contexto.contentResolver, uri, zip ?: cargar(id)))
        }
    }

    return DescargaZip(escribiendo || pendiente != null) { id ->
        if (!escribiendo && pendiente == null) gestionar {
            val zip = cargar(id)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                confirmar(guardarEnDescargas(contexto.contentResolver, zip))
            } else {
                pendiente = id
                zipPendiente = zip
                try {
                    crearDocumento.launch(zip.nombre)
                } catch (_: Exception) {
                    pendiente = null
                    zipPendiente = null
                    throw DescargaNoDisponible(errorSelector)
                }
            }
        }
    }
}

private fun abrirZip(contexto: Context, zip: ZipGuardado): Boolean {
    fun abrir(intent: Intent): Boolean = try {
        contexto.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
    val ver = Intent(Intent.ACTION_VIEW).setDataAndType(zip.uri, MIME_ZIP).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    return abrir(ver) || (zip.enDescargas && abrir(Intent(DownloadManager.ACTION_VIEW_DOWNLOADS)))
}
