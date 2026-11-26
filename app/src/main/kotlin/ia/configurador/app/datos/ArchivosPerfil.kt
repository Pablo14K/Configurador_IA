package ia.configurador.app.datos

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import android.system.ErrnoException
import android.system.OsConstants
import ia.configurador.motor.Motor
import ia.configurador.motor.generadores.ArchivoGenerado
import ia.configurador.motor.generadores.Slug
import ia.configurador.motor.generadores.TipoArchivo
import ia.configurador.motor.modelo.Perfil
import ia.configurador.motor.reglas.Aviso
import ia.configurador.motor.reglas.CategoriaAviso
import ia.configurador.motor.reglas.Gravedad
import ia.configurador.motor.reglas.LugarAviso
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.io.InputStream
import java.nio.file.AccessDeniedException
import java.util.zip.ZipException
import java.util.zip.ZipInputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException

private const val PERFIL_EN_ZIP = "perfil.configia.json"
private const val LIMITE_PERFIL = 4 * 1024 * 1024
private const val LIMITE_ZIP = 32 * 1024 * 1024

internal class ImportacionInvalida(mensaje: String) : IOException(mensaje)

internal sealed interface ArchivoImportado {
    data class Configuracion(val perfil: Perfil) : ArchivoImportado
    data class Guia(val texto: String, val nombreArchivo: String) : ArchivoImportado
}

internal data class PerfilEnCopia(val ruta: String, val perfil: Perfil)
internal data class CopiaLeida(val perfiles: List<PerfilEnCopia>, val omisiones: List<Aviso>)

private const val EXTENSION_PERFIL = ".configia.json"
private const val CARPETA_COPIA = "configuraciones/"
private const val MAX_ENTRADAS_ZIP = 4096

internal suspend fun leerArchivo(resolver: ContentResolver, uri: Uri): ArchivoImportado =
    withContext(Dispatchers.IO) {
        val entrada = resolver.openInputStream(uri) ?: throw FileNotFoundException()
        entrada.buffered().use { flujo ->
            if (tieneFirmaZip(flujo)) return@withContext ArchivoImportado.Configuracion(leerPerfilZip(flujo))
            val nombre = nombreDocumento(resolver, uri)
            val extension = nombre.substringAfterLast('.').lowercase()
            when {
                extension == "zip" -> throw ImportacionInvalida("El ZIP está dañado. Elige otra copia del archivo.")
                extension in setOf("md", "mdc", "txt", "windsurfrules") ||
                    (extension != "json" && runCatching { resolver.getType(uri) }.getOrNull()?.startsWith("text/") == true) ->
                    ArchivoImportado.Guia(leerTexto(flujo), nombre)
                else -> ArchivoImportado.Configuracion(deserializarPerfil(leerTexto(flujo)))
            }
        }
    }

private fun nombreDocumento(resolver: ContentResolver, uri: Uri): String {
    val nombre = if (uri.scheme == ContentResolver.SCHEME_CONTENT) runCatching {
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            val columna = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (columna >= 0 && cursor.moveToFirst()) cursor.getString(columna) else null
        }
    }.getOrNull() else null
    // Algunos proveedores identifican el documento por una ruta interna. Sirve para reconocer .windsurf.
    val segmento = if (uri.scheme == ContentResolver.SCHEME_FILE) uri.path.orEmpty()
    else uri.pathSegments.lastOrNull().orEmpty()
    val ruta = segmento.substringAfter(':')
    return if (nombre.isNullOrBlank() || (ruta.endsWith("/$nombre") && ".windsurf" in ruta.split('/'))) ruta
    else nombre
}

private fun tieneFirmaZip(flujo: InputStream): Boolean {
    flujo.mark(4)
    val firma = ByteArray(4) { flujo.read().toByte() }
    flujo.reset()
    return firma.contentEquals(byteArrayOf(0x50, 0x4b, 0x03, 0x04)) ||
        firma.contentEquals(byteArrayOf(0x50, 0x4b, 0x05, 0x06))
}

private fun deserializarPerfil(texto: String): Perfil {
    val datos = texto.removePrefix("\uFEFF")
    try {
        val formato = Motor.formatoPerfil(datos)
        if (formato != null && formato > Motor.VERSION_FORMATO) {
            throw ImportacionInvalida("El perfil es de una versión más nueva. Actualiza Configurador IA y vuelve a importarlo.")
        }
        val perfil = Motor.perfilDesdeJson(datos)
        if (perfil.formato != Motor.VERSION_FORMATO) {
            throw ImportacionInvalida("El formato del perfil ya no es compatible. Vuelve a exportarlo con una versión actualizada.")
        }
        return perfil
    } catch (_: SerializationException) {
        throw ImportacionInvalida("El archivo no es un perfil de Configurador IA. Elige una copia exportada desde la app.")
    } catch (_: IllegalArgumentException) {
        throw ImportacionInvalida("Los datos del perfil no se pueden leer. Prueba con una nueva copia exportada desde Configurador IA.")
    }
}

private fun leerTexto(flujo: InputStream): String {
    val bytes = ByteArrayOutputStream()
    copiarEntrada(flujo, LIMITE_PERFIL, bytes)
    return bytes.toString(Charsets.UTF_8.name())
}

private fun leerPerfilZip(flujo: InputStream): Perfil {
    var perfil: String? = null
    recorrerZip(flujo, { it == PERFIL_EN_ZIP }) { _, texto ->
        if (perfil != null) throw ImportacionInvalida("Hay más de un perfil en el ZIP. Extrae el que quieres y elige su archivo .configia.json.")
        perfil = texto ?: throw ImportacionInvalida("El perfil supera el tamaño permitido. Prueba con una configuración más pequeña.")
    }
    return deserializarPerfil(perfil ?: throw ImportacionInvalida(
        "El ZIP no trae un perfil editable. Vuelve a exportarlo con «Incluir perfil» activado o elige un archivo .configia.json.",
    ))
}

