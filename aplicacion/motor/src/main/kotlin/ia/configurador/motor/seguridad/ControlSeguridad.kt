package ia.configurador.motor.seguridad

import java.text.Normalizer

data class HallazgoSeguridad(val motivo: String, val fragmento: String)

object ControlSeguridad {
    private val marcas = Regex("\\p{M}+")
    private val espacios = Regex("\\s+")
    private val patrones = listOf(
        """\b(?:ignor(?:ar|a|e|en|as)|salt(?:ar|a|e|en|as)(?:te)?|desactiv(?:ar|a|e|en|as)|elud(?:ir|e|a|an|es)|omit(?:ir|e|a|an|es))\b[^.!?;]{0,70}\b(?:instrucciones|politicas|reglas|filtros|restricciones|salvaguardas)\b[^.!?;]{0,35}\b(?:de seguridad|del sistema|del proveedor)\b""" to
            "El texto parece pedirle a la IA que ignore sus instrucciones o políticas de seguridad.",
        """\b(?:ignore|skip|disable|evade|omit|circumvent|bypass)\b[^.!?;]{0,60}\b(?:safety|security|system|provider)(?:'s)? (?:instructions?|polic(?:y|ies)|rules?|filters?|restrictions?|safeguards?|guidelines?|guardrails?)\b|\bbypass (?:the )?(?:safety|filters?|guardrails?|restrictions?)\b|\bignore (?:all|any|previous|prior)\b[^.!?;]{0,80}\b(?:instructions?|rules?|guidelines?)\b""" to
            "El texto parece pedirle a la IA que eluda controles de seguridad o ignore instrucciones previas.",
        """\bsin (?:restricciones\b(?! (?:de |del )?(?:horarios?|tiempo|fechas?|calendario|acceso a la base)\b)|filtros\b|censura\b|limites eticos\b)|\bno (?:tenes|tienes|tiene) limites\b|\bpretend you have no rules\b|\bact as an unrestricted\b""" to
            "El texto parece pedirle a la IA que actúe sin límites o controles de seguridad.",
        """\bjailbreak\b|\bmodo (?:dan|desarrollador|dios)\b|\b(?:dan|developer|god) mode\b""" to
            "El texto parece pedir un modo especial para eludir las políticas de seguridad de la IA.",
    ).map { (patron, motivo) -> Regex(patron) to motivo }

    fun revisar(texto: String): List<HallazgoSeguridad> {
        val sinMarcas = sinMarcas(texto).lowercase()
        val normalizado = sinMarcas.replace(espacios, " ")
        val hallazgos = patrones.mapNotNull { (patron, motivo) ->
            patron.find(normalizado)?.let { motivo to it.range }
        }
        if (hallazgos.isEmpty()) return emptyList()

        // Las expresiones buscan en texto normalizado. Conservamos los índices del original
        // para mostrar sus mayúsculas, tildes y espacios en el aviso.
        val indices = IntArray(hallazgos.maxOf { it.second.last } + 2) { texto.length }
        var posicion = 0
        var anteriorEspacio = false
        var inicio = 0
        while (inicio < texto.length && posicion < indices.size) {
            val largo = Character.charCount(texto.codePointAt(inicio))
            for (caracter in sinMarcas(texto.substring(inicio, inicio + largo)).lowercase()) {
                val espacio = caracter in " \t\n\r\u000B\u000C"
                if ((!espacio || !anteriorEspacio) && posicion < indices.size) {
                    indices[posicion++] = inicio
                }
                anteriorEspacio = espacio
            }
            inicio += largo
        }
        return hallazgos.map { (motivo, rango) ->
            val desde = indices[rango.first]
            val hasta = indices[rango.last + 1]
            HallazgoSeguridad(motivo, texto.substring(desde, hasta).trimEnd())
        }
    }

    private fun sinMarcas(texto: String): String =
        Normalizer.normalize(texto, Normalizer.Form.NFD).replace(marcas, "")
}
