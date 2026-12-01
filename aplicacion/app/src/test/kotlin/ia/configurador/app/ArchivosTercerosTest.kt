package ia.configurador.app

import ia.configurador.app.datos.ArchivosTerceros
import ia.configurador.app.datos.RepositorioPerfiles
import ia.configurador.app.datos.leerCopia
import ia.configurador.app.datos.leerPerfilZip
import ia.configurador.motor.Motor
import ia.configurador.motor.generadores.ArchivoGenerado
import ia.configurador.motor.modelo.SkillTercero
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.nio.file.Files
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ArchivosTercerosTest {
    @get:Rule
    val temporal = TemporaryFolder()
    private val catalogo = Motor.catalogoIncluido()
    private val fecha = "2026-11-26"
    private val archivos = mapOf("SKILL.md" to "Guía".encodeToByteArray(), "recursos/datos.bin" to byteArrayOf(-1, 0))
    private val perfil = Motor.nuevoPerfil(catalogo, "perfil-uno", "Equipo", "claude-code", fecha).copy(
        skillsTerceros = listOf(SkillTercero("equipo", archivos = archivos.keys.toList())),
    )

    @Test
    fun escribeLeeCopiaYBorraSkills() {
        val raiz = temporal.newFolder("terceros")
        val disco = ArchivosTerceros(raiz)
        disco.guardar(perfil.id, "equipo", archivos)
        assertArrayEquals(archivos.getValue("SKILL.md"), raiz.resolve("perfil-uno/equipo/SKILL.md").readBytes())
        val copia = perfil.copy(id = "copia")
        disco.copiar(perfil, copia.id)
        disco.borrar(perfil.id, "equipo")
        assertTrue(disco.leer(perfil).isEmpty())
        assertArrayEquals(archivos.getValue("recursos/datos.bin"), disco.leer(copia).getValue("equipo").getValue("recursos/datos.bin"))
        disco.borrarPerfil(copia.id)
        assertFalse(raiz.resolve("copia").exists())
    }

    @Test
    fun rechazaLaRutaCompletaAntesDeEscribirYNoSigueEnlaces() {
        val raiz = temporal.newFolder("terceros")
        val disco = ArchivosTerceros(raiz)
        assertThrows(IllegalArgumentException::class.java) {
            disco.guardar(perfil.id, "equipo", archivos + ("../salida" to byteArrayOf(1)))
        }
        assertFalse(raiz.resolve(perfil.id).exists())
        val fuera = temporal.newFolder("fuera")
        Files.createSymbolicLink(raiz.resolve(perfil.id).toPath(), fuera.toPath())
        assertThrows(IOException::class.java) { disco.guardar(perfil.id, "equipo", archivos) }
        assertTrue(fuera.list().orEmpty().isEmpty())
    }

    @Test
    fun recuperaLosAdjuntosDeLosDosTiposDeZipYConservaBinarios() = runTest {
        val repositorio = RepositorioPerfiles(temporal.newFolder("perfiles"), temporal.newFolder("terceros"))
        for (destino in listOf("claude-code", "codex")) {
            val exportado = Motor.exportar(catalogo, perfil.copy(destinoPrincipal = destino), fecha, mapOf("equipo" to archivos))
            val importado = leerPerfilZip(zip(exportado.archivos).inputStream())
            val nombre = if (destino == "claude-code") "equipo_2" else "equipo"
            assertEquals(nombre, importado.perfil.skillsTerceros.single().nombre)
            val guardado = repositorio.importar(importado.perfil, importado.adjuntos)
            val duplicado = checkNotNull(repositorio.duplicar(guardado.id))
            assertArrayEquals(archivos.getValue("recursos/datos.bin"),
                repositorio.leerTerceros(duplicado).getValue(nombre).getValue("recursos/datos.bin"))
        }
        val guardado = repositorio.listar().single { it.id == perfil.id }
        val desactivado = guardado.copy(skillsTerceros = guardado.skillsTerceros.map { it.copy(incluirEnZip = false) })
        repositorio.guardar(desactivado)
        val (archivosCopia, danados) = repositorio.archivosParaCopia()
        assertEquals(0, danados)
        assertTrue(archivosCopia.any { it.ruta == "configuraciones/perfil-uno_terceros/equipo_2/recursos/datos.bin" })
        val recuperado = leerCopia(zip(archivosCopia).inputStream()).perfiles.single { it.perfil.id == guardado.id }
        assertFalse(recuperado.perfil.skillsTerceros.single().incluirEnZip)
        assertTrue(repositorio.importarCopia(listOf(recuperado)).isEmpty())
        assertArrayEquals(archivos.getValue("SKILL.md"), recuperado.adjuntos.getValue("equipo_2").getValue("SKILL.md"))

        val borrado = checkNotNull(repositorio.borrarConAdjuntos(guardado.id))
        assertTrue(repositorio.leerTerceros(desactivado).isEmpty())
        val recuperacion = repositorio.importar(borrado.perfil, borrado.adjuntos)
        assertArrayEquals(archivos.getValue("SKILL.md"),
            repositorio.leerTerceros(recuperacion).getValue("equipo_2").getValue("SKILL.md"))
    }

    private fun zip(archivos: List<ArchivoGenerado>): ByteArray =
        ByteArrayOutputStream().also { Motor.empaquetar(archivos, it) }.toByteArray()
}
