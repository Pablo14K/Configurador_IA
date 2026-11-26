package ia.configurador.motor

import ia.configurador.motor.catalogo.CargadorCatalogo
import ia.configurador.motor.catalogo.ValidadorCatalogo
import ia.configurador.motor.empaquetado.Empaquetador
import ia.configurador.motor.generadores.ArchivoGenerado
import ia.configurador.motor.generadores.Exportador
import ia.configurador.motor.modelo.Catalogo
import ia.configurador.motor.modelo.Perfil
import ia.configurador.motor.reglas.Combinador
import ia.configurador.motor.reglas.Resolutor
import java.io.OutputStream

/** Punto de entrada para cargar catálogos, editar perfiles y generar los archivos de trabajo. */
object Motor {
    const val VERSION_FORMATO = 1

    fun saludo(): String = "Configurador IA: motor listo (formato $VERSION_FORMATO)"

    fun cargarCatalogo(json: String) = CargadorCatalogo.cargar(json)

    fun catalogoIncluido() = CargadorCatalogo.incluido()

    fun validarCatalogo(c: Catalogo) = ValidadorCatalogo.validar(c)

    fun nuevoPerfil(c: Catalogo, id: String, nombre: String, destinoPrincipal: String, fecha: String) =
        Combinador.nuevoPerfil(c, id, nombre, destinoPrincipal, fecha)

    fun aplicarObjetivo(c: Catalogo, p: Perfil, objetivoId: String) = Combinador.aplicarObjetivo(c, p, objetivoId)

    fun aplicarPlantilla(c: Catalogo, p: Perfil, plantillaId: String) = Combinador.aplicarPlantilla(c, p, plantillaId)

    fun validarPerfil(c: Catalogo, p: Perfil) = Combinador.validarPerfil(c, p)

    fun resolver(c: Catalogo, p: Perfil, destinoId: String) = Resolutor.resolver(c, p, destinoId)

    fun exportar(c: Catalogo, p: Perfil, fecha: String) = Exportador.exportar(c, p, fecha)

    fun empaquetar(archivos: List<ArchivoGenerado>, salida: OutputStream) = Empaquetador.zip(archivos, salida)

    fun perfilAJson(p: Perfil): String = jsonMotor.encodeToString(p)

    fun perfilDesdeJson(json: String): Perfil = jsonMotor.decodeFromString<Perfil>(json)
}
