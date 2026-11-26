package ia.configurador.motor.reglas

enum class Gravedad { ERROR, ADVERTENCIA, INFORMACION }

enum class CategoriaAviso {
    SEGURIDAD, CONFLICTO, FALTANTE, SUGERENCIA, LIMITE, VARIABLE, INSTALADOR, CATALOGO, ARCHIVO, COMBINACION,
}

sealed interface LugarAviso {
    data class Opcion(val opcionId: String) : LugarAviso
    data class Campo(val nombre: String) : LugarAviso
    data class Seccion(val seccionId: String) : LugarAviso
    data class Herramienta(val herramientaId: String) : LugarAviso
    data class Archivo(val ruta: String) : LugarAviso
}

data class Aviso(
    val gravedad: Gravedad,
    val categoria: CategoriaAviso,
    val titulo: String,
    val quePaso: String,
    val porque: String,
    val comoSeArregla: String,
    val lugar: LugarAviso? = null,
    val variable: String? = null,
) {
    val mensaje: String get() = "$titulo. $quePaso $porque"
}

data class Conflicto(val a: String, val b: String, val mensaje: String, val porque: String, val comoSeArregla: String)
data class Faltante(val origen: String, val referencia: String, val mensaje: String, val porque: String, val comoSeArregla: String)
data class Sugerencia(val origen: String, val referencia: String, val mensaje: String, val porque: String, val comoSeArregla: String)
