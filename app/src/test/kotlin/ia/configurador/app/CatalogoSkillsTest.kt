package ia.configurador.app

import ia.configurador.app.datos.AVISO_DETECCION
import ia.configurador.app.datos.DescargaDemasiadoGrande
import ia.configurador.app.datos.FalloDescargaSkill
import ia.configurador.app.datos.FuenteRedirigida
import ia.configurador.app.datos.RedSkills
import ia.configurador.app.datos.RedSkillsGitHub
import ia.configurador.app.datos.RepositorioPerfiles
import ia.configurador.app.datos.SKILL_ARCHIVO_GRANDE
import ia.configurador.app.datos.SKILL_CAMBIADA
import ia.configurador.app.datos.SKILL_SERVIDOR
import ia.configurador.app.datos.SKILL_SIN_CONEXION
import ia.configurador.app.datos.SinConexionSkill
import ia.configurador.app.datos.buscarSkills
import ia.configurador.app.datos.descargarSkill
import ia.configurador.app.datos.estaAgregada
import ia.configurador.app.datos.zipSkill
import ia.configurador.app.ui.tamanoLegible
import ia.configurador.motor.Motor
import ia.configurador.motor.importacion.UrlsSkills
import ia.configurador.motor.modelo.ArchivoCatalogado
import ia.configurador.motor.modelo.CatalogoSkills
import ia.configurador.motor.modelo.CategoriaSkill
import ia.configurador.motor.modelo.SkillCatalogada
import ia.configurador.motor.modelo.SkillTercero
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.security.MessageDigest
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CatalogoSkillsTest {
    @get:Rule val temporal = TemporaryFolder()

    private val contenido = "Revisa el diseño.".encodeToByteArray()
    private val skill = skillDePrueba(contenido)
    private val url = UrlsSkills.archivo(skill, skill.archivos.single())
    private val escritura = skill.copy(
        id = "escritura", titulo = "Edición de párrafos", categoria = "documentos", descripcion = "Corrige el tono.",
        repositorio = "autor/escritura", nombreRepositorio = "escritura",
    )
    private val catalogo = CatalogoSkills(1, "2026-11-29", listOf(
        CategoriaSkill("diseno", "Diseño", "programacion"),
        CategoriaSkill("documentos", "Documentos", "documentos"),
    ), listOf(skill, escritura))

    @Test
    fun buscaEnLosCuatroCamposSinTildesNiMayusculasYAplicaLaCategoria() {
        assertEquals(listOf(skill), catalogo.buscarSkills(" INTERFAZ ", null))
        assertEquals(listOf(skill), catalogo.buscarSkills("equipo/galeria", null))
        assertEquals(listOf(skill), catalogo.buscarSkills("COMPOSICION", null))
        assertEquals(listOf(skill), catalogo.buscarSkills("DISENO", null))
        assertEquals(listOf(escritura), catalogo.buscarSkills("", "documentos"))
        assertTrue(catalogo.buscarSkills("diseño", "documentos").isEmpty())
        assertEquals(catalogo.skills, catalogo.buscarSkills("  ", null))
        // Favoritos: sólo las marcadas, combinable con la búsqueda.
        assertEquals(listOf(escritura), catalogo.buscarSkills("", null, setOf(escritura.id)))
        assertTrue(catalogo.buscarSkills("INTERFAZ", null, setOf(escritura.id)).isEmpty())
        assertTrue(catalogo.buscarSkills("", null, emptySet()).isEmpty())
    }

    @Test
    fun descargaVerificaYArmaUnZipConElOrigen() = runTest {
        val red = RedSkillsFalsa(mapOf(url to contenido))
        val avances = mutableListOf<Pair<Int, Int>>()
        val leida = descargarSkill(red, skill) { hechos, total -> avances.add(hechos to total) }.skills.single()
        assertEquals(listOf(url), red.peticiones)
        assertEquals(listOf(0 to 1, 1 to 1), avances)
        val zip = zipSkill(skill, leida)
        assertEquals("${skill.id}.zip", zip.nombre)
        assertArrayEquals(contenido, zip.archivos.single { it.ruta == "${skill.id}/SKILL.md" }.bytes)
        assertEquals(
            "Repositorio: ${skill.repositorio}\nCommit: ${skill.commit}\nLicencia: ${skill.licencia}\nEnlace: ${skill.enlace}\n",
            zip.archivos.single { it.ruta == "ORIGEN.txt" }.contenido,
        )
        val marcada = zipSkill(skill.copy(evadeDeteccion = true), leida).archivos.single { it.ruta == "ORIGEN.txt" }.contenido
        assertTrue(marcada.endsWith("\n$AVISO_DETECCION\n"))
    }

    @Test
    fun erroresDeDescargaConRedFalsa() = runTest {
        val casos = listOf(
            RedSkillsFalsa(mapOf(url to contenido.map { (it.toInt() xor 1).toByte() }.toByteArray())) to SKILL_CAMBIADA,
            RedSkillsFalsa(mapOf(url to byteArrayOf())) to SKILL_CAMBIADA,
            RedSkillsFalsa(fallo = UnknownHostException()) to SKILL_SIN_CONEXION,
            RedSkillsFalsa(fallo = ConnectException()) to SKILL_SIN_CONEXION,
            RedSkillsFalsa(fallo = SocketTimeoutException()) to SKILL_SERVIDOR,
            RedSkillsFalsa(fallo = FalloDescargaSkill(SKILL_ARCHIVO_GRANDE)) to SKILL_ARCHIVO_GRANDE,
            RedSkillsFalsa(fallo = FuenteRedirigida()) to "La fuente redirigió el archivo: no se instala",
        )
        for ((red, esperado) in casos) {
            val error = runCatching { descargarSkill(red, skill) }.exceptionOrNull()
            assertTrue(error is FalloDescargaSkill)
            assertTrue(error?.message.orEmpty().startsWith(esperado))
            // Sin conexión, la pantalla muestra su propio diálogo con «Reintentar».
            assertEquals(esperado == SKILL_SIN_CONEXION, error is SinConexionSkill)
        }
    }

    @Test
    fun tamanoLegibleDelAviso() {
        assertEquals("512 bytes", tamanoLegible(512))
        assertEquals("2 KB", tamanoLegible(1025))
        assertEquals("1,5 MB", tamanoLegible(1024L * 1024 * 3 / 2))
    }

    @Test
    fun laRedRealRechazaUrlsFueraDelHostAntesDeConectarse() {
        for (url in listOf("http://raw.githubusercontent.com/test", "https://github.com/test",
            "https://raw.githubusercontent.com@github.com/test", "https://raw.githubusercontent.com:443/test",
            "https://gitlab.com.example/test", "http://codeberg.org/test", "https://huggingface.co/test?otro=1")) {
            assertThrows(IllegalArgumentException::class.java) {
                kotlinx.coroutines.runBlocking { RedSkillsGitHub.bajar(url, 1) }
            }
        }
    }

    @Test
    fun agregaALaConfiguracionElegidaConservandoLasCargasYEvitaDuplicados() = runTest {
        val repositorio = RepositorioPerfiles(temporal.root)
        val base = Motor.nuevoPerfil(Motor.catalogoIncluido(), "equipo", "Equipo", "codex", "2026-11-29")
        val subida = SkillTercero(skill.id, origen = "subida.md", archivos = listOf("SKILL.md"))
        val bytesSubidos = "Skill local".encodeToByteArray()
        repositorio.guardar(base.copy(skillsTerceros = listOf(subida)), mapOf(subida.nombre to mapOf("SKILL.md" to bytesSubidos)))
        val leida = descargarSkill(RedSkillsFalsa(mapOf(url to contenido)), skill).skills.single()

        val mensajes = List(2) { async { repositorio.agregarSkillCatalogo(base.id, skill, leida) } }.awaitAll()
        assertEquals(1, mensajes.count { it.startsWith("Se agregó") })
        val guardada = checkNotNull(repositorio.obtener(base.id))
        val agregada = guardada.skillsTerceros.single { it.origen == leida.skill.origen }
        assertEquals(listOf(subida, leida.skill.copy(nombre = "${skill.id}__2")), guardada.skillsTerceros)
        assertTrue(skill.estaAgregada(guardada))
        assertTrue(!skill.copy(fuente = "codeberg").estaAgregada(guardada))
        assertTrue(!skill.copy(id = "${skill.id}_2").estaAgregada(guardada))
        val archivos = repositorio.leerTerceros(guardada)
        assertArrayEquals(bytesSubidos, archivos.getValue(subida.nombre).getValue("SKILL.md"))
        assertArrayEquals(contenido, archivos.getValue(agregada.nombre).getValue("SKILL.md"))
    }
}

internal fun skillDePrueba(contenido: ByteArray): SkillCatalogada {
    val commit = "a".repeat(40)
    return SkillCatalogada(
        id = "interfaz", titulo = "Revisión de interfaz", repositorio = "equipo/galeria", nombreRepositorio = "galeria",
        ruta = "skills/interfaz", commit = commit, descripcion = "Cuida la composición.", categoria = "diseno",
        licencia = "MIT", enlace = "https://github.com/equipo/galeria/tree/$commit/skills/interfaz",
        archivos = listOf(ArchivoCatalogado("SKILL.md", contenido.size.toLong(),
            MessageDigest.getInstance("SHA-256").digest(contenido).toHexString())),
        revisadoEl = "2026-11-29",
    )
}

internal class RedSkillsFalsa(
    private val archivos: Map<String, ByteArray> = emptyMap(),
    private val fallo: Exception? = null,
) : RedSkills {
    val peticiones = mutableListOf<String>()

    override suspend fun bajar(url: String, limiteBytes: Int): ByteArray {
        peticiones.add(url)
        fallo?.let { throw it }
        val bytes = archivos.getValue(url)
        if (bytes.size > limiteBytes) throw DescargaDemasiadoGrande()
        return bytes
    }
}
