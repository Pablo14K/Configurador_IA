package ia.configurador.motor.catalogo

import ia.configurador.motor.modelo.Catalogo
import ia.configurador.motor.modelo.Herramienta
import ia.configurador.motor.modelo.Opcion
import ia.configurador.motor.modelo.TipoOpcion
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.intOrNull

internal fun Opcion.acepta(valor: JsonElement): Boolean {
    if (valor == JsonNull) return true
    val primitivo = valor as? JsonPrimitive
    return when (tipo) {
        TipoOpcion.INTERRUPTOR -> primitivo != null && !primitivo.isString && primitivo.booleanOrNull != null
        TipoOpcion.UNICA -> primitivo != null && primitivo.isString && valores.any { it.id == primitivo.content }
        TipoOpcion.MULTIPLE -> valor is JsonArray && valor.all { elemento ->
            elemento is JsonPrimitive && elemento.isString && valores.any { it.id == elemento.content }
        }
        TipoOpcion.NUMERO -> {
            val numero = primitivo?.takeUnless { it.isString }?.intOrNull
            numero != null && (minimo == null || numero >= minimo) && (maximo == null || numero <= maximo)
        }
        TipoOpcion.TEXTO -> primitivo?.isString == true
    }
}

internal fun Catalogo.titulosReferencias(): Map<String, String> = buildMap {
    for (modulo in modulos) {
        for (opcion in modulo.opciones) {
            put(opcion.id, opcion.titulo)
            if (opcion.tipo == TipoOpcion.UNICA || opcion.tipo == TipoOpcion.MULTIPLE) {
                for (valor in opcion.valores) {
                    put("${opcion.id}=${valor.id}", "${opcion.titulo}: ${valor.titulo}")
                }
            }
        }
    }
    for (herramienta in herramientas) put("herramienta:${herramienta.id}", herramienta.nombre)
}

internal fun Herramienta.errorModelo(modelo: String?, razonamiento: String?): String? {
    val disponibles = if (modelo == null) modelos else modelos.filter { it.id == modelo }
    return when {
        modelo != null && disponibles.isEmpty() -> "El modelo «$modelo» no existe en $nombre."
        razonamiento != null && disponibles.none { razonamiento in it.razonamientos } ->
            "El razonamiento «$razonamiento» no está disponible para ${modelo ?: nombre}."
        else -> null
    }
}
