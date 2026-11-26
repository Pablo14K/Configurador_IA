package ia.configurador.motor

import ia.configurador.motor.generadores.TipoArchivo
import ia.configurador.motor.reglas.CategoriaAviso
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Genera un zip de muestra por cada plantilla del catálogo incluido en `motor/build/muestras/`, para revisar a mano lo
 * que recibe el usuario. Además comprueba que ninguna plantilla produzca conflictos ni reglas propias rechazadas.
 */
class MuestrasTest {
    @Test
    fun `las tres plantillas nuevas exportan menos de seis mil tokens sin conflictos`() {
        val catalogo = Motor.catalogoIncluido()
        val ids = setOf("aprender_con_ia", "investigacion_con_fuentes", "codigo_prolijo")
        val plantillas = catalogo.plantillas.filter { it.id in ids }
        assertEquals(ids, plantillas.map { it.id }.toSet())
        for (plantilla in plantillas) {
            val fecha = "2026-11-26"
            val base = Motor.nuevoPerfil(catalogo, plantilla.id, plantilla.titulo, plantilla.destinoPrincipal, fecha)
            val perfil = Motor.aplicarPlantilla(catalogo, base, plantilla.id).perfil
            val exportacion = Motor.exportar(catalogo, perfil, fecha)
            val archivo = exportacion.archivos.single { it.tipo == TipoArchivo.REGLAS }
            val tokens = exportacion.tokensPorArchivo.getValue(archivo.ruta)
            val reglas = exportacion.resueltas.getValue(plantilla.destinoPrincipal)
            assertTrue(tokens < 6_000, "${plantilla.id}: $tokens tokens")
            assertTrue(reglas.conflictos.isEmpty() && reglas.faltantes.isEmpty(), plantilla.id)
            assertTrue(exportacion.avisos.none { it.categoria == CategoriaAviso.SEGURIDAD }, plantilla.id)
        }
    }

    @Test
    fun `cada plantilla exporta sin conflictos`() {
        val catalogo = Motor.catalogoIncluido()
        val carpeta = File("build/muestras").apply { deleteRecursively(); mkdirs() }
        for (plantilla in catalogo.plantillas) {
            val base = Motor.nuevoPerfil(catalogo, plantilla.id, plantilla.titulo, plantilla.destinoPrincipal, "2026-11-26")
            val perfil = Motor.aplicarPlantilla(catalogo, base, plantilla.id).perfil
            val exportacion = Motor.exportar(catalogo, perfil, "2026-11-26")
            val conflictos = exportacion.resueltas.values.flatMap { it.conflictos }
            assertTrue(conflictos.isEmpty(), "${plantilla.id}: ${conflictos.map { it.mensaje }}")
            File(carpeta, "${plantilla.id}.zip").outputStream().use { Motor.empaquetar(exportacion.archivos, it) }
            val resumen = buildString {
                appendLine("# ${plantilla.id}")
                exportacion.archivos.forEach { appendLine("${it.ruta}\t${exportacion.tokensPorArchivo[it.ruta]} tokens") }
                appendLine("avisos:")
                exportacion.avisos.forEach { appendLine("- ${it.mensaje}") }
                exportacion.resueltas.forEach { (destino, r) ->
                    r.faltantes.forEach { appendLine("- faltante ($destino): ${it.mensaje}") }
                }
            }
            File(carpeta, "${plantilla.id}.txt").writeText(resumen)
        }
    }
}
