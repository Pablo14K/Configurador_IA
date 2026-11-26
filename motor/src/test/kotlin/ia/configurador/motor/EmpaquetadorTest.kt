package ia.configurador.motor

import ia.configurador.motor.generadores.ArchivoGenerado
import ia.configurador.motor.generadores.TipoArchivo
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.time.LocalDateTime
import java.util.zip.ZipInputStream
import org.junit.jupiter.api.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals

class EmpaquetadorTest {
    @Test
    fun `el zip tiene orden fijo, metadatos y contenido reproducibles`() {
        val archivos = listOf(
            ArchivoGenerado("área/código.md", "Revisión", TipoArchivo.REGLAS),
            ArchivoGenerado("INSTALAR.md", "Instalación", TipoArchivo.GUIA),
            ArchivoGenerado("AGENTS.md", "Reglas", TipoArchivo.REGLAS),
            ArchivoGenerado("LEEME.md", "Guía", TipoArchivo.GUIA),
        )
        fun empaquetar(lista: List<ArchivoGenerado>): ByteArray =
            ByteArrayOutputStream().also { Motor.empaquetar(lista, it) }.toByteArray()

        val bytes = empaquetar(archivos)
        assertContentEquals(bytes, empaquetar(archivos.reversed()))
        val entradas = linkedMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(bytes), Charsets.UTF_8).use { zip ->
            while (true) {
                val entrada = zip.nextEntry ?: break
                assertEquals(LocalDateTime.of(2026, 1, 1, 0, 0), entrada.timeLocal)
                entradas[entrada.name] = zip.readBytes().toString(Charsets.UTF_8)
            }
        }
        assertEquals(listOf("LEEME.md", "INSTALAR.md", "AGENTS.md", "área/código.md"), entradas.keys.toList())
        assertEquals(archivos.associate { it.ruta to it.contenido }, entradas)
    }
}