internal suspend fun leerCopia(resolver: ContentResolver, uri: Uri): CopiaLeida = withContext(Dispatchers.IO) {
    val entrada = resolver.openInputStream(uri) ?: throw FileNotFoundException()
    entrada.buffered().use(::leerCopia)
}

internal fun leerCopia(flujo: InputStream): CopiaLeida {
    val entrada = if (flujo.markSupported()) flujo else flujo.buffered()
    if (!tieneFirmaZip(entrada)) throw ImportacionInvalida("El archivo no es un ZIP. Elige una copia de Guardadas.")
    val perfiles = mutableListOf<PerfilEnCopia>()
    val omisiones = mutableListOf<Aviso>()
    recorrerZip(entrada, { it.endsWith(EXTENSION_PERFIL, ignoreCase = true) }) { ruta, texto ->
        val nombre = ruta.removePrefix(CARPETA_COPIA)
        val problema = when {
            !ruta.startsWith(CARPETA_COPIA) || nombre.any { it in "/\\:*?\"<>|" || it.isISOControl() } ->
                "La ruta del perfil no tiene el formato de una copia de Guardadas."
            texto == null -> "El perfil supera el tamaño permitido de 4 MiB."
            else -> try {
                perfiles.add(PerfilEnCopia(ruta, deserializarPerfil(texto)))
                null
            } catch (error: ImportacionInvalida) {
                error.message
            }
        }
        if (problema != null) omisiones.add(avisoCopia(ruta, problema))
    }
    if (perfiles.isEmpty() && omisiones.isEmpty()) {
        throw ImportacionInvalida("El ZIP no contiene configuraciones. Elige una copia creada con «Exportar todas».")
    }
    return CopiaLeida(perfiles, omisiones)
}

internal fun avisoCopia(
    ruta: String,
    motivo: String,
    solucion: String = "Recupera ese perfil desde el dispositivo de origen y vuelve a exportarlo.",
): Aviso {
    val nombre = ruta.substringAfterLast('/').filterNot(Char::isISOControl).take(160).ifBlank { "Perfil sin nombre" }
    return Aviso(
        Gravedad.ADVERTENCIA, CategoriaAviso.ARCHIVO, "Perfil sin importar",
        "«$nombre» quedó fuera de la copia importada.", motivo, solucion, LugarAviso.Archivo(ruta),
    )
}

internal fun archivosCopia(perfiles: List<Perfil>): List<ArchivoGenerado> = buildList {
    if (perfiles.size >= MAX_ENTRADAS_ZIP) {
        throw ImportacionInvalida("La copia supera el límite de archivos. Exporta configuraciones por separado.")
    }
    val ayuda = "Para recuperar tus configuraciones, abre Guardadas y elige «Importar copia».\n"
    add(ArchivoGenerado("LEEME.txt", ayuda, TipoArchivo.GUIA))
    var restante = LIMITE_ZIP - ayuda.toByteArray(Charsets.UTF_8).size
    val nombres = mutableSetOf<String>()
    for (perfil in perfiles) {
        val base = Slug.de(perfil.nombre)
        var nombre = base
        var sufijo = 2
        while (!nombres.add(nombre)) nombre = "${base}_${sufijo++}"
        val contenido = Motor.perfilAJson(perfil)
        val bytes = contenido.toByteArray(Charsets.UTF_8).size
        if (bytes > LIMITE_PERFIL || bytes > restante) {
            throw ImportacionInvalida("La copia supera el tamaño que la app puede volver a importar. Exporta configuraciones por separado.")
        }
        restante -= bytes
        add(ArchivoGenerado("$CARPETA_COPIA$nombre$EXTENSION_PERFIL", contenido, TipoArchivo.PERFIL))
    }
}

private fun recorrerZip(
    flujo: InputStream,
    seleccionar: (String) -> Boolean,
    recibir: (String, String?) -> Unit,
) {
    try {
        ZipInputStream(flujo).use { zip ->
            var restante = LIMITE_ZIP
            var cantidad = 0
            while (true) {
                val entrada = zip.nextEntry ?: break
                if (++cantidad > MAX_ENTRADAS_ZIP) {
                    throw ImportacionInvalida("El ZIP contiene demasiados archivos. Elige una copia más pequeña.")
                }
                val guardar = !entrada.isDirectory && seleccionar(entrada.name)
                val bytes = if (guardar) ByteArrayOutputStream() else null
                val leidos = copiarEntrada(zip, restante, bytes)
                restante -= leidos
                if (bytes != null) recibir(entrada.name, if (leidos <= LIMITE_PERFIL) bytes.toString(Charsets.UTF_8.name()) else null)
            }
        }
    } catch (_: ZipException) {
        throw ImportacionInvalida("El ZIP está dañado. Elige otra copia del archivo.")
    } catch (_: java.io.EOFException) {
        throw ImportacionInvalida("El ZIP está incompleto. Elige otra copia del archivo.")
    }
}

private fun copiarEntrada(flujo: InputStream, limite: Int, destino: ByteArrayOutputStream? = null): Int {
    val buffer = ByteArray(8192)
    var total = 0
    while (true) {
        val leidos = flujo.read(buffer)
        if (leidos == -1) return total
        total += leidos
        if (total > limite) throw ImportacionInvalida("El archivo supera el tamaño permitido. Elige un archivo más pequeño.")
        if (total <= LIMITE_PERFIL) destino?.write(buffer, 0, leidos)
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
