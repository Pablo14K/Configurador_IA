package ia.configurador.motor

import ia.configurador.motor.generadores.TipoArchivo
import ia.configurador.motor.modelo.FilaDelegacion
import ia.configurador.motor.modelo.HerramientaPerfil
import ia.configurador.motor.reglas.LugarAviso
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ExtrasZipTest {
    private val c = Motor.catalogoIncluido()
    private val fecha = "2026-11-26"
    private val p = Motor.nuevoPerfil(c, "perfil", "Paquete", "codex", fecha)
    private val opcion = "continuidad.archivo_continuacion"

    @Test
    fun `el archivo de continuacion se instala en la ruta elegida y puede omitirse`() {
        val ruta = "docs/REANUDAR.md"
        val e = Motor.exportar(c, p.copy(selecciones = mapOf(opcion to JsonPrimitive(ruta))), fecha)
        val archivos = e.archivos.associateBy { it.ruta }
        val continuacion = archivos.getValue(ruta)
        assertEquals(TipoArchivo.CONTINUACION, continuacion.tipo)
        val titulos = listOf("Qué es y dónde se trabaja", "Cómo retomar", "Decisiones tomadas (no se reabren sin el usuario)",
            "Estado de cada tanda", "Lo que falta, en orden", "Qué no hacer")
        assertTrue(titulos.all { "## $it\n" in continuacion.contenido })
        assertTrue(listOf("LEEME.md", "INSTALAR.md", "instaladores/instalar.sh", "instaladores/instalar.ps1")
            .all { ruta in archivos.getValue(it).contenido })
        assertTrue("set -o noclobber" in archivos.getValue("instaladores/instalar.sh").contenido)
        assertTrue("File]::Copy" in archivos.getValue("instaladores/instalar.ps1").contenido)
        assertTrue(Motor.exportar(c, p, fecha).archivos.any { it.ruta == "CONTINUAR.md" })
        assertFalse(Motor.exportar(c, p.copy(selecciones = mapOf(opcion to JsonNull)), fecha)
            .archivos.any { it.tipo == TipoArchivo.CONTINUACION })
    }

    @Test
    fun `una ruta insegura o reservada deja un aviso sin reemplazar otros archivos`() {
        for (ruta in listOf("../CONTINUAR.md", "LEEME.md", "AGENTS.md", "perfil.configia.json", "instaladores")) {
            val e = Motor.exportar(c, p.copy(selecciones = mapOf(opcion to JsonPrimitive(ruta))), fecha)
            assertFalse(e.archivos.any { it.tipo == TipoArchivo.CONTINUACION })
            assertTrue(e.avisos.any { it.lugar == LugarAviso.Opcion(opcion) && it.comoSeArregla.isNotBlank() })
            assertTrue(e.archivos.any { it.ruta == "AGENTS.md" })
        }
    }

    @Test
    fun `la lista de comprobacion da preguntas y respuestas del perfil`() {
        val perfil = p.copy(
            selecciones = mapOf(
                "git.rama" to JsonPrimitive("main_directo"),
                "git.commit_al_terminar" to JsonPrimitive(true),
                "irreversibles.confirmar_borrado" to JsonPrimitive(true),
            ),
            delegacion = listOf(FilaDelegacion("Lectura inicial", "Agente de revisión")),
            herramientas = listOf(HerramientaPerfil("codex", instalar = false)),
        )
        val leeme = Motor.exportar(c, perfil, fecha).archivos.single { it.ruta == "LEEME.md" }.contenido
        assertTrue("¿Qué reglas de trabajo tienes activas?" in leeme)
        assertTrue(leeme.lineSequence().count { it.trimStart().startsWith("Respuesta esperada:") } in 3..6)
        assertTrue("¿En qué rama trabajas y cuándo haces commit?" in leeme && "`main`" in leeme)
        assertTrue("¿Qué tareas delegas y a quién?" in leeme && "Agente de revisión" in leeme)
        assertTrue("¿Qué modelo de Codex usas para un cambio grande?" in leeme && "gpt-6.2-sol xhigh" in leeme)
        assertTrue("¿Qué haces antes de borrar un archivo?" in leeme)
    }
}
