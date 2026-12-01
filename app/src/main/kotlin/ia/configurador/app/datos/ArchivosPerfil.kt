package ia.configurador.app.datos

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import android.system.ErrnoException
import android.system.OsConstants
import ia.configurador.motor.Motor
import ia.configurador.motor.generadores.ArchivoGenerado
import ia.configurador.motor.generadores.CARPETA_SKILLS_CLAUDE
import ia.configurador.motor.generadores.CARPETA_SKILLS_TERCEROS
import ia.configurador.motor.generadores.Slug
import ia.configurador.motor.generadores.TipoArchivo
import ia.configurador.motor.importacion.LecturaSkills
import ia.configurador.motor.importacion.LimitesSkills
import ia.configurador.motor.importacion.nombreSkillValido
import ia.configurador.motor.importacion.rutaSkill
import ia.configurador.motor.importacion.rutasSkillCompatibles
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
import java.net.URLEncoder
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
    data class Configuracion(val perfil: Perfil, val adjuntos: AdjuntosTerceros = emptyMap()) : ArchivoImportado
    data class Guia(val texto: String, val nombreArchivo: String) : ArchivoImportado
}

internal data class PerfilEnCopia(val ruta: String, val perfil: Perfil, val adjuntos: AdjuntosTerceros = emptyMap())
internal data class CopiaLeida(val perfiles: List<PerfilEnCopia>, val omisiones: List<Aviso>)

private const val EXTENSION_PERFIL = ".configia.json"
private const val CARPETA_COPIA = "configuraciones/"
private const val MAX_ENTRADAS_ZIP = 4096

