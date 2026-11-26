package ia.configurador.app.datos

import android.content.ContentResolver
import android.content.ContentValues
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.annotation.RequiresApi
import ia.configurador.motor.generadores.ArchivoGenerado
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

private fun nombreGuardado(resolver: ContentResolver, uri: Uri, sugerido: String): String = runCatching {
    resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) cursor.getString(0) else null
    }
}.getOrNull()?.takeIf(String::isNotBlank) ?: sugerido
