package ia.configurador.app.datos

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

enum class Tema(val etiqueta: String) {
    SISTEMA("Sistema"),
    CLARO("Claro"),
    OSCURO("Oscuro"),
}

data class ValoresAjustes(
    val tema: Tema = Tema.SISTEMA,
    val colorDinamico: Boolean = true,
    val modoAvanzado: Boolean = false,
    /** La bienvenida se muestra una sola vez, la primera vez que se abre la app. */
    val bienvenidaVista: Boolean = false,
    /** Avisar que hace falta Internet antes de bajar una skill del catálogo («No volver a mostrar» lo apaga). */
    val avisoInternetSkills: Boolean = true,
    /** Ids de las skills del catálogo marcadas como favoritas (pestaña «Skills» y paso 3). */
    val skillsFavoritas: Set<String> = emptySet(),
    /** Versión de los Términos y la Política aceptada (0 = ninguna) y su fecha (AAAA-MM-DD). */
    val versionLegalAceptada: Int = 0,
    val fechaLegalAceptada: String = "",
)

private val Context.almacenAjustes by preferencesDataStore(name = "ajustes")

class Ajustes(contexto: Context) {
    private val almacen = contexto.applicationContext.almacenAjustes

    val valores = almacen.data.catch {
        if (it is IOException) emit(emptyPreferences()) else throw it
    }.map { preferencias ->
        ValoresAjustes(
            tema = Tema.entries.firstOrNull { it.name == preferencias[TEMA] } ?: Tema.SISTEMA,
            colorDinamico = preferencias[COLOR_DINAMICO] ?: true,
            modoAvanzado = preferencias[MODO_AVANZADO] ?: false,
            bienvenidaVista = preferencias[BIENVENIDA_VISTA] ?: false,
            avisoInternetSkills = preferencias[AVISO_INTERNET_SKILLS] ?: true,
            skillsFavoritas = preferencias[SKILLS_FAVORITAS].orEmpty(),
            versionLegalAceptada = preferencias[VERSION_LEGAL_ACEPTADA] ?: 0,
            fechaLegalAceptada = preferencias[FECHA_LEGAL_ACEPTADA].orEmpty(),
        )
    }

    suspend fun cambiarTema(tema: Tema) {
        almacen.edit { it[TEMA] = tema.name }
    }

    suspend fun cambiarColorDinamico(activar: Boolean) {
        almacen.edit { it[COLOR_DINAMICO] = activar }
    }

    suspend fun cambiarModoAvanzado(activar: Boolean) {
        almacen.edit { it[MODO_AVANZADO] = activar }
    }

    suspend fun cambiarBienvenidaVista(vista: Boolean) {
        almacen.edit { it[BIENVENIDA_VISTA] = vista }
    }

    suspend fun cambiarAvisoInternetSkills(activar: Boolean) {
        almacen.edit { it[AVISO_INTERNET_SKILLS] = activar }
    }

    suspend fun alternarSkillFavorita(id: String) {
        almacen.edit {
            val actuales = it[SKILLS_FAVORITAS].orEmpty()
            it[SKILLS_FAVORITAS] = if (id in actuales) actuales - id else actuales + id
        }
    }

    suspend fun aceptarDocumentosLegales(version: Int, fecha: String) {
        almacen.edit {
            it[VERSION_LEGAL_ACEPTADA] = version
            it[FECHA_LEGAL_ACEPTADA] = fecha
        }
    }

    private companion object {
        val TEMA = stringPreferencesKey("tema")
        val COLOR_DINAMICO = booleanPreferencesKey("colorDinamico")
        val MODO_AVANZADO = booleanPreferencesKey("modoAvanzado")
        val BIENVENIDA_VISTA = booleanPreferencesKey("bienvenidaVista")
        val AVISO_INTERNET_SKILLS = booleanPreferencesKey("avisoInternetSkills")
        val SKILLS_FAVORITAS = stringSetPreferencesKey("skillsFavoritas")
        val VERSION_LEGAL_ACEPTADA = intPreferencesKey("versionLegalAceptada")
        val FECHA_LEGAL_ACEPTADA = stringPreferencesKey("fechaLegalAceptada")
    }
}
