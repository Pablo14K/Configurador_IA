package ia.configurador.app.datos

import android.content.ContentResolver
import android.net.Uri
import ia.configurador.motor.Motor
import ia.configurador.motor.generadores.ArchivoGenerado
import ia.configurador.motor.modelo.Perfil
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.util.zip.ZipInputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val PERFIL_EN_ZIP = "perfil.configia.json"
private const val LIMITE_PERFIL = 4 * 1024 * 1024
private const val LIMITE_ZIP = 32 * 1024 * 1024

internal class ImportacionInvalida(mensaje: String) : IOException(mensaje)

internal suspend fun leerPerfil(resolver: ContentResolver, uri: Uri): Perfil =
    withContext(Dispatchers.IO) {
        val entrada = resolver.openInputStream(uri) ?: throw IOException("No se pudo abrir el archivo.")
        entrada.buffered().use { flujo ->
            flujo.mark(4)
            val firma = ByteArray(4) { flujo.read().toByte() }
            flujo.reset()
            val esZip = firma.contentEquals(byteArrayOf(0x50, 0x4b, 0x03, 0x04)) ||
                firma.contentEquals(byteArrayOf(0x50, 0x4b, 0x05, 0x06))
            val texto = if (esZip) leerPerfilZip(flujo) else leerTexto(flujo)
            Motor.perfilDesdeJson(texto.removePrefix("\uFEFF"))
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
        if (++cantidad > 4096) throw ImportacionInvalida("El ZIP contiene demasiados archivos.")
        if (entrada.name == PERFIL_EN_ZIP && !entrada.isDirectory) {
            if (perfil != null) throw ImportacionInvalida("Hay más de un perfil en el ZIP.")
            val bytes = ByteArrayOutputStream()
            restante -= copiarEntrada(zip, minOf(restante, LIMITE_PERFIL), bytes)
            perfil = bytes.toString(Charsets.UTF_8.name())
        } else {
            restante -= copiarEntrada(zip, restante)
        }
    }
    perfil ?: throw ImportacionInvalida("El ZIP no incluye un perfil.")
}

private fun copiarEntrada(flujo: InputStream, limite: Int, destino: ByteArrayOutputStream? = null): Int {
    val buffer = ByteArray(8192)
    var total = 0
    while (true) {
        val leidos = flujo.read(buffer)
        if (leidos == -1) return total
        total += leidos
        if (total > limite) throw ImportacionInvalida("El archivo supera el tamaño permitido.")
        destino?.write(buffer, 0, leidos)
    }
}

internal suspend fun guardarZip(resolver: ContentResolver, uri: Uri, archivos: List<ArchivoGenerado>) =
    withContext(Dispatchers.IO) {
        val salida = resolver.openOutputStream(uri, "wt") ?: throw IOException("No se pudo abrir el destino.")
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
