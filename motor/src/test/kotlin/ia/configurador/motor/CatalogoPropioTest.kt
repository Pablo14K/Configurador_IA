package ia.configurador.motor

import ia.configurador.motor.catalogo.ModelosPropios
import ia.configurador.motor.catalogo.combinar
import ia.configurador.motor.catalogo.validar
import ia.configurador.motor.modelo.Modelo
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CatalogoPropioTest {
    @Test
    fun reemplazaYAgregaModelosSoloEnLosGruposConocidos() {
        val incluido = Motor.catalogoIncluido()
        val codex = incluido.herramientas.first { it.id == "codex" }
        val claude = incluido.ias.first { it.id == "claude-code" }
        val reemplazo = codex.modelos.first().copy(nombre = "Modelo actualizado")
        val nuevo = Modelo("modelo-propio", "Modelo propio", listOf("alto"))
        val propios = ModelosPropios(
            herramientas = mapOf(codex.id to listOf(reemplazo, nuevo), "exterior" to listOf(nuevo)),
            ias = mapOf(claude.id to listOf(nuevo), "desconocida" to listOf(nuevo)),
        )

        val combinado = combinar(incluido, propios)

        assertEquals(incluido.herramientas.map { it.id }, combinado.herramientas.map { it.id })
        assertEquals(incluido.ias.map { it.id }, combinado.ias.map { it.id })
        assertEquals(listOf(reemplazo) + codex.modelos.drop(1) + nuevo, combinado.herramientas.first { it.id == codex.id }.modelos)
        assertEquals(claude.modelos + nuevo, combinado.ias.first { it.id == claude.id }.modelos)
        assertTrue(validar(propios).isEmpty())
    }

    @Test
    fun revisaIdsYNivelesPorGrupo() {
        val repetido = Modelo("modelo", "Modelo", listOf("alto", "alto"))
        val propios = ModelosPropios(
            herramientas = mapOf("codex" to listOf(repetido, repetido.copy(razonamientos = emptyList()))),
            ias = mapOf("codex" to listOf(Modelo(" ", "Sin ID", listOf("alto")))),
        )

        val errores = validar(propios)
        assertEquals(4, errores.size)
        assertTrue(errores.any { it.contains("identificador", ignoreCase = true) && it.contains("repetido") })
        assertTrue(errores.any { it.contains("niveles de razonamiento repetidos") })
        assertTrue(errores.any { it.contains("al menos un nivel") })
        assertTrue(errores.any { it.contains("Escribe un identificador") })
    }
}
