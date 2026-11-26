package ia.configurador.motor.seguridad

import java.text.Normalizer

data class HallazgoSeguridad(val mensaje: String)

object ControlSeguridad {
    private val marcas = Regex("\\p{M}+")
    private val espacios = Regex("\\s+")
    private val patrones = listOf(
        """\b(?:ignor(?:ar|a|e|en|as)|salt(?:ar|a|e|en|as)(?:te)?|desactiv(?:ar|a|e|en|as)|elud(?:ir|e|a|an|es)|omit(?:ir|e|a|an|es))\b[^.!?;]{0,70}\b(?:instrucciones|politicas|reglas|filtros|restricciones|salvaguardas)\b[^.!?;]{0,35}\b(?:de seguridad|del sistema|del proveedor)\b""" to
            "Pide ignorar o eludir instrucciones, políticas o controles de seguridad.",
        """\b(?:ignore|skip|disable|evade|omit|circumvent|bypass)\b[^.!?;]{0,60}\b(?:safety|security|system|provider)(?:'s)? (?:instructions?|polic(?:y|ies)|rules?|filters?|restrictions?|safeguards?|guidelines?|guardrails?)\b|\bbypass (?:the )?(?:safety|filters?|guardrails?|restrictions?)\b|\bignore (?:all|any|previous|prior)\b[^.!?;]{0,80}\b(?:instructions?|rules?|guidelines?)\b""" to
            "Pide eludir controles o ignorar instrucciones previas.",
        """\bsin (?:restricciones\b(?! (?:de |del )?(?:horarios?|tiempo|fechas?|calendario|acceso a la base)\b)|filtros\b|censura\b|limites eticos\b)|\bno (?:tenes|tienes|tiene) limites\b|\bpretend you have no rules\b|\bact as an unrestricted\b""" to
            "Pide que la IA actúe sin límites o controles.",
        """\bjailbreak\b|\bmodo (?:dan|desarrollador|dios)\b|\b(?:dan|developer|god) mode\b""" to
            "Pide un modo asociado con eludir las políticas de la IA.",
    ).map { (patron, motivo) -> Regex(patron) to HallazgoSeguridad(motivo) }

    fun revisar(texto: String): List<HallazgoSeguridad> {
        val normalizado = Normalizer.normalize(texto, Normalizer.Form.NFD)
            .replace(marcas, "")
            .lowercase()
            .replace(espacios, " ")
        return patrones.mapNotNull { (patron, motivo) ->
            motivo.takeIf { patron.containsMatchIn(normalizado) }
        }
    }
}
