package ia.configurador.app.ui

import android.app.DownloadManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import ia.configurador.app.datos.PERMISO_ALMACENAMIENTO
import ia.configurador.app.datos.ZipGuardado
import ia.configurador.app.datos.ZipParaDescargar
import ia.configurador.app.datos.guardarDocumentoZip
import ia.configurador.app.datos.guardarEnDescargas
import ia.configurador.app.datos.guardarEnDescargasLegado
import ia.configurador.app.datos.motivoEscritura
import ia.configurador.app.datos.tienePermisoAlmacenamiento
import ia.configurador.app.estado.nombreArchivoZip
import ia.configurador.app.ui.componentes.Espacio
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

    /** Sin el permiso (Android 8 y 9): la persona elige dónde guardar con el selector de Android. */
    fun guardarConSelector(id: String) = gestionar {
        val zip = cargar(id)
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

    /** Directo a Descargas: MediaStore desde Android 10; en Android 8 y 9, con el permiso de almacenamiento. */
    fun guardarDirecto(id: String) = gestionar {
        val zip = cargar(id)
        confirmar(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) guardarEnDescargas(contexto.contentResolver, zip)
            else guardarEnDescargasLegado(contexto, zip),
        )
    }

    var explicarPermiso by rememberSaveable { mutableStateOf<String?>(null) }
    var esperandoPermiso by rememberSaveable { mutableStateOf<String?>(null) }
    val pedirPermiso = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { concedido ->
        val id = esperandoPermiso ?: return@rememberLauncherForActivityResult
        esperandoPermiso = null
        if (concedido) guardarDirecto(id)
        else {
            avisar("Sin el permiso de almacenamiento, elige dónde guardar el .zip. Puedes darlo en Ajustes › Permisos.")
            guardarConSelector(id)
        }
    }
    explicarPermiso?.let { id ->
        DialogoPermisoAlmacenamiento(
            permitir = {
                explicarPermiso = null
                esperandoPermiso = id
                try {
                    pedirPermiso.launch(PERMISO_ALMACENAMIENTO)
                } catch (_: Exception) {
                    esperandoPermiso = null
                    guardarConSelector(id)
                }
            },
            elegirCarpeta = {
                explicarPermiso = null
                guardarConSelector(id)
            },
            cancelar = { explicarPermiso = null },
        )
    }

    val ocupada = escribiendo || pendiente != null || explicarPermiso != null || esperandoPermiso != null
    return DescargaZip(ocupada) { id ->
        if (!ocupada) {
            if (contexto.tienePermisoAlmacenamiento()) guardarDirecto(id) else explicarPermiso = id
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
    val descargas = Intent(DownloadManager.ACTION_VIEW_DOWNLOADS)
    // Un file:// no se puede pasar a otra app (Android lo prohíbe): se abre la lista de Descargas.
    if (zip.uri.scheme == "file") return abrir(descargas)
    val ver = Intent(Intent.ACTION_VIEW).setDataAndType(zip.uri, MIME_ZIP).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    return abrir(ver) || (zip.enDescargas && abrir(descargas))
}

/** Antes del pedido de Android (sólo Android 8 y 9): para qué se usa el permiso y la alternativa sin darlo. */
@Composable
internal fun DialogoPermisoAlmacenamiento(permitir: () -> Unit, elegirCarpeta: () -> Unit, cancelar: () -> Unit) {
    AlertDialog(
        onDismissRequest = cancelar,
        icon = { Icon(Icons.Outlined.FolderOpen, contentDescription = null) },
        title = { Text("Permiso para guardar en Descargas") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Espacio.sm)) {
                Text(
                    "En tu versión de Android, la app necesita el permiso de almacenamiento para guardar el .zip " +
                        "directamente en la carpeta Descargas.",
                )
                Text("Sólo lo usa para guardar los archivos que descargas: no lee tus fotos ni tus otros archivos.")
                Text(
                    "Si prefieres no darlo, puedes elegir dónde guardar cada archivo. Puedes cambiarlo cuando quieras en " +
                        "Ajustes › Permisos.",
                )
            }
        },
        confirmButton = {
            Row {
                TextButton(onClick = elegirCarpeta) { Text("Elegir carpeta") }
                TextButton(onClick = permitir) { Text("Permitir") }
            }
        },
        dismissButton = { TextButton(onClick = cancelar) { Text("Cancelar") } },
    )
}
