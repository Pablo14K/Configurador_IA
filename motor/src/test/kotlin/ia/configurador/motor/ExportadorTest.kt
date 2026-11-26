package ia.configurador.motor

import ia.configurador.motor.generadores.EstimadorTokens
import ia.configurador.motor.generadores.TipoArchivo
import ia.configurador.motor.modelo.Destino
import ia.configurador.motor.modelo.FilaDelegacion
import ia.configurador.motor.modelo.FormatoInstalador
import ia.configurador.motor.modelo.HerramientaPerfil
import ia.configurador.motor.modelo.ModoHerramienta
import ia.configurador.motor.modelo.Paso
import ia.configurador.motor.modelo.UsoModelo
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ExportadorTest {
    @Test
    fun `Claude Code genera la skill de referencia, sus herramientas y el fragmento`() {
        val c = catalogoPrueba()
        val p = perfilPrueba(c).copy(
            descripcion = "Guía del equipo.",
            selecciones = mapOf(
                "equipo.apoyo" to JsonPrimitive(true),
                "calidad.pruebas" to JsonArray(listOf(JsonPrimitive("integracion"), JsonPrimitive("unitarias"))),
            ),
            herramientas = listOf(HerramientaPerfil("codex")),
            delegacion = listOf(FilaDelegacion("Revisión", "codex", "profundo", "alto", "Cambios amplios")),
        )
        val e = Motor.exportar(c, p, "2026-12-01")
        val archivos = e.archivos.associateBy { it.ruta }
        val skill = archivos.getValue(".claude/skills/revision_guiada/SKILL.md")
        assertTrue(skill.contenido.startsWith("---\nname: revision_guiada\ndescription: Guía del equipo.\n---\n\n"))
        assertEquals(recurso("/esperado/SKILL.md"), skill.contenido)
        val fragmento = archivos.getValue("CLAUDE.md.fragmento")
        assertEquals(TipoArchivo.FRAGMENTO, fragmento.tipo)
        assertEquals("Antes de cada tarea, seguir la skill `revision_guiada` (`.claude/skills/revision_guiada/SKILL.md`).\n",
            fragmento.contenido)
        val herramienta = archivos.getValue(".claude/skills/revision_guiada/herramientas/codex.md")
        assertEquals(TipoArchivo.HERRAMIENTA, herramienta.tipo)
        assertTrue("| Revisar | profundo | alto | Cambios amplios |" in herramienta.contenido)
        assertTrue("Cómo se le escribe el encargo" in herramienta.contenido)
        assertTrue(c.herramientas.single().cuenta in herramienta.contenido)
        assertEquals(EstimadorTokens.estimar(skill.contenido), e.tokensPorArchivo[skill.ruta])
    }

    @Test
    fun `se exportan todos los destinos y un destino nuevo con las reglas genéricas`() {
        val base = catalogoPrueba()
        val c = base.copy(destinos = base.destinos + Destino("personal", "Personal", "Destino propio", "propio/{{nombre}}.md"))
        val p = perfilPrueba(c).copy(
            descripcion = "Reglas compartidas.",
            destinosExtra = c.destinos.map { it.id } + listOf("cursor", "codex"),
            selecciones = mapOf("calidad.nota" to JsonPrimitive("la fecha")),
            herramientas = listOf(HerramientaPerfil("codex", instalar = false, modo = ModoHerramienta.SOLO_LECTURA,
                modeloFijo = "profundo", razonamientoFijo = "alto",
                usos = listOf(UsoModelo("Leer", "breve", "medio")))),
        )
        val e = Motor.exportar(c, p, "2026-12-01")
        val archivos = e.archivos.associateBy { it.ruta }
        assertEquals(e.archivos.size, archivos.size)
        assertEquals(c.destinos.map { it.id }, e.resueltas.keys.toList())
        for (ruta in listOf("AGENTS.md", "GEMINI.md", ".github/copilot-instructions.md",
            "prompt_de_sistema.md", "propio/revision_guiada.md")) {
            val contenido = archivos.getValue(ruta).contenido
            assertTrue(contenido.startsWith("# Revisión guiada\n"), ruta)
            assertTrue("2026-12-01" in contenido, ruta)
            assertTrue("Uso de Codex" in contenido && "| Leer | breve | medio |  |" in contenido, ruta)
            assertTrue("Modo: Sólo lectura" in contenido && "Modelo fijo: `profundo`" in contenido, ruta)
            assertFalse("Se verifica que la skill esté activa." in contenido, ruta)
        }
        assertTrue(archivos.getValue(".cursor/rules/revision_guiada.mdc").contenido
            .startsWith("---\ndescription: Reglas compartidas.\nglobs:\nalwaysApply: true\n---\n\n"))
        assertTrue(archivos.getValue(".windsurf/rules/revision_guiada.md").contenido
            .startsWith("---\ntrigger: always_on\n---\n\n"))
        assertFalse("instaladores/codex.md" in archivos)
    }

    @Test
    fun `el chat omite reglas completas por obligación y respeta el límite`() {
        val c = catalogoPrueba().cambiarOpcion("calidad.revisar") { opcion ->
            opcion.copy(reglas = opcion.reglas.map { it.copy(texto = "Se revisa el **cambio final**.") })
        }
        val p = perfilPrueba(c, "chat-web").copy(selecciones = mapOf(
            "calidad.pruebas" to JsonArray(listOf(JsonPrimitive("unitarias"), JsonPrimitive("integracion"))),
            "equipo.silencio" to JsonPrimitive(true),
            "equipo.narracion" to JsonPrimitive(true),
        ))
        val e = Motor.exportar(c, p, "2026-12-01")
        val texto = e.archivos.single { it.tipo == TipoArchivo.REGLAS }.contenido
        val limite = c.destinos.single { it.id == "chat-web" }.limiteCaracteres!!
        assertTrue(texto.length <= limite)
        assertTrue("CALIDAD" in texto && "PRIORIDADES" in texto)
        assertTrue("- Se revisa el cambio final." in texto && "- Se ejecutan las pruebas unitarias." in texto)
        assertTrue("Se ejecutan las pruebas de integración." !in texto && "Se informa al cerrar cada etapa." !in texto)
        assertFalse("**" in texto || "Por qué" in texto)
        assertTrue(e.avisos.any { "reglas" in it.mensaje && "límite" in it.mensaje })
    }

    @Test
    fun `PowerShell avisa cuando un paso requiere su propia variante`() {
        val base = catalogoPrueba()
        val c = base.copy(herramientas = base.herramientas.map {
            it.copy(comprobacion = it.comprobacion + Paso("Comprobar entrada", listOf("echo prueba < /dev/null")))
        })
        val p = perfilPrueba(c).copy(herramientas = listOf(HerramientaPerfil("codex")))
        val e = Motor.exportar(c, p, "2026-12-01")
        val archivos = e.archivos.associateBy { it.ruta }
        assertTrue("echo prueba < /dev/null" in archivos.getValue("instaladores/instalar.sh").contenido)
        assertFalse("echo prueba < /dev/null" in archivos.getValue("instaladores/instalar.ps1").contenido)
        assertTrue(e.avisos.any { "Comprobar entrada" in it.mensaje && "PowerShell" in it.mensaje })
    }

    @Test
    fun `las ediciones se escriben literalmente y se avisa cuando sobran tokens`() {
        val c = catalogoPrueba()
        val edicion = "  Texto con {{fecha}}.\n" + "x".repeat(24_100)
        val p = perfilPrueba(c, "codex").copy(ediciones = mapOf("calidad" to edicion))
        val e = Motor.exportar(c, p, "2026-12-01")
        val archivo = e.archivos.single { it.tipo == TipoArchivo.REGLAS }
        assertTrue("## 2. Calidad\n\n$edicion" in archivo.contenido)
        assertFalse("Se revisa el cambio final." in archivo.contenido)
        assertTrue(e.avisos.any { "El archivo de reglas es largo" in it.mensaje })
        assertEquals(0, EstimadorTokens.estimar(""))
        assertEquals(2, EstimadorTokens.estimar("12345"))
    }

    @Test
    fun `las guías y ambos scripts incluyen rutas concretas y protegen archivos existentes`() {
        val c = catalogoPrueba()
        val p = perfilPrueba(c).copy(destinosExtra = listOf("codex"), herramientas = listOf(HerramientaPerfil("codex")))
        val archivos = Motor.exportar(c, p, "2026-12-01").archivos.associateBy { it.ruta }
        val instalador = archivos.getValue("instaladores/codex.md")
        assertEquals(TipoArchivo.INSTALADOR, instalador.tipo)
        assertTrue("```bash\necho Entorno\n```" in instalador.contenido)
        assertFalse("```powershell\necho Entorno" in instalador.contenido)
        assertTrue("```powershell\necho Version\n```" in instalador.contenido)
        assertTrue("Lo hace la persona: Completar el inicio de sesión." in instalador.contenido)
        assertTrue("Si no está disponible" in instalador.contenido)
        val sh = archivos.getValue("instaladores/instalar.sh")
        val ps1 = archivos.getValue("instaladores/instalar.ps1")
        assertTrue(sh.ejecutable && ps1.ejecutable)
        assertTrue("set -euo pipefail" in sh.contenido && "set -o noclobber" in sh.contenido)
        assertTrue("[IO.File]::Copy(" in ps1.contenido && "\$false" in ps1.contenido)
        for (script in listOf(sh, ps1)) {
            for (ruta in listOf("AGENTS.md", "CLAUDE.md.fragmento", ".claude/skills/revision_guiada/SKILL.md",
                ".claude/skills/revision_guiada/herramientas/codex.md")) {
                assertTrue(ruta in script.contenido, ruta)
            }
            assertTrue(".nuevo" in script.contenido && "¿Instalar Codex ahora? [s/N]" in script.contenido)
            assertTrue("echo Inicio" in script.contenido && "echo Version" in script.contenido)
        }
        assertTrue("echo Linux" in sh.contenido && "echo macOS" in sh.contenido && "Write-Output Windows" !in sh.contenido)
        assertTrue("Write-Output Windows" in ps1.contenido && "echo Linux" !in ps1.contenido)
        val instalar = archivos.getValue("INSTALAR.md").contenido
        assertTrue("instaladores/codex.md" in instalar && "<archivo>.nuevo" in instalar && "enlace y el código" in instalar)
        assertTrue("¿Qué reglas de trabajo tienes activas? Resúmelas en cinco puntos." in archivos.getValue("LEEME.md").contenido)
    }

    @Test
    fun `se respetan las exclusiones, el formato y la ida y vuelta del perfil`() {
        val c = catalogoPrueba()
        val p = perfilPrueba(c).copy(
            destinosExtra = listOf("codex"),
            herramientas = listOf(HerramientaPerfil("codex")),
            selecciones = mapOf("calidad.nota" to JsonNull),
        )
        val pScripts = p.copy(exportacion = p.exportacion.copy(
            instalador = FormatoInstalador.SCRIPTS,
            excluidos = listOf("AGENTS.md", "CLAUDE.md.fragmento"),
        ))
        val archivos = Motor.exportar(c, pScripts, "2026-12-01").archivos.associateBy { it.ruta }
        assertTrue(pScripts.exportacion.excluidos.none { it in archivos })
        assertTrue(archivos.values.none { it.tipo == TipoArchivo.INSTALADOR })
        for (ruta in listOf("LEEME.md", "INSTALAR.md", "instaladores/instalar.sh", "instaladores/instalar.ps1")) {
            assertTrue(pScripts.exportacion.excluidos.none { it in archivos.getValue(ruta).contenido }, ruta)
        }
        val json = archivos.getValue("perfil.configia.json").contenido
        assertTrue("\n" in json && "\"incluirPorques\": true" in json)
        assertEquals(pScripts, Motor.perfilDesdeJson(json))
        assertEquals(json, Motor.perfilAJson(pScripts))
        val pGuia = p.copy(exportacion = p.exportacion.copy(instalador = FormatoInstalador.GUIA, incluirPerfil = false))
        val guia = Motor.exportar(c, pGuia, "2026-12-01").archivos
        assertTrue(guia.any { it.tipo == TipoArchivo.INSTALADOR })
        assertTrue(guia.none { it.tipo == TipoArchivo.SCRIPT || it.tipo == TipoArchivo.PERFIL })
    }
}
