package ia.configurador.app.datos

import android.content.ContentResolver
import android.net.Uri
import android.system.ErrnoException
import android.system.OsConstants
import ia.configurador.motor.Motor
import ia.configurador.motor.generadores.ArchivoGenerado
import ia.configurador.motor.modelo.Perfil
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.FileNotFoundException
import java.nio.file.AccessDeniedException
import java.util.zip.ZipException
import kotlinx.serialization.SerializationException
import java.util.zip.ZipInputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val PERFIL_EN_ZIP = "perfil.configia.json"
private const val LIMITE_PERFIL = 4 * 1024 * 1024
private const val LIMITE_ZIP = 32 * 1024 * 1024

internal class ImportacionInvalida(mensaje: String) : IOException(mensaje)

internal suspend fun leerPerfil(resolver: ContentResolver, uri: Uri): Perfil =
    withContext(Dispatchers.IO) {
        val entrada = resolver.openInputStream(uri) ?: throw FileNotFoundException()
        entrada.buffered().use { flujo ->
            flujo.mark(4)
            val firma = ByteArray(4) { flujo.read().toByte() }
            flujo.reset()
            val esZip = firma.contentEquals(byteArrayOf(0x50, 0x4b, 0x03, 0x04)) ||
                firma.contentEquals(byteArrayOf(0x50, 0x4b, 0x05, 0x06))
            val texto = try {
                (if (esZip) leerPerfilZip(flujo) else leerTexto(flujo)).removePrefix("\uFEFF")
            } catch (_: ZipException) {
                throw ImportacionInvalida("El ZIP está dañado. Descarga otra copia o vuelve a exportar el perfil.")
            }
            try {
                val formato = Motor.formatoPerfil(texto)
                if (formato != null && formato > Motor.VERSION_FORMATO) {
                    throw ImportacionInvalida("El perfil es de una versión más nueva. Actualiza Configurador IA y vuelve a importarlo.")
                }
                val perfil = Motor.perfilDesdeJson(texto)
                if (perfil.formato != Motor.VERSION_FORMATO) {
                    throw ImportacionInvalida("El formato del perfil ya no es compatible. Vuelve a exportarlo con una versión actualizada.")
                }
                perfil
            } catch (_: SerializationException) {
                throw ImportacionInvalida("El archivo no es un perfil de Configurador IA. Elige un perfil .configia.json o un ZIP exportado desde la app.")
            } catch (_: IllegalArgumentException) {
                throw ImportacionInvalida("Los datos del perfil no se pueden leer. Prueba con una nueva copia exportada desde Configurador IA.")
            }
        }
    }

private fun leerTexto(flujo: InputStream): String {
    val bytes = ByteArrayOutputStream()
    copiarEntrada(flujo, LIMITE_PERFIL, bytes)
    return bytes.toString(Charsets.UTF_8.name())
}

private fun leerPerfilZip(flujo: InputStream): String = ZipInputStream(flujo).use { zip ->
    var restante = LIMITE_ZIP
    var perfil: String? = null
    var cantidad = 0
    while (true) {
        val entrada = zip.nextEntry ?: break
        if (++cantidad > 4096) throw ImportacionInvalida("El ZIP contiene demasiados archivos. Importa el perfil .configia.json directamente.")
        if (entrada.name == PERFIL_EN_ZIP && !entrada.isDirectory) {
            if (perfil != null) throw ImportacionInvalida("Hay más de un perfil en el ZIP. Extrae el que quieres y elige su archivo .configia.json.")
            val bytes = ByteArrayOutputStream()
            restante -= copiarEntrada(zip, minOf(restante, LIMITE_PERFIL), bytes)
            perfil = bytes.toString(Charsets.UTF_8.name())
        } else {
            restante -= copiarEntrada(zip, restante)
        }
    }
    perfil ?: throw ImportacionInvalida("El ZIP no trae un perfil editable. Vuelve a exportarlo con «Incluir perfil» activado o elige un archivo .configia.json.")
}

private fun copiarEntrada(flujo: InputStream, limite: Int, destino: ByteArrayOutputStream? = null): Int {
    val buffer = ByteArray(8192)
    var total = 0
    while (true) {
        val leidos = flujo.read(buffer)
        if (leidos == -1) return total
        total += leidos
        if (total > limite) throw ImportacionInvalida("El archivo supera el tamaño permitido. Elige solo el perfil o vuelve a exportar un paquete más pequeño.")
        destino?.write(buffer, 0, leidos)
    }
}

internal suspend fun guardarZip(resolver: ContentResolver, uri: Uri, archivos: List<ArchivoGenerado>) =
    withContext(Dispatchers.IO) {
        val salida = resolver.openOutputStream(uri, "wt") ?: throw FileNotFoundException()
        salida.use { Motor.empaquetar(archivos, it) }
    }

internal suspend fun prepararZipCompartido(
    cache: File,
    nombre: String,
    archivos: List<ArchivoGenerado>,
): File = withContext(Dispatchers.IO) {
    val carpeta = File(cache, "compartir")
    if (!carpeta.mkdirs() && !carpeta.isDirectory) throw IOException("No se pudo preparar el ZIP.")
    val vencimiento = System.currentTimeMillis() - 24 * 60 * 60 * 1000L
    carpeta.listFiles().orEmpty().filter { it.lastModified() < vencimiento }.forEach { anterior ->
        anterior.listFiles().orEmpty().forEach { it.delete() }
        anterior.delete()
    }
    val unica = java.nio.file.Files.createTempDirectory(carpeta.toPath(), "zip-").toFile()
    val zip = File(unica, nombre)
    try {
        zip.outputStream().use { Motor.empaquetar(archivos, it) }
        zip
    } catch (error: Exception) {
        zip.delete()
        unica.delete()
        throw error
    }
}


internal fun motivoEscritura(error: Exception, compartiendo: Boolean): String {
    val causas = generateSequence<Throwable>(error) { it.cause }.toList()
    val sinEspacio = causas.any {
        (it is ErrnoException && it.errno == OsConstants.ENOSPC) ||
            it.message.orEmpty().contains("ENOSPC", ignoreCase = true) ||
            it.message.orEmpty().contains("No space left", ignoreCase = true)
    }
    if (sinEspacio) {
        return if (compartiendo) "Falta espacio para preparar el ZIP. Libera espacio y vuelve a compartirlo."
        else "El destino se quedó sin espacio. Libera espacio o elige otra carpeta."
    }
    val sinPermiso = causas.any {
        it is SecurityException || it is FileNotFoundException || it is AccessDeniedException ||
            (it is ErrnoException && it.errno in setOf(OsConstants.EACCES, OsConstants.EPERM, OsConstants.EROFS))
    }
    if (compartiendo) {
        return if (sinPermiso) "Android no permitió usar el archivo temporal. Guarda el ZIP y compártelo desde Archivos."
        else "Android no pudo preparar o enviar el ZIP. Prueba con «Guardar .zip» y compártelo desde Archivos."
    }
    return if (sinPermiso) "El destino elegido no permite escribir. Elige una carpeta con permiso para guardar archivos."
    else "El destino interrumpió el guardado y el ZIP puede haber quedado incompleto. Elige otra carpeta y vuelve a guardarlo."
}
