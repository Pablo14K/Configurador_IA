package ia.configurador.motor

/** Punto de entrada del motor. En la fase 2 se reemplaza por el catálogo, las reglas y los generadores. */
object Motor {
    const val VERSION_FORMATO = 1

    fun saludo(): String = "Configurador IA: motor listo (formato $VERSION_FORMATO)"
}
