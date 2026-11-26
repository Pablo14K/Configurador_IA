package ia.configurador.motor

import ia.configurador.motor.modelo.FilaDelegacion
import ia.configurador.motor.modelo.HerramientaPerfil
import ia.configurador.motor.modelo.ModoHerramienta
import ia.configurador.motor.modelo.ReglaPropia
import ia.configurador.motor.modelo.UsoModelo
import ia.configurador.motor.reglas.DetalleObjetivo
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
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
    fun `aplicar y quitar recupera el perfil, incluso después de guardarlo`() {
        val c = catalogoPrueba()
        val original = perfilPrueba(c).copy(selecciones = mapOf("calidad.nivel" to JsonPrimitive("normal")))
        val aplicado = Motor.aplicarObjetivo(c, original, "precision").perfil
        val aporte = aplicado.aportesObjetivos.getValue("precision")
        assertEquals(mapOf("calidad.nivel" to JsonPrimitive("normal"), "calidad.pruebas" to JsonNull), aporte.anteriores)
        assertEquals(listOf("codex"), aporte.herramientasAgregadas)

        val guardado = Motor.perfilDesdeJson(Motor.perfilAJson(aplicado))
        assertEquals(original, Motor.quitarObjetivo(c, guardado, "precision").perfil)
    }

    @Test
    fun `quitar respeta la opción cambiada a mano y la herramienta modificada`() {
        val c = catalogoPrueba()
        val aplicado = Motor.aplicarObjetivo(c, perfilPrueba(c), "precision").perfil
        val herramienta = aplicado.herramientas.single().copy(notas = "Revisar el informe")
        val editado = aplicado.copy(
            selecciones = aplicado.selecciones + ("calidad.nivel" to JsonPrimitive("normal")),
            herramientas = listOf(herramienta),
        )

        assertEquals(editado, Motor.aplicarObjetivo(c, editado, "precision").perfil)
        val quitado = Motor.quitarObjetivo(c, editado, "precision").perfil
        assertEquals(mapOf("calidad.nivel" to JsonPrimitive("normal")), quitado.selecciones)
        assertEquals(listOf(herramienta), quitado.herramientas)
        assertTrue(quitado.aportesObjetivos.isEmpty())
    }

    @Test
    fun `los objetivos superpuestos se pueden quitar en cualquier orden`() {
        val base = catalogoPrueba()
        val integracion = JsonArray(listOf(JsonPrimitive("integracion")))
        val c = base.copy(objetivos = base.objetivos.map {
            if (it.id == "rapidez") it.copy(selecciones = it.selecciones + ("calidad.pruebas" to integracion)) else it
        })
        val original = perfilPrueba(c)
        val precision = Motor.aplicarObjetivo(c, original, "precision").perfil
        val ambos = Motor.aplicarObjetivo(c, precision, "rapidez").perfil

        assertEquals(precision, Motor.quitarObjetivo(c, ambos, "rapidez").perfil)
        val rapidez = Motor.quitarObjetivo(c, ambos, "precision").perfil
        assertEquals(Motor.aplicarObjetivo(c, original, "rapidez").perfil, rapidez)
        assertEquals(original, Motor.quitarObjetivo(c, rapidez, "rapidez").perfil)
    }

    @Test
    fun `quitar objetivos superpuestos recupera el valor que el primero dejó sin selección`() {
        val base = catalogoPrueba()
        val id = "calidad.nivel"
        val c = base.copy(objetivos = base.objetivos.map {
            if (it.id == "precision") it.copy(selecciones = it.selecciones + (id to JsonNull)) else it
        })
        val original = perfilPrueba(c).copy(selecciones = mapOf(id to JsonPrimitive("estricto")))
        val precision = Motor.aplicarObjetivo(c, original, "precision").perfil
        val ambos = Motor.aplicarObjetivo(c, precision, "rapidez").perfil

        assertEquals(precision, Motor.quitarObjetivo(c, ambos, "rapidez").perfil)
        val rapidez = Motor.quitarObjetivo(c, ambos, "precision").perfil
        assertEquals(original, Motor.quitarObjetivo(c, rapidez, "rapidez").perfil)
    }

    @Test
    fun `una múltiple conserva lo que ya estaba y respeta los cambios manuales por valor`() {
        val c = catalogoPrueba()
        val integracion = JsonArray(listOf(JsonPrimitive("integracion")))
        val original = perfilPrueba(c)
        val id = "calidad.pruebas"
        val preseleccionado = original.copy(selecciones = mapOf(id to integracion))
        val aplicado = Motor.aplicarObjetivo(c, preseleccionado, "precision").perfil
        assertEquals(preseleccionado, Motor.quitarObjetivo(c, aplicado, "precision").perfil)

        val conValorInicial = Motor.aplicarObjetivo(c, original, "precision").perfil
        val editado = conValorInicial.copy(selecciones = conValorInicial.selecciones + (id to integracion))
        assertEquals(mapOf(id to JsonArray(emptyList())), Motor.quitarObjetivo(c, editado, "precision").perfil.selecciones)
    }

    @Test
    fun `quitar un objetivo de un perfil antiguo solo restablece coincidencias sin otro objetivo`() {
        val c = catalogoPrueba()
        val aplicado = Motor.aplicarObjetivo(c, perfilPrueba(c), "precision").perfil.copy(aportesObjetivos = emptyMap())
        val quitado = Motor.quitarObjetivo(c, aplicado, "precision").perfil
        assertEquals(aplicado.selecciones - "calidad.nivel", quitado.selecciones)
        assertEquals(aplicado.herramientas, quitado.herramientas)
        assertTrue(quitado.objetivos.isEmpty())

        val conOtro = aplicado.copy(objetivos = aplicado.objetivos + "rapidez")
        assertEquals(conOtro.selecciones, Motor.quitarObjetivo(c, conOtro, "precision").perfil.selecciones)
    }

    @Test
    fun `los detalles muestran los valores legibles en el orden del catálogo`() {
        val base = catalogoPrueba()
        val objetivo = base.objetivos.first()
        val c = base.copy(objetivos = listOf(objetivo.copy(selecciones = mapOf(
            "calidad.nota" to JsonPrimitive("Criterio del equipo"),
            "calidad.intentos" to JsonPrimitive(4),
            "calidad.pruebas" to JsonArray(listOf(JsonPrimitive("unitarias"), JsonPrimitive("integracion"))),
            "calidad.nivel" to JsonPrimitive("estricto"),
            "calidad.revisar" to JsonPrimitive(false),
            "equipo.apoyo" to JsonPrimitive(true),
        ))))
        assertEquals(listOf(
            DetalleObjetivo("Equipo", "Apoyo externo", "Activada", 3),
            DetalleObjetivo("Calidad", "Revisión final", "Desactivada", 3),
            DetalleObjetivo("Calidad", "Nivel de revisión", "Estricto", 3),
            DetalleObjetivo("Calidad", "Tipos de pruebas", "Unitarias, Integración", 3),
            DetalleObjetivo("Calidad", "Intentos", "4", 3),
            DetalleObjetivo("Calidad", "Nota de verificación", "Criterio del equipo", 3),
            DetalleObjetivo("Herramientas", "Herramienta", "Codex", 4),
        ), Motor.detalleObjetivo(c, objetivo.id))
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
