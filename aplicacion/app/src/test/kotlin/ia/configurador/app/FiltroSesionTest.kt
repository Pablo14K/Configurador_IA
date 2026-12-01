package ia.configurador.app

import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.lifecycle.viewModelScope
import ia.configurador.app.datos.Ajustes
import ia.configurador.app.datos.almacenAjustes
import ia.configurador.app.datos.FiltroSkills
import ia.configurador.app.datos.OrdenSkills
import ia.configurador.app.datos.RepositorioModelosPropios
import ia.configurador.app.estado.AjustesViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/** El filtro de skills dura lo que la sesión (pedido del usuario, 01/12/2026). */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class FiltroSesionTest {
    @get:Rule
    val temporal = TemporaryFolder()

    private val creados = mutableListOf<AjustesViewModel>()

    @Before
    fun preparar() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun limpiar() {
        creados.forEach { it.viewModelScope.cancel() }
        Dispatchers.resetMain()
    }

    private fun abrirApp(): AjustesViewModel {
        val contexto = RuntimeEnvironment.getApplication()
        return AjustesViewModel(Ajustes(contexto), "prueba", RepositorioModelosPropios(temporal.root)).also { creados += it }
    }

    @Test
    fun alCerrarYAbrirLaAppElFiltroVuelveALoDeFabrica() = runBlocking<Unit> {
        val sesion = abrirApp()
        assertEquals(FiltroSkills(), sesion.filtroSkills.value)
        val cambiado = FiltroSkills(OrdenSkills.NOMBRE, setOf("documentos"), 100, 0, true)
        sesion.cambiarFiltroSkills(cambiado)
        assertEquals(cambiado, sesion.filtroSkills.value)
        // Otra sesión de la app (otro ViewModel): arranca de fábrica.
        assertEquals(FiltroSkills(), abrirApp().filtroSkills.value)
    }

    @Test
    fun borraElFiltroQueGuardabanLasVersionesAnteriores() = runBlocking<Unit> {
        val contexto = RuntimeEnvironment.getApplication()
        val clave = stringPreferencesKey("filtroSkills")
        contexto.almacenAjustes.edit { it[clave] = """{"orden":"NOMBRE"}""" }
        abrirApp()
        withTimeout(5_000) { contexto.almacenAjustes.data.first { it[clave] == null } }
        assertNull(contexto.almacenAjustes.data.first()[clave])
    }
}
