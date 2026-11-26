package ia.configurador.app

import ia.configurador.app.datos.DatosModelosPropios
import ia.configurador.app.datos.GrupoModelos
import ia.configurador.app.datos.ModeloPropio
import ia.configurador.app.datos.ModeloPropioInvalido
import ia.configurador.app.datos.RepositorioModelosPropios
import ia.configurador.motor.modelo.Modelo
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ModelosPropiosTest {
    @get:Rule
    val temporal = TemporaryFolder()

    private val grupo = GrupoModelos("codex", esHerramienta = true)
    private val propio = ModeloPropio(Modelo("nuevo", "Nuevo", listOf("medio"), 120_000, "Nota propia"), "2026-11-26")

    @Test
    fun guardaYActualizaModelosConSuFechaEnUnSoloJson() = runBlocking {
        val repositorio = RepositorioModelosPropios(temporal.root)
        repositorio.cargar()
        assertEquals(DatosModelosPropios(), repositorio.estado.value?.getOrThrow())
        repositorio.actualizar { it.con(grupo, listOf(propio)) }

        val reabierto = RepositorioModelosPropios(temporal.root)
        reabierto.cargar()
        assertEquals(listOf(propio), reabierto.estado.value?.getOrThrow()?.de(grupo))
        assertEquals(listOf("modelos-propios.json"), temporal.root.list()?.toList())

        val actualizado = propio.copy(verificadoEl = "2026-11-27")
        reabierto.actualizar { it.con(grupo, listOf(actualizado)) }
        repositorio.cargar()
        assertEquals(listOf(actualizado), repositorio.estado.value?.getOrThrow()?.de(grupo))
    }

    @Test
    fun unCambioInvalidoConservaElArchivoAnterior() = runBlocking {
        val repositorio = RepositorioModelosPropios(temporal.root)
        repositorio.actualizar { it.con(grupo, listOf(propio)) }
        try {
            repositorio.actualizar { it.con(grupo, listOf(propio, propio)) }
            fail("Se esperaba un error por el identificador repetido.")
        } catch (error: ModeloPropioInvalido) {
            assertTrue(error.message.orEmpty().contains("repetido"))
        }
        repositorio.cargar()
        assertEquals(listOf(propio), repositorio.estado.value?.getOrThrow()?.de(grupo))
    }
}
