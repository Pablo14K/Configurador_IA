package ia.configurador.app

import ia.configurador.app.datos.FiltroSkills
import ia.configurador.app.datos.OrdenSkills
import ia.configurador.app.datos.cantidadCompleta
import ia.configurador.app.datos.cantidadCorta
import ia.configurador.app.datos.filtrarSkills
import ia.configurador.motor.catalogo.CargadorSkills
import ia.configurador.motor.catalogo.ValidadorSkills
import ia.configurador.motor.modelo.CatalogoSkills
import ia.configurador.motor.modelo.CategoriaSkill
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Filtro y orden del catálogo de skills (pedido del usuario, 01/12/2026). */
class FiltroSkillsTest {
    private val base = skillDePrueba("x".encodeToByteArray())
    private val popular = base.copy(id = "popular", titulo = "Popular", estrellas = 50_000, descargas = 200_000)
    private val muchasEstrellas = base.copy(id = "estrellas", titulo = "Bella", estrellas = 300_000, descargas = 10)
    private val muchasDescargas = base.copy(id = "descargas", titulo = "Cargada", estrellas = 5, descargas = 900_000)
    private val sinDatos = base.copy(id = "sin_datos", titulo = "Árbol", categoria = "documentos", estrellas = null, descargas = null)
    private val catalogo = CatalogoSkills(1, "2026-12-01", listOf(
        CategoriaSkill("diseno", "Diseño", "programacion"),
        CategoriaSkill("documentos", "Documentos", "documentos"),
    ), listOf(sinDatos, muchasDescargas, muchasEstrellas, popular))

    private fun ids(filtro: FiltroSkills, consulta: String = "", favoritas: Set<String> = emptySet()) =
        catalogo.filtrarSkills(consulta, filtro, favoritas).map { it.id }

    @Test
    fun porDefectoPrimeroLaQueSumaEstrellasYDescargas() {
        assertEquals(OrdenSkills.RECOMENDADAS, FiltroSkills().orden)
        assertEquals(listOf("popular", "descargas", "estrellas", "sin_datos"), ids(FiltroSkills()))
    }

    @Test
    fun ordenaPorEstrellasDescargasONombreConLasSinDatosAlFinal() {
        assertEquals(listOf("estrellas", "popular", "descargas", "sin_datos"), ids(FiltroSkills(orden = OrdenSkills.ESTRELLAS)))
        assertEquals(listOf("descargas", "popular", "estrellas", "sin_datos"), ids(FiltroSkills(orden = OrdenSkills.DESCARGAS)))
        // Sin tildes: «Árbol» va primero.
        assertEquals(listOf("sin_datos", "estrellas", "descargas", "popular"), ids(FiltroSkills(orden = OrdenSkills.NOMBRE)))
    }

    @Test
    fun filtraPorCategoriasMinimosYFavoritas() {
        assertEquals(listOf("sin_datos"), ids(FiltroSkills(categorias = setOf("documentos"))))
        assertEquals(4, ids(FiltroSkills(categorias = setOf("documentos", "diseno"))).size)
        // Una categoría que ya no existe no deja la lista vacía.
        assertEquals(4, ids(FiltroSkills(categorias = setOf("borrada"))).size)
        assertEquals(listOf("popular", "estrellas"), ids(FiltroSkills(minEstrellas = 10_000)))
        // Sin el dato no se cumple un mínimo.
        assertEquals(listOf("popular", "descargas"), ids(FiltroSkills(minDescargas = 100_000)))
        assertEquals(listOf("popular"), ids(FiltroSkills(minEstrellas = 10_000, minDescargas = 100_000)))
        assertEquals(listOf("estrellas"), ids(FiltroSkills(soloFavoritas = true), favoritas = setOf("estrellas")))
        assertEquals(listOf("descargas"), ids(FiltroSkills(), consulta = "carga"))
    }

    @Test
    fun cuentaLosAjustesCambiadosYSeGuardaComoTexto() {
        assertEquals(0, FiltroSkills().activos)
        val filtro = FiltroSkills(OrdenSkills.NOMBRE, setOf("diseno"), 100, 1_000, true)
        assertEquals(5, filtro.activos)
        assertTrue(filtro.recortan)
        assertTrue(!FiltroSkills(orden = OrdenSkills.NOMBRE).recortan)
        val json = Json { ignoreUnknownKeys = true }
        assertEquals(filtro, json.decodeFromString<FiltroSkills>(json.encodeToString(filtro)))
        // Un campo desconocido (de una versión futura) no rompe la lectura.
        assertEquals(FiltroSkills(minEstrellas = 10), json.decodeFromString<FiltroSkills>("""{"minEstrellas":10,"otro":1}"""))
    }

    @Test
    fun numerosCortosYCompletosEnEspanol() {
        assertEquals("950", cantidadCorta(950))
        assertEquals("1,2 mil", cantidadCorta(1_234))
        assertEquals("12 mil", cantidadCorta(12_999))
        assertEquals("1,2 M", cantidadCorta(1_191_561))
        assertEquals("25 M", cantidadCorta(25_000_000))
        assertEquals("1.191.561", cantidadCompleta(1_191_561))
    }

    @Test
    fun elCatalogoIncluidoTraeLasMedidas() {
        val incluido = CargadorSkills.incluido()
        assertEquals(emptyList<Any>(), ValidadorSkills.validar(incluido))
        assertEquals("2026-12-01", incluido.metricasAl)
        assertTrue(incluido.skills.count { it.estrellas != null } > incluido.skills.size * 9 / 10)
        assertTrue(incluido.skills.count { it.descargas != null } > incluido.skills.size * 8 / 10)
        val primera = incluido.filtrarSkills("", FiltroSkills(), emptySet()).first()
        assertTrue(primera.estrellas!! > 10_000 && primera.descargas!! > 100_000)
    }
}
