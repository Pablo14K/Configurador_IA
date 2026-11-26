package ia.configurador.motor

import ia.configurador.motor.modelo.Categoria
import ia.configurador.motor.modelo.Fragmento
import kotlinx.serialization.json.JsonPrimitive
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CatalogoTest {
    @Test
    fun `el catálogo de prueba es válido y tolera campos nuevos`() {
        val original = recurso("/catalogo_prueba.json")
        assertEquals(catalogoPrueba(), Motor.cargarCatalogo(original.replaceFirst("{", "{\"futuro\":true,")))
        assertEquals(emptyList(), Motor.validarCatalogo(catalogoPrueba()))
    }

    @Test
    fun `se informa cada incumplimiento por separado`() {
        val c = catalogoPrueba()
        val conDuplicado = c.copy(modulos = c.modulos + c.modulos.last())
        assertTrue(Motor.validarCatalogo(conDuplicado).any { it.ruta == "modulos[3].id" && "repetido" in it.mensaje })

        val casos = listOf(
            c.cambiarOpcion("equipo.apoyo") { it.copy(requiere = listOf("calidad.pruebas=inexistente")) } to ".requiere[0]",
            c.cambiarOpcion("calidad.revisar") { it.copy(porDefecto = JsonPrimitive("true")) } to ".porDefecto",
            c.cambiarOpcion("calidad.intentos") { it.copy(porDefecto = JsonPrimitive(9)) } to ".porDefecto",
            c.cambiarOpcion("calidad.intentos") { it.copy(reglas = listOf(Fragmento("Se reintenta."))) } to ".reglas[0].texto",
            c.copy(herramientas = c.herramientas.map { it.copy(modeloFijo = "inexistente") }) to ".modeloFijo",
        )

        for ((catalogo, campo) in casos) {
            val problema = Motor.validarCatalogo(catalogo).single()
            assertTrue(problema.ruta.endsWith(campo), problema.toString())
        }
    }

    @Test
    fun `se validan también secciones ayudas presets y razonamientos`() {
        val c = catalogoPrueba()
        val alterado = c.cambiarOpcion("calidad.nivel") { opcion ->
            opcion.copy(seccion = "inexistente", valores = opcion.valores.map { it.copy(ayuda = "") })
        }.copy(
            objetivos = c.objetivos.map { it.copy(selecciones = mapOf("calidad.intentos" to JsonPrimitive("3"))) },
            plantillas = c.plantillas.map { it.copy(destinoPrincipal = "inexistente") },
            herramientas = c.herramientas.map { it.copy(razonamientoFijo = "alto") },
        )
        val rutas = Motor.validarCatalogo(alterado).map { it.ruta }
        assertTrue(rutas.any { it.endsWith(".seccion") })
        assertEquals(2, rutas.count { it.endsWith(".ayuda") })
        assertTrue(rutas.any { it.startsWith("objetivos") && ".selecciones." in it })
        assertTrue(rutas.any { it.endsWith(".destinoPrincipal") })
        assertTrue(rutas.any { it.endsWith(".razonamientoFijo") })
    }

    @Test
    fun `las categorías requieren identificadores únicos títulos y referencias válidas`() {
        val c = catalogoPrueba()
        val general = Categoria("general", "General", icono = "widgets", orden = 10)
        val conReferencias = c.copy(
            modulos = c.modulos.mapIndexed { i, modulo ->
                if (i == 0) modulo.copy(categoria = general.id) else modulo
            },
            objetivos = c.objetivos.map { it.copy(categoria = general.id) },
        )
        assertEquals(emptyList(), Motor.validarCatalogo(conReferencias))
        assertEquals(emptyList(), Motor.validarCatalogo(conReferencias.copy(categorias = listOf(general))))

        val invalido = conReferencias.copy(
            categorias = listOf(general, general.copy(titulo = " ")),
            modulos = c.modulos.map { it.copy(categoria = "inexistente") },
            objetivos = c.objetivos.map { it.copy(categoria = "inexistente") },
        )
        assertEquals(
            listOf("categorias[1].id", "categorias[1].titulo") +
                c.modulos.indices.map { "modulos[$it].categoria" } +
                c.objetivos.indices.map { "objetivos[$it].categoria" },
            Motor.validarCatalogo(invalido).map { it.ruta },
        )
    }
}

class CatalogoIncluidoTest {
    @Test
    fun `el catálogo incluido es válido`() {
        val problemas = Motor.validarCatalogo(Motor.catalogoIncluido())
        assertEquals(emptyList(), problemas, problemas.joinToString("\n"))
    }

    @Test
    fun `las sugerencias son propias de texto y deben ser breves y distintas`() {
        val catalogo = Motor.catalogoIncluido()
            .cambiarOpcion("delicado.areas") { it.copy(sugerencias = listOf(" ", "Base de datos", "Base de datos", "x".repeat(61))) }
            .cambiarOpcion("git.rama") { it.copy(sugerencias = listOf("main")) }
        val problemas = Motor.validarCatalogo(catalogo)
        assertEquals(4, problemas.size)
        assertTrue(problemas.all { ".sugerencias" in it.ruta })
    }
}
