package ia.configurador.app.datos

import android.content.SharedPreferences

class OrigenPlantillas(private val preferencias: SharedPreferences) {
    fun obtener(perfilId: String): String? = preferencias.getString(perfilId, null)

    fun registrar(perfilId: String, plantillaId: String) {
        preferencias.edit().putString(perfilId, plantillaId).apply()
    }
}
