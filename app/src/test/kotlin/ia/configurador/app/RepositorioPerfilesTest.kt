package ia.configurador.app

import ia.configurador.app.datos.RepositorioPerfiles
import ia.configurador.app.datos.PerfilDanado
import ia.configurador.motor.modelo.Perfil
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class RepositorioPerfilesTest {
    @get:Rule
    val temporal = TemporaryFolder()

    @Test
    fun guardaYReemplazaUnPerfil() = runTest {
        val repositorio = RepositorioPerfiles(temporal.root)
        val perfil = perfil("Original", "2026-11-20")
        repositorio.guardar(perfil)
        assertEquals(perfil, repositorio.obtener(perfil.id))
        val editado = perfil.copy(nombre = "Editado")
        repositorio.guardar(editado)
        assertEquals(listOf(editado), repositorio.listar())
        assertEquals(listOf("${perfil.id}.configia.json"), temporal.root.listFiles().orEmpty().map { it.name })
    }

    @Test
    fun listaPorFechaDescendenteEIgnoraUnArchivoRoto() = runTest {
        val repositorio = RepositorioPerfiles(temporal.root)
        val reciente = perfil("Reciente", "2026-11-26")
        val anterior = perfil("Anterior", "2026-11-20")
        repositorio.guardar(reciente)
        repositorio.guardar(anterior)
        temporal.root.resolve("roto.configia.json").writeText("{")
        assertEquals(listOf(reciente, anterior), repositorio.listar())
    }

    @Test
    fun ofreceBorrarElArchivoDanadoSinBorrarUnPerfilValido() = runTest {
        val repositorio = RepositorioPerfiles(temporal.root)
        val perfil = perfil("Conservar", "2026-11-26")
        repositorio.guardar(perfil)
        val roto = temporal.root.resolve("roto.configia.json").apply { writeText("{") }
        assertEquals(listOf("roto"), repositorio.inventario().danados)
        val rechazo = runCatching { repositorio.abrir("roto") }.exceptionOrNull()
        assertTrue(rechazo is PerfilDanado)
        repositorio.borrarDanado("roto")
        assertFalse(roto.exists())
        assertTrue(runCatching { repositorio.borrarDanado(perfil.id) }.isFailure)
        assertEquals(perfil, repositorio.abrir(perfil.id))
    }

    @Test
    fun desempataLaMismaFechaPorLaUltimaEscritura() = runTest {
        val repositorio = RepositorioPerfiles(temporal.root)
        val anterior = perfil("Alfa", "2026-11-26")
        val reciente = perfil("Beta", "2026-11-26")
        repositorio.guardar(anterior)
        repositorio.guardar(reciente)
        val ahora = System.currentTimeMillis()
        assertTrue(temporal.root.resolve("${anterior.id}.configia.json").setLastModified(ahora - 10_000))
        assertTrue(temporal.root.resolve("${reciente.id}.configia.json").setLastModified(ahora))
        assertEquals(listOf(reciente, anterior), repositorio.listar())
    }

    @Test
    fun borraYDevuelveElPerfilParaDeshacer() = runTest {
        val repositorio = RepositorioPerfiles(temporal.root)
        val perfil = perfil("Original", "2026-11-26")
        repositorio.guardar(perfil)
        assertEquals(perfil, repositorio.borrar(perfil.id))
        assertNull(repositorio.obtener(perfil.id))
        assertNull(repositorio.borrar(perfil.id))
        assertFalse(temporal.root.resolve("${perfil.id}.configia.json").exists())
    }

    @Test
    fun duplicaConIdYFechasNuevos() = runTest {
        val repositorio = RepositorioPerfiles(temporal.root)
        val perfil = perfil("Original", "2026-11-20")
        repositorio.guardar(perfil)
        val copia = checkNotNull(repositorio.duplicar(perfil.id))
        val hoy = LocalDate.now().toString()
        assertNotEquals(perfil.id, copia.id)
        assertEquals(perfil.copy(id = copia.id, nombre = "Original (copia)", creadoEl = hoy, modificadoEl = hoy), copia)
        assertEquals(perfil, repositorio.obtener(perfil.id))
        assertEquals(copia, repositorio.obtener(copia.id))
    }

    @Test
    fun importarDosVecesConservaElPrimero() = runTest {
        val repositorio = RepositorioPerfiles(temporal.root)
        val perfil = perfil("Original", "2026-11-20")
        val original = repositorio.importar(perfil)
        val copia = repositorio.importar(perfil.copy(nombre = "Importado de nuevo"))
        assertEquals(perfil, original)
        assertNotEquals(original.id, copia.id)
        assertEquals(original, repositorio.obtener(original.id))
        assertEquals(copia, repositorio.obtener(copia.id))
    }

    private fun perfil(nombre: String, fecha: String) = Perfil(
        id = UUID.randomUUID().toString(), nombre = nombre,
        creadoEl = fecha, modificadoEl = fecha, destinoPrincipal = "codex",
    )
}
