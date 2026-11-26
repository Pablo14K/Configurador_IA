package ia.configurador.app

import ia.configurador.app.datos.ImportacionInvalida
import ia.configurador.app.datos.RepositorioPerfiles
import ia.configurador.app.datos.archivosCopia
import ia.configurador.app.datos.leerCopia
import ia.configurador.motor.Motor
import ia.configurador.motor.generadores.ArchivoGenerado
import ia.configurador.motor.generadores.TipoArchivo
import ia.configurador.motor.modelo.Perfil
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ArchivosImportacionTest {
    @get:Rule
    val temporal = TemporaryFolder()

    private val perfil = Perfil(
        id = "mismo-id", nombre = "Reglas de revisión", creadoEl = "2026-11-20",
        modificadoEl = "2026-11-26", destinoPrincipal = "codex",
    )

    @Test
    fun exportaCadaPerfilConRutaUnicaYUnLeemeDeUnaLinea() {
        val perfiles = listOf(perfil, perfil.copy(id = "otro", nombre = "Reglas de revision"))
        val copia = archivosCopia(perfiles)
        assertEquals(setOf(
            "configuraciones/reglas_de_revision.configia.json",
            "configuraciones/reglas_de_revision_2.configia.json",
            "LEEME.txt",
        ), copia.map { it.ruta }.toSet())
        val bytes = comprimir(copia)
        ZipInputStream(bytes.inputStream()).use { zip ->
            assertEquals("LEEME.txt", zip.nextEntry.name)
            assertEquals(1, zip.readBytes().toString(Charsets.UTF_8).trimEnd().lines().size)
        }
        val recuperada = leerCopia(bytes.inputStream())
        assertEquals(perfiles.toSet(), recuperada.perfiles.map { it.perfil }.toSet())
        assertTrue(recuperada.omisiones.isEmpty())
    }

    @Test
    fun copiaParcialConservaLosPerfilesValidosYExplicaCadaOmision() {
        val copia = archivosCopia(listOf(perfil)) + listOf(
            entrada("roto", "{"),
            entrada("nuevo", Motor.perfilAJson(perfil.copy(formato = Motor.VERSION_FORMATO + 1))),
            entrada("grande", "x".repeat(4 * 1024 * 1024 + 1)),
        )
        val leida = leerCopia(comprimir(copia).inputStream())
        assertEquals(perfil, leida.perfiles.single().perfil)
        assertEquals(3, leida.omisiones.size)
        assertTrue(leida.omisiones.any { "roto.configia.json" in it.quePaso && "perfil de Configurador IA" in it.porque })
        assertTrue(leida.omisiones.any { "nuevo.configia.json" in it.quePaso && "versión más nueva" in it.porque })
        assertTrue(leida.omisiones.any { "grande.configia.json" in it.quePaso && "4 MiB" in it.porque })
        assertTrue(leida.omisiones.all { it.comoSeArregla.isNotBlank() })
    }

    @Test
    fun rechazaUnaCopiaQueSuperaElLimiteTotalIncluidosLosArchivosIgnorados() {
        val archivos = archivosCopia(listOf(perfil)) +
            ArchivoGenerado("otros.txt", ".".repeat(32 * 1024 * 1024), TipoArchivo.GUIA)
        val error = assertThrows(ImportacionInvalida::class.java) { leerCopia(comprimir(archivos).inputStream()) }
        assertTrue("tamaño permitido" in error.message.orEmpty())
    }

    @Test
    fun asignaIdsNuevosCuandoCoincidenDentroDeLaCopiaOConUnPerfilGuardado() = runTest {
        val repositorio = RepositorioPerfiles(temporal.root)
        val anterior = perfil.copy(nombre = "Original guardado")
        repositorio.guardar(anterior)
        val otros = listOf(perfil, perfil.copy(nombre = "Reglas alternativas"))
        val copia = leerCopia(comprimir(archivosCopia(otros)).inputStream())
        assertTrue(repositorio.importarCopia(copia.perfiles).isEmpty())
        val guardados = repositorio.listar()
        assertEquals(3, guardados.map { it.id }.toSet().size)
        assertEquals(anterior, repositorio.obtener(anterior.id))
        for (original in otros) {
            val restaurado = guardados.single { it.nombre == original.nombre }
            assertFalse(restaurado.id == anterior.id)
            assertEquals(original.copy(id = restaurado.id), restaurado)
        }
    }

    private fun entrada(nombre: String, contenido: String) =
        ArchivoGenerado("configuraciones/$nombre.configia.json", contenido, TipoArchivo.PERFIL)

    private fun comprimir(archivos: List<ArchivoGenerado>): ByteArray =
        ByteArrayOutputStream().also { Motor.empaquetar(archivos, it) }.toByteArray()
}
