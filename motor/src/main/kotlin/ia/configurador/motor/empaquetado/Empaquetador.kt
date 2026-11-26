package ia.configurador.motor.empaquetado

import ia.configurador.motor.generadores.ArchivoGenerado
import ia.configurador.motor.generadores.rutaRelativa
import java.io.FilterOutputStream
import java.io.OutputStream
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object Empaquetador {
    fun zip(archivos: List<ArchivoGenerado>, salida: OutputStream) {
        require(archivos.all { rutaRelativa(it.ruta) }) { "El ZIP contiene una ruta relativa inválida." }
        require(archivos.map { it.ruta }.toSet().size == archivos.size) { "El ZIP contiene rutas repetidas." }
        val orden = compareBy<ArchivoGenerado> {
            when (it.ruta) {
                "LEEME.md" -> 0
                "INSTALAR.md" -> 1
                else -> 2
            }
        }.thenBy { it.ruta }
        // La hora DOS del ZIP es local. Se usa la API disponible también en Android 26.
        val fecha = LocalDateTime.of(2026, 1, 1, 0, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val flujo = object : FilterOutputStream(salida) {
            override fun close() = flush()
            override fun write(bytes: ByteArray, inicio: Int, cantidad: Int) = salida.write(bytes, inicio, cantidad)
        }
        ZipOutputStream(flujo, Charsets.UTF_8).use { zip ->
            for (archivo in archivos.sortedWith(orden)) {
                zip.putNextEntry(ZipEntry(archivo.ruta).apply { time = fecha })
                zip.write(archivo.bytes ?: archivo.contenido.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
        }
    }
}