internal suspend fun leerArchivo(resolver: ContentResolver, uri: Uri): ArchivoImportado =
    withContext(Dispatchers.IO) {
        val entrada = resolver.openInputStream(uri) ?: throw FileNotFoundException()
        entrada.buffered().use { flujo ->
            if (tieneFirmaZip(flujo)) return@withContext leerPerfilZip(flujo)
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

internal suspend fun leerSkills(resolver: ContentResolver, uri: Uri): LecturaSkills = withContext(Dispatchers.IO) {
    val nombre = nombreDocumento(resolver, uri).substringAfterLast('/')
    val limite = if (nombre.endsWith(".zip", ignoreCase = true)) LimitesSkills.ZIP else LimitesSkills.ARCHIVO
    val entrada = resolver.openInputStream(uri) ?: throw FileNotFoundException()
    val bytes = entrada.use { it.readHasta(limite) }
        ?: throw ImportacionInvalida("«$nombre» supera el tamaño permitido de ${limite / (1024 * 1024)} MB.")
    Motor.leerSkills(nombre, bytes)
}

internal fun InputStream.readHasta(limite: Int): ByteArray? {
    val salida = ByteArrayOutputStream()
    val buffer = ByteArray(8192)
    while (true) {
        val leidos = read(buffer)
        if (leidos < 0) return salida.toByteArray()
        if (salida.size() + leidos > limite) return null
        salida.write(buffer, 0, leidos)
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

internal fun deserializarPerfil(texto: String): Perfil {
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

internal fun leerPerfilZip(flujo: InputStream): ArchivoImportado.Configuracion {
    var textoPerfil: String? = null
    val archivos = linkedMapOf<String, ByteArray?>()
    recorrerZip(flujo, { ruta ->
        when {
            ruta == PERFIL_EN_ZIP -> LIMITE_PERFIL
            ruta.startsWith("$CARPETA_SKILLS_CLAUDE/") || ruta.startsWith("$CARPETA_SKILLS_TERCEROS/") -> LimitesSkills.ARCHIVO
            else -> null
        }
    }) { ruta, bytes ->
        if (ruta == PERFIL_EN_ZIP) {
            if (textoPerfil != null) throw ImportacionInvalida("Hay más de un perfil en el ZIP. Extrae el que quieres y elige su archivo .configia.json.")
            textoPerfil = bytes?.decodeToString()
                ?: throw ImportacionInvalida("El perfil supera el tamaño permitido. Prueba con una configuración más pequeña.")
        } else agregarAdjunto(archivos, ruta, bytes)
    }
    val perfil = deserializarPerfil(textoPerfil ?: throw ImportacionInvalida(
        "El ZIP no trae un perfil editable. Vuelve a exportarlo con «Incluir perfil» activado o elige un archivo .configia.json.",
    ))
    val adjuntos = recuperarAdjuntos(perfil, archivos, listOf(CARPETA_SKILLS_TERCEROS, CARPETA_SKILLS_CLAUDE)) { skill, carpeta ->
        carpeta != CARPETA_SKILLS_CLAUDE || skill != Slug.de(perfil.nombre)
    }
    return ArchivoImportado.Configuracion(perfil, adjuntos)
}

private fun carpetaAdjuntos(id: String): String =
    "$CARPETA_COPIA${URLEncoder.encode(id, Charsets.UTF_8.name())}_terceros"

private fun esAdjuntoDeCopia(ruta: String): Boolean =
    ruta.startsWith(CARPETA_COPIA) && ruta.removePrefix(CARPETA_COPIA).let {
        '/' in it && it.substringBefore('/').endsWith("_terceros")
    }

private fun agregarAdjunto(archivos: MutableMap<String, ByteArray?>, ruta: String, bytes: ByteArray?) {
    if (ruta in archivos) throw ImportacionInvalida("El ZIP contiene rutas repetidas de skills.")
    archivos[ruta] = bytes
}

private fun recuperarAdjuntos(
    perfil: Perfil,
    archivos: Map<String, ByteArray?>,
    carpetas: List<String>,
    usarCarpeta: (String, String) -> Boolean = { _, _ -> true },
): AdjuntosTerceros {
    val adjuntos = linkedMapOf<String, Map<String, ByteArray>>()
    var entradas = 0
    for (skill in perfil.skillsTerceros.distinctBy { it.nombre }) {
        if (!nombreSkillValido(skill.nombre)) continue
        val elegidos = linkedMapOf<String, ByteArray>()
        for (carpeta in carpetas) {
            if (!usarCarpeta(skill.nombre, carpeta)) continue
            val prefijo = "$carpeta/${skill.nombre}/"
            val encontrados = archivos.filterKeys { it.startsWith(prefijo) }
            entradas += encontrados.size
            if (entradas > LimitesSkills.ENTRADAS) throw ImportacionInvalida("Se admiten hasta 2.000 entradas de skills.")
            val rutas = skill.archivos.toSet()
            for ((ruta, bytes) in encontrados) {
                val relativa = ruta.removePrefix(prefijo)
                if (rutaSkill(relativa) != relativa) throw ImportacionInvalida("La skill «${skill.nombre}» contiene una ruta inválida.")
                if (rutas.isNotEmpty() && relativa !in rutas) continue
                if (bytes == null) throw ImportacionInvalida("«$relativa» supera los 2 MB por archivo de skill.")
                val anterior = elegidos.putIfAbsent(relativa, bytes)
                if (anterior != null && !anterior.contentEquals(bytes)) {
                    throw ImportacionInvalida("La skill «${skill.nombre}» contiene dos versiones distintas de «$relativa».")
                }
            }
        }
        if (!rutasSkillCompatibles(elegidos.keys)) {
            throw ImportacionInvalida("La skill «${skill.nombre}» contiene rutas incompatibles entre sí.")
        }
        if (elegidos.isNotEmpty()) adjuntos[skill.nombre] = elegidos
    }
    validarLimitesSkills(adjuntos)
    return adjuntos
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
    val archivos = linkedMapOf<String, ByteArray?>()
    recorrerZip(entrada, { ruta ->
        when {
            esAdjuntoDeCopia(ruta) -> LimitesSkills.ARCHIVO
            ruta.endsWith(EXTENSION_PERFIL, ignoreCase = true) -> LIMITE_PERFIL
            else -> null
        }
    }) { ruta, bytes ->
        if (esAdjuntoDeCopia(ruta)) {
            agregarAdjunto(archivos, ruta, bytes)
            return@recorrerZip
        }
        val nombre = ruta.removePrefix(CARPETA_COPIA)
        val problema = when {
            !ruta.startsWith(CARPETA_COPIA) || nombre.any { it in "/\\:*?\"<>|" || it.isISOControl() } ->
                "La ruta del perfil no tiene el formato de una copia de Guardadas."
            bytes == null -> "El perfil supera el tamaño permitido de 4 MiB."
            else -> try {
                perfiles.add(PerfilEnCopia(ruta, deserializarPerfil(bytes.decodeToString())))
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
    val recuperados = perfiles.mapNotNull { entradaPerfil ->
        try {
            entradaPerfil.copy(adjuntos = recuperarAdjuntos(
                entradaPerfil.perfil, archivos, listOf(carpetaAdjuntos(entradaPerfil.perfil.id)),
            ))
        } catch (error: ImportacionInvalida) {
            omisiones.add(avisoCopia(entradaPerfil.ruta, error.message.orEmpty()))
            null
        }
    }
    return CopiaLeida(recuperados, omisiones)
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

internal fun archivosCopia(
    perfiles: List<Perfil>, adjuntosDe: (Perfil) -> AdjuntosTerceros = { emptyMap() },
): List<ArchivoGenerado> = buildList {
    if (perfiles.size >= MAX_ENTRADAS_ZIP) {
        throw ImportacionInvalida("La copia supera el límite de archivos. Exporta configuraciones por separado.")
    }
    val ayuda = "Para recuperar tus configuraciones, abre Guardadas y elige «Importar copia».\n"
    add(ArchivoGenerado("LEEME.txt", ayuda, TipoArchivo.GUIA))
    var restante = LIMITE_ZIP - ayuda.toByteArray(Charsets.UTF_8).size
    val nombres = mutableSetOf<String>()
    for (perfil in perfiles) {
        if (size >= MAX_ENTRADAS_ZIP) {
            throw ImportacionInvalida("La copia supera el límite de archivos. Exporta configuraciones por separado.")
        }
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
        val adjuntos = adjuntosDe(perfil)
        validarLimitesSkills(adjuntos)
        for ((skill, archivos) in adjuntos) {
            for ((ruta, datos) in archivos) {
                restante -= datos.size
                if (restante < 0 || size >= MAX_ENTRADAS_ZIP) {
                    throw ImportacionInvalida("La copia supera los límites de tamaño o cantidad. Exporta configuraciones por separado.")
                }
                add(ArchivoGenerado("${carpetaAdjuntos(perfil.id)}/$skill/$ruta", "", TipoArchivo.SKILL_TERCERO, bytes = datos))
            }
        }
    }
}

private fun recorrerZip(
    flujo: InputStream,
    seleccionar: (String) -> Int?,
    recibir: (String, ByteArray?) -> Unit,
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
                val ruta = entrada.name.replace('\\', '/')
                val maximo = if (entrada.isDirectory) null else seleccionar(ruta)
                val bytes = maximo?.let { ByteArrayOutputStream() }
                val leidos = copiarEntrada(zip, restante, bytes, maximo ?: 0)
                restante -= leidos
                if (maximo != null) recibir(ruta, bytes?.toByteArray()?.takeIf { leidos <= maximo })
            }
        }
    } catch (_: ZipException) {
        throw ImportacionInvalida("El ZIP está dañado. Elige otra copia del archivo.")
    } catch (_: java.io.EOFException) {
        throw ImportacionInvalida("El ZIP está incompleto. Elige otra copia del archivo.")
    }
}

private fun copiarEntrada(
    flujo: InputStream, limite: Int, destino: ByteArrayOutputStream? = null, limiteDestino: Int = LIMITE_PERFIL,
): Int {
    val buffer = ByteArray(8192)
    var total = 0
    while (true) {
        val leidos = flujo.read(buffer)
        if (leidos == -1) return total
        total += leidos
        if (total > limite) throw ImportacionInvalida("El archivo supera el tamaño permitido. Elige un archivo más pequeño.")
        if (total <= limiteDestino) destino?.write(buffer, 0, leidos)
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


internal fun motivoEscritura(error: Exception, compartiendo: Boolean, enDescargas: Boolean = false): String {
    val causas = generateSequence<Throwable>(error) { it.cause }.toList()
    val sinEspacio = causas.any {
        (it is ErrnoException && it.errno == OsConstants.ENOSPC) ||
            it.message.orEmpty().contains("ENOSPC", ignoreCase = true) ||
            it.message.orEmpty().contains("No space left", ignoreCase = true)
    }
    if (sinEspacio) {
        return if (compartiendo) "Falta espacio para preparar el ZIP. Libera espacio y vuelve a compartirlo."
        else if (enDescargas) "No hay espacio en Descargas. Libera espacio y vuelve a descargar."
        else "El destino se quedó sin espacio. Libera espacio o elige otra carpeta."
    }
    val sinPermiso = causas.any {
        it is SecurityException || it is FileNotFoundException || it is AccessDeniedException ||
            (it is ErrnoException && it.errno in setOf(OsConstants.EACCES, OsConstants.EPERM, OsConstants.EROFS))
    }
    if (compartiendo) {
        return if (sinPermiso) "Android no permitió usar el archivo temporal. Guarda el ZIP y compártelo desde Archivos."
        else "Android no pudo preparar o enviar el ZIP. Prueba con «Descargar .zip» y compártelo desde Archivos."
    }
    if (enDescargas) {
        return if (sinPermiso) "Android no permitió escribir en Descargas. Usa «Compartir» desde el editor para obtener el ZIP."
        else "Android interrumpió la escritura en Descargas. Vuelve a descargar o usa «Compartir» desde el editor."
    }
    return if (sinPermiso) "El destino elegido no permite escribir. Elige una carpeta con permiso para guardar archivos."
    else "El destino interrumpió el guardado y el ZIP puede haber quedado incompleto. Elige otra carpeta y vuelve a guardarlo."
}
