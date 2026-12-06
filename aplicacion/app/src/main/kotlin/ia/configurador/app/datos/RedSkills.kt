package ia.configurador.app.datos

import ia.configurador.motor.importacion.UrlsSkills
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.net.ConnectException
import java.net.HttpURLConnection
import java.net.NoRouteToHostException
import java.net.URI
import java.net.UnknownHostException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.runInterruptible

internal fun interface RedSkills {
    suspend fun bajar(url: String, limiteBytes: Int): ByteArray

    /**
     * Baja [url] a [destino] sin juntar el archivo en memoria (para el catálogo, que no tiene tope fijo). Por defecto usa
     * [bajar]; la red real lo escribe a medida que llega.
     */
    suspend fun bajarAArchivo(url: String, limiteBytes: Long, destino: File) {
        val bytes = bajar(url, limiteBytes.coerceAtMost(Int.MAX_VALUE.toLong()).toInt())
        runInterruptible(Dispatchers.IO) { destino.writeBytes(bytes) }
    }
}

internal open class FalloDescargaSkill(mensaje: String) : IOException(mensaje)

/** El teléfono no tiene conexión: la pantalla lo explica con un diálogo y la opción de reintentar. */
internal class SinConexionSkill : FalloDescargaSkill(SKILL_SIN_CONEXION)
internal class FuenteRedirigida : FalloDescargaSkill("La fuente redirigió el archivo: no se instala")
internal class DescargaDemasiadoGrande : FalloDescargaSkill(SKILL_ARCHIVO_GRANDE)
/** La fuente respondió 404 o 410: el archivo pedido no está (o el repositorio no es público). */
internal class ArchivoNoEncontrado : FalloDescargaSkill(
    "$SKILL_CAMBIADA. La fuente ya no ofrece el archivo revisado. Espera una actualización del catálogo.",
)

internal const val SKILL_CAMBIADA = "El archivo cambió desde la revisión: no se instala"
internal const val SKILL_SIN_CONEXION =
    "No se pudo descargar la skill. No hay conexión con la fuente. Comprueba tu conexión a Internet y vuelve a intentarlo."
internal const val SKILL_SERVIDOR =
    "No se pudo descargar la skill. La fuente no respondió con el archivo. Vuelve a intentarlo más tarde."
internal const val SKILL_ARCHIVO_GRANDE =
    "No se pudo descargar la skill. El archivo supera el límite de 2 MB. Elige otra skill del catálogo."

internal object RedSkillsGitHub : RedSkills {
    override suspend fun bajar(url: String, limiteBytes: Int): ByteArray {
        val salida = ByteArrayOutputStream()
        descargar(url, limiteBytes.toLong(), salida)
        return salida.toByteArray()
    }

    override suspend fun bajarAArchivo(url: String, limiteBytes: Long, destino: File) {
        destino.outputStream().buffered().use { descargar(url, limiteBytes, it) }
    }

    private suspend fun descargar(url: String, limiteBytes: Long, salida: OutputStream) {
        val uri = URI(url)
        require(uri.scheme == "https" && uri.rawAuthority in UrlsSkills.HOSTS &&
            uri.rawQuery == null && uri.rawFragment == null)
        val contexto = currentCoroutineContext()
        runInterruptible(Dispatchers.IO) {
            val conexion = uri.toURL().openConnection() as HttpURLConnection
            try {
                conexion.connectTimeout = 15_000
                conexion.readTimeout = 15_000
                conexion.instanceFollowRedirects = false
                conexion.useCaches = false
                when (conexion.responseCode) {
                    HttpURLConnection.HTTP_OK -> Unit
                    in 300..399 -> throw FuenteRedirigida()
                    HttpURLConnection.HTTP_NOT_FOUND, HttpURLConnection.HTTP_GONE -> throw ArchivoNoEncontrado()
                    else -> throw FalloDescargaSkill(SKILL_SERVIDOR)
                }
                if ((conexion.getHeaderField("Content-Length")?.toLongOrNull() ?: 0L) > limiteBytes)
                    throw DescargaDemasiadoGrande()
                conexion.inputStream.use { entrada ->
                    val buffer = ByteArray(8192)
                    var escritos = 0L
                    while (true) {
                        contexto.ensureActive()
                        val leidos = entrada.read(buffer)
                        if (leidos == -1) break
                        if (leidos > limiteBytes - escritos) throw DescargaDemasiadoGrande()
                        salida.write(buffer, 0, leidos)
                        escritos += leidos
                    }
                }
            } finally {
                conexion.disconnect()
            }
        }
    }
}

internal fun IOException.sinConexion(): Boolean =
    this is SinConexionSkill || this is UnknownHostException || this is NoRouteToHostException || this is ConnectException

internal fun IOException.comoFalloDescarga(): FalloDescargaSkill = when {
    this is FalloDescargaSkill -> this
    sinConexion() -> SinConexionSkill()
    else -> FalloDescargaSkill(SKILL_SERVIDOR)
}
