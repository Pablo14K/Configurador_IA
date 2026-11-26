package ia.configurador.motor.catalogo

import ia.configurador.motor.jsonMotor
import ia.configurador.motor.modelo.Catalogo

object CargadorCatalogo {
    fun cargar(json: String): Catalogo = jsonMotor.decodeFromString<Catalogo>(json)

    fun incluido(): Catalogo {
        val recurso = checkNotNull(CargadorCatalogo::class.java.getResourceAsStream("/catalogo/catalogo.json")) {
            "No se encontró el recurso /catalogo/catalogo.json."
        }
        return recurso.bufferedReader(Charsets.UTF_8).use { cargar(it.readText()) }
    }
}
