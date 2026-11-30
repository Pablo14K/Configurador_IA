package ia.configurador.app.datos

import android.app.DownloadManager
import android.content.ContentResolver
import android.content.Context
import android.content.ContentValues
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.annotation.RequiresApi
import ia.configurador.motor.generadores.ArchivoGenerado
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal const val MIME_ZIP = "application/zip"
internal const val AUTORIDAD_DESCARGAS = "com.android.providers.downloads.documents"

internal data class ZipParaDescargar(val nombre: String, val archivos: List<ArchivoGenerado>)
internal data class ZipGuardado(val uri: Uri, val nombre: String, val enDescargas: Boolean)

@RequiresApi(Build.VERSION_CODES.Q)
internal suspend fun guardarEnDescargas(resolver: ContentResolver, zip: ZipParaDescargar): ZipGuardado =
    withContext(Dispatchers.IO) {
        val valores = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, zip.nombre)
            put(MediaStore.MediaColumns.MIME_TYPE, MIME_ZIP)
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val coleccion = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val uri = resolver.insert(coleccion, valores) ?: throw IOException("No se pudo crear el archivo.")
        try {
            guardarZip(resolver, uri, zip.archivos)
            val lista = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
            if (resolver.update(uri, lista, null, null) == 0) throw IOException("No se pudo publicar el archivo.")
        } catch (error: Exception) {
            runCatching { resolver.delete(uri, null, null) }
            throw error
        }
        ZipGuardado(uri, nombreGuardado(resolver, uri, zip.nombre), enDescargas = true)
    }

internal suspend fun guardarDocumentoZip(resolver: ContentResolver, uri: Uri, zip: ZipParaDescargar): ZipGuardado =
    withContext(Dispatchers.IO) {
        guardarZip(resolver, uri, zip.archivos)
        val documento = uri.lastPathSegment.orEmpty()
        val enDescargas = uri.authority == AUTORIDAD_DESCARGAS ||
            (uri.authority == "com.android.externalstorage.documents" &&
                documento.substringAfter(':').startsWith("${Environment.DIRECTORY_DOWNLOADS}/"))
        ZipGuardado(uri, nombreGuardado(resolver, uri, zip.nombre), enDescargas)
    }

/**
 * Android 8 y 9 con el permiso de almacenamiento: escribe el .zip en la carpeta pública Descargas sin pisar otro
 * archivo y lo registra en el gestor de descargas, para que aparezca en «Descargas» y se pueda abrir.
 */
@Suppress("DEPRECATION")
internal suspend fun guardarEnDescargasLegado(contexto: Context, zip: ZipParaDescargar): ZipGuardado =
    withContext(Dispatchers.IO) {
        val carpeta = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        if (!carpeta.isDirectory && !carpeta.mkdirs()) throw IOException("No se pudo crear la carpeta Descargas.")
        val archivo = archivoLibre(carpeta, zip.nombre)
        try {
            guardarZip(contexto.contentResolver, Uri.fromFile(archivo), zip.archivos)
        } catch (error: Exception) {
            archivo.delete()
            throw error
        }
        val gestor = contexto.getSystemService(DownloadManager::class.java)
        val uri = runCatching {
            val id = gestor.addCompletedDownload(archivo.name, "Configurador IA", true, MIME_ZIP, archivo.absolutePath,
                archivo.length(), true)
            gestor.getUriForDownloadedFile(id)
        }.getOrNull() ?: Uri.fromFile(archivo)
        ZipGuardado(uri, archivo.name, enDescargas = true)
    }

/** «guia.zip», o «guia (2).zip», «guia (3).zip»… si ya existe. */
internal fun archivoLibre(carpeta: File, nombre: String): File {
    val base = nombre.substringBeforeLast('.', nombre)
    val extension = nombre.substringAfterLast('.', "").let { if (it.isEmpty() || it == nombre) "" else ".$it" }
    return generateSequence(1) { it + 1 }
        .map { n -> File(carpeta, if (n == 1) nombre else "$base ($n)$extension") }
        .first { !it.exists() }
}

private fun nombreGuardado(resolver: ContentResolver, uri: Uri, sugerido: String): String = runCatching {
    resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) cursor.getString(0) else null
    }
}.getOrNull()?.takeIf(String::isNotBlank) ?: sugerido
