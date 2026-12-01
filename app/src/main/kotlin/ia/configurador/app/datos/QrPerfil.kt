package ia.configurador.app.datos

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.ReaderException
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import ia.configurador.motor.Motor
import ia.configurador.motor.modelo.Catalogo
import ia.configurador.motor.modelo.Perfil
import ia.configurador.motor.reglas.PerfilCompatible
import ia.configurador.motor.reglas.ProblemaPerfil
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.util.Base64
import java.util.UUID
import java.util.zip.DeflaterOutputStream
import java.util.zip.InflaterInputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

private const val PREFIJO_QR = "CIA1:"
// Capacidad en modo byte de la versión 40 con corrección de errores L.
private const val LIMITE_QR = 2953
private const val LIMITE_PERFIL_QR = 1024 * 1024

sealed interface TextoQr {
    data class Listo(val texto: String, val bytes: Int) : TextoQr
    data class DemasiadoGrande(val bytes: Int) : TextoQr
}

fun Perfil.textoQr(): TextoQr {
    // El JSON compacto omite los campos por defecto, incluida la lista vacía de skills.
    val json = Json.encodeToString(copy(skillsTerceros = emptyList())).encodeToByteArray()
    val comprimido = ByteArrayOutputStream()
    DeflaterOutputStream(comprimido).use { it.write(json) }
    val texto = PREFIJO_QR + Base64.getUrlEncoder().withoutPadding().encodeToString(comprimido.toByteArray())
    return if (texto.length <= LIMITE_QR && json.size <= LIMITE_PERFIL_QR) TextoQr.Listo(texto, texto.length)
    else TextoQr.DemasiadoGrande(texto.length)
}

fun imagenQr(texto: String, ladoPx: Int): Bitmap {
    require(ladoPx > 0)
    // Con algunas máscaras, los datos dibujan figuras parecidas a las esquinas del QR y los lectores se confunden aunque la
    // imagen sea perfecta. Se usa la máscara elegida por ZXing si se lee; si no, la primera de las 8 que sí se lea.
    var primera: Bitmap? = null
    for (mascara in listOf<Int?>(null) + (0..7)) {
        val imagen = dibujarQr(texto, ladoPx, mascara)
        if (primera == null) primera = imagen
        if (decodificar(imagen) == texto) {
            if (imagen !== primera) primera.recycle()
            return imagen
        }
        if (imagen !== primera) imagen.recycle()
    }
    return checkNotNull(primera)
}

private fun dibujarQr(texto: String, ladoPx: Int, mascara: Int?): Bitmap {
    val pistas = mutableMapOf<EncodeHintType, Any>(
        EncodeHintType.MARGIN to 2,
        EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.L,
    )
    if (mascara != null) pistas[EncodeHintType.QR_MASK_PATTERN] = mascara
    val matriz = QRCodeWriter().encode(texto, BarcodeFormat.QR_CODE, ladoPx, ladoPx, pistas)
    val pixeles = IntArray(matriz.width * matriz.height) { indice ->
        if (matriz[indice % matriz.width, indice / matriz.width]) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
    }
    return Bitmap.createBitmap(pixeles, matriz.width, matriz.height, Bitmap.Config.ARGB_8888)
}

fun leerTextoQr(imagen: Bitmap): String? = decodificar(imagen)

private fun decodificar(imagen: Bitmap): String? {
    if (imagen.isRecycled) return null
    val legible = if (imagen.config == Bitmap.Config.HARDWARE) {
        imagen.copy(Bitmap.Config.ARGB_8888, false) ?: return null
    } else imagen
    val ancho = legible.width
    val alto = legible.height
    val pixeles = IntArray(ancho * alto)
    try {
        legible.getPixels(pixeles, 0, ancho, 0, 0, ancho, alto)
    } finally {
        if (legible !== imagen) legible.recycle()
    }
    val fuente = RGBLuminanceSource(ancho, alto, pixeles)
    val formatos = DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE)
    // Foto con luz despareja; captura de pantalla (el QR derecho y limpio); y otro binarizador para fotos con poco contraste.
    val intentos = listOf(
        BinaryBitmap(HybridBinarizer(fuente)) to mapOf(formatos, DecodeHintType.TRY_HARDER to true),
        BinaryBitmap(HybridBinarizer(fuente)) to mapOf(formatos, DecodeHintType.PURE_BARCODE to true),
        BinaryBitmap(GlobalHistogramBinarizer(fuente)) to mapOf(formatos, DecodeHintType.TRY_HARDER to true),
    )
    for ((binaria, pistas) in intentos) {
        try {
            return MultiFormatReader().decode(binaria, pistas).text
        } catch (_: ReaderException) {
            // Sigue con el próximo intento.
        }
    }
    return null
}

