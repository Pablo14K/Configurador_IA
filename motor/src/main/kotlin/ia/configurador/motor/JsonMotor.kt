package ia.configurador.motor

import kotlinx.serialization.json.Json

internal val jsonMotor = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
    prettyPrint = true
    encodeDefaults = true
}
