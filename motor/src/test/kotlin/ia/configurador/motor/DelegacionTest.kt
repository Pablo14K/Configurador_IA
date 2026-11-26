package ia.configurador.motor

import ia.configurador.motor.modelo.FilaDelegacion
import ia.configurador.motor.modelo.HerramientaPerfil
import ia.configurador.motor.modelo.UsoModelo
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DelegacionTest {
    private val catalogo = Motor.catalogoIncluido()
    private val base = Motor.nuevoPerfil(catalogo, "delegacion", "Equipo", "claude-code", "2026-11-26")

    @Test
    fun `combina los usos elegidos de Codex con los sugeridos de Gemini`() {
        val codex = UsoModelo("Pruebas del equipo", "gpt-6.2-sol", "high", "Solo para el backend")
        val gemini = catalogo.herramientas.single { it.id == "gemini" }.usosSugeridos
        val perfil = base.copy(herramientas = listOf(HerramientaPerfil("codex", usos = listOf(codex)), HerramientaPerfil("gemini")))
        val filas = Motor.delegacionSugerida(catalogo, perfil)

        assertEquals(FilaDelegacion(codex.caso, "codex", codex.modelo, codex.razonamiento, codex.nota.orEmpty()),
            filas.single { it.quien == "codex" })
        assertEquals(gemini.map { it.caso }, filas.filter { it.quien == "gemini" }.map { it.situacion })
        assertEquals(FilaDelegacion("Buscar y leer archivos", "Agente de lectura", "claude-haiku-5-5", "low"),
            filas.single { it.quien == "Agente de lectura" })
        assertEquals("Diseño, decisiones, revisión, commit y entrega", filas.last().situacion)
        assertEquals("director", filas.last().quien)
    }

    @Test
    fun `sin herramientas sugiere dirección y lectura si la IA tiene un modelo`() {
        assertEquals(listOf("Agente de lectura", "director"), Motor.delegacionSugerida(catalogo, base).map { it.quien })
        assertEquals(listOf("director"), Motor.delegacionSugerida(catalogo, base.copy(destinoPrincipal = "generico")).map { it.quien })
    }

    @Test
    fun `respeta las filas existentes y omite los usos repetidos`() {
        val uso = UsoModelo("Pruebas del equipo", "gpt-6.2-sol", "high")
        val perfil = base.copy(
            herramientas = listOf(HerramientaPerfil("codex", usos = listOf(uso, uso))),
            delegacion = listOf(FilaDelegacion(" pruebas del equipo ", "codex", "gpt-6-luna", "medium")),
        )
        val nuevas = Motor.delegacionSugerida(catalogo, perfil)
        assertTrue(nuevas.none { it.quien == "codex" })
        assertTrue(Motor.delegacionSugerida(catalogo, perfil.copy(delegacion = perfil.delegacion + nuevas)).isEmpty())
        assertEquals(1, Motor.delegacionSugerida(catalogo, perfil.copy(delegacion = emptyList())).count { it.quien == "codex" })
    }
}