/** Prepara el perfil y sus avisos para mostrarlos antes de guardarlo mediante [RepositorioPerfiles.importar]. */
fun perfilDesdeTextoQr(texto: String, catalogo: Catalogo): PerfilCompatible {
    if (!texto.startsWith(PREFIJO_QR)) throw ImportacionInvalida("El QR no corresponde a una configuración de Configurador IA.")
    if (texto.length > LIMITE_QR) throw ImportacionInvalida("El texto del QR supera el tamaño permitido.")

    val json = try {
        val comprimido = Base64.getUrlDecoder().decode(texto.substring(PREFIJO_QR.length))
        InflaterInputStream(comprimido.inputStream()).use { it.readHasta(LIMITE_PERFIL_QR) }
            ?.decodeToString(throwOnInvalidSequence = true)
    } catch (_: IllegalArgumentException) {
        throw ImportacionInvalida("El contenido del QR está dañado. Vuelve a compartir la configuración.")
    } catch (_: IOException) {
        throw ImportacionInvalida("El contenido del QR está dañado. Vuelve a compartir la configuración.")
    } ?: throw ImportacionInvalida("El contenido descomprimido del QR supera el límite de 1 MB.")

    val perfil = deserializarPerfil(json).copy(id = UUID.randomUUID().toString(), skillsTerceros = emptyList())
    val revision = Motor.prepararImportacion(catalogo, perfil)
    val avisos = revision.problemas + buildList {
        if (perfil.nombre.isBlank()) add(ProblemaPerfil("nombre", "El perfil no trae nombre.",
            "Se guardará como «Configuración importada» y puedes renombrarlo."))
        add(ProblemaPerfil("skillsTerceros", "Las skills de terceros no se incluyen en el QR",
            "Puedes agregarlas después de importar la configuración."))
    }
    return revision.copy(
        perfil = revision.perfil.copy(nombre = revision.perfil.nombre.ifBlank { "Configuración importada" }),
        problemas = avisos,
    )
}

// Lados máximos con los que se decodifica una foto: primero uno liviano y, si no alcanza, uno con más detalle.
private val LADOS_LECTURA = listOf(2048, 4096)

/**
 * Lee el texto de un QR desde una foto o una captura. Prueba primero con una versión reducida y, si no lo encuentra, con
 * más resolución (un QR chico dentro de una foto grande necesita detalle). Devuelve null si la imagen no trae un QR legible.
 */
internal suspend fun leerQrDeImagen(resolver: ContentResolver, uri: Uri): String? = withContext(Dispatchers.IO) {
    val limites = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    // Con inJustDecodeBounds, decodeStream devuelve null a propósito: sólo llena las medidas.
    val flujo = resolver.openInputStream(uri) ?: throw IOException("No se pudo abrir la imagen.")
    flujo.use { BitmapFactory.decodeStream(it, null, limites) }
    if (limites.outWidth <= 0 || limites.outHeight <= 0) return@withContext null
    val muestras = LADOS_LECTURA.map { lado ->
        var muestra = 1
        while (maxOf(limites.outWidth, limites.outHeight) / muestra > lado) muestra *= 2
        muestra
    }.distinct()
    for (muestra in muestras) {
        val opciones = BitmapFactory.Options().apply { inSampleSize = muestra }
        val imagen = try {
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opciones) }
        } catch (_: OutOfMemoryError) {
            null
        } ?: continue
        try {
            leerTextoQr(imagen)?.let { return@withContext it }
        } catch (_: OutOfMemoryError) {
            // Sin memoria para esta resolución: queda la anterior como resultado (null).
        } finally {
            imagen.recycle()
        }
    }
    null
}

/**
 * Archivo `.configia.json` para compartir cuando la configuración no entra en un QR. Igual que el QR, no lleva las skills
 * de terceros (sus archivos no viajan en un JSON suelto).
 */
internal suspend fun prepararPerfilCompartido(cache: File, perfil: Perfil): File = withContext(Dispatchers.IO) {
    val carpeta = File(cache, "compartir")
    if (!carpeta.mkdirs() && !carpeta.isDirectory) throw IOException("No se pudo preparar el archivo.")
    val unica = java.nio.file.Files.createTempDirectory(carpeta.toPath(), "perfil-").toFile()
    val base = perfil.nombre.trim().replace(Regex("[^\\p{L}\\p{N} _-]"), "").replace(' ', '_').take(60).ifBlank { "configuracion" }
    val archivo = File(unica, "$base.configia.json")
    archivo.writeText(Motor.perfilAJson(perfil.copy(skillsTerceros = emptyList())))
    archivo
}
