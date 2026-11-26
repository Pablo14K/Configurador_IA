package ia.configurador.motor

import ia.configurador.motor.modelo.FilaDelegacion
import ia.configurador.motor.modelo.HerramientaPerfil
import ia.configurador.motor.modelo.ModoHerramienta
import ia.configurador.motor.modelo.ReglaPropia
import ia.configurador.motor.modelo.UsoModelo
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CombinadorTest {
    @Test
    fun `un objetivo cambia los valores iniciales sin chocar y suma sus herramientas`() {
        val c = catalogoPrueba()
        val p = perfilPrueba(c)
        val resultado = Motor.aplicarObjetivo(c, p, "precision")
        assertTrue(p.selecciones.isEmpty())
        assertTrue(resultado.choques.isEmpty())
        assertEquals(JsonPrimitive("estricto"), resultado.perfil.selecciones["calidad.nivel"])
        assertEquals(listOf(HerramientaPerfil("codex")), resultado.perfil.herramientas)
        assertEquals(listOf("precision"), resultado.perfil.objetivos)
        assertEquals(resultado.perfil, Motor.aplicarObjetivo(c, resultado.perfil, "precision").perfil)
    }

    @Test
    fun `dos objetivos suman elecciones múltiples y el último gana con aviso de choque`() {
        val c = catalogoPrueba()
        val primero = Motor.aplicarObjetivo(c, perfilPrueba(c), "precision")
        val segundo = Motor.aplicarObjetivo(c, primero.perfil, "rapidez")
        assertEquals(listOf("precision", "rapidez"), segundo.perfil.objetivos)
        assertEquals(listOf(HerramientaPerfil("codex")), segundo.perfil.herramientas)
        assertEquals(JsonArray(listOf(JsonPrimitive("unitarias"), JsonPrimitive("integracion"))),
            segundo.perfil.selecciones["calidad.pruebas"])
        assertEquals(JsonPrimitive("normal"), segundo.perfil.selecciones["calidad.nivel"])
        val choque = segundo.choques.single()
        assertEquals("calidad.nivel", choque.opcionId)
        assertEquals(JsonPrimitive("estricto"), choque.anterior)
        assertEquals(JsonPrimitive("normal"), choque.nuevo)
        assertTrue("Nivel de revisión" in choque.mensaje)
        assertTrue("Normal" in choque.porque && "Estricto" in choque.porque)
        assertTrue("Deshacer" in choque.comoSeArregla)
        assertTrue("calidad.nivel" !in choque.porque)
    }

    @Test
    fun `la plantilla fija el destino y la delegación y conserva las reglas propias`() {
        val c = catalogoPrueba()
        val p = perfilPrueba(c).copy(
            delegacion = listOf(FilaDelegacion("Prueba", "director")),
            prioridades = listOf("Se sigue el plan."),
            reglasPropias = listOf(ReglaPropia("local", "Se comprueba el registro.", "calidad")),
        )
        val resultado = Motor.aplicarPlantilla(c, p, "equipo")
        val perfil = resultado.perfil
        assertTrue(resultado.choques.isEmpty())
        assertEquals("codex", perfil.destinoPrincipal)
        assertEquals(listOf("precision"), perfil.objetivos)
        assertEquals(mapOf("equipo.apoyo" to JsonPrimitive(true)), perfil.selecciones)
        assertEquals(ModoHerramienta.SOLO_LECTURA, perfil.herramientas.single().modo)
        assertEquals(c.plantillas.single().delegacion, perfil.delegacion)
        assertEquals(c.plantillas.single().prioridades, perfil.prioridades)
        assertEquals(listOf("local", "informe"), perfil.reglasPropias.map { it.id })
        assertTrue(Motor.validarPerfil(c, perfil).isEmpty())
    }

    @Test
    fun `se detectan las referencias y los tipos inválidos de un perfil importado`() {
        val c = catalogoPrueba()
        val p = perfilPrueba(c).copy(
            destinoPrincipal = "inexistente",
            destinosExtra = listOf("otro"),
            selecciones = mapOf("no.existe" to JsonPrimitive(true), "calidad.intentos" to JsonPrimitive("2")),
            herramientas = listOf(
                HerramientaPerfil("inexistente"),
                HerramientaPerfil("codex", modeloFijo = "inexistente", usos = listOf(
                    UsoModelo("Prueba", "otro", "medio"), UsoModelo("Prueba", "breve", "alto"),
                )),
            ),
        )
        assertEquals(setOf(
            "destinoPrincipal", "destinosExtra[0]", "selecciones.no.existe", "selecciones.calidad.intentos",
            "herramientas[0].id", "herramientas[1].modeloFijo", "herramientas[1].usos[0]", "herramientas[1].usos[1]",
        ), Motor.validarPerfil(c, p).map { it.ruta }.toSet())
        val compatible = Motor.prepararImportacion(c, p)
        assertEquals(Motor.validarPerfil(c, p), compatible.problemas)
        assertTrue(compatible.problemas.all { it.comoSeArregla.isNotBlank() })
        assertTrue(Motor.validarPerfil(c, compatible.perfil).isEmpty())
        assertEquals(listOf(HerramientaPerfil("codex")), compatible.perfil.herramientas)
    }
}
