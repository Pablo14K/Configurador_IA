package ia.configurador.motor

import ia.configurador.motor.catalogo.CargadorCatalogo
import ia.configurador.motor.catalogo.ValidadorCatalogo
import ia.configurador.motor.empaquetado.Empaquetador
import ia.configurador.motor.generadores.ArchivoGenerado
import ia.configurador.motor.generadores.Exportador
import ia.configurador.motor.importacion.ImportadorGuia
import ia.configurador.motor.importacion.LectorSkills
import ia.configurador.motor.importacion.LecturaSkills
import ia.configurador.motor.importacion.ResultadoImportacion
import ia.configurador.motor.importacion.leerSkillDescargada
import ia.configurador.motor.modelo.Catalogo
import ia.configurador.motor.modelo.FilaDelegacion
import ia.configurador.motor.modelo.Perfil
import ia.configurador.motor.modelo.ReglaPropia
import ia.configurador.motor.modelo.SkillCatalogada
import ia.configurador.motor.reglas.CategoriaAviso
import ia.configurador.motor.reglas.LugarAviso
import ia.configurador.motor.reglas.Combinador
import ia.configurador.motor.reglas.ProblemaPerfil
import ia.configurador.motor.reglas.Resolutor
import ia.configurador.motor.reglas.revisarPerfil
import ia.configurador.motor.reglas.sugerirDelegacion
import java.io.OutputStream
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull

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

    fun quitarObjetivo(c: Catalogo, p: Perfil, objetivoId: String) = Combinador.quitarObjetivo(c, p, objetivoId)

    fun detalleObjetivo(c: Catalogo, objetivoId: String) = Combinador.detalleObjetivo(c, objetivoId)

    fun aplicarPlantilla(c: Catalogo, p: Perfil, plantillaId: String) = Combinador.aplicarPlantilla(c, p, plantillaId)

    fun delegacionSugerida(c: Catalogo, p: Perfil): List<FilaDelegacion> = sugerirDelegacion(c, p)

    fun cambiarReferencia(c: Catalogo, p: Perfil, referencia: String, activar: Boolean, texto: String? = null) =
        Combinador.cambiarReferencia(c, p, referencia, activar, texto)

    fun validarPerfil(c: Catalogo, p: Perfil) = Combinador.validarPerfil(c, p)

    fun prepararImportacion(c: Catalogo, p: Perfil) = Combinador.prepararImportacion(c, p).let { compatible ->
        val revision = revisarPerfil(c, compatible.perfil)
        compatible.copy(perfil = revision.perfil, problemas = compatible.problemas + revision.avisos.map { aviso ->
            val ruta = (aviso.lugar as? LugarAviso.Campo)?.nombre ?: "seguridad"
            ProblemaPerfil(ruta, "${aviso.titulo}. ${aviso.porque}", aviso.comoSeArregla)
        })
    }

    fun importarGuia(c: Catalogo, texto: String, nombreArchivo: String, id: String, fecha: String): ResultadoImportacion =
        ImportadorGuia.importar(c, texto, nombreArchivo, id, fecha)

    fun resolver(c: Catalogo, p: Perfil, destinoId: String) = Resolutor.resolver(c, p, destinoId)

    fun revisarReglaPropia(c: Catalogo, p: Perfil, regla: ReglaPropia) =
        resolver(c, p.copy(
            reglasPropias = listOf(regla), exportacion = p.exportacion.copy(incluirPorques = true),
        ), p.destinoPrincipal).avisos.firstOrNull {
            it.lugar == LugarAviso.Campo("reglasPropias") &&
                it.categoria in setOf(CategoriaAviso.SEGURIDAD, CategoriaAviso.CATALOGO)
        }

    fun leerSkills(nombreArchivo: String, bytes: ByteArray): LecturaSkills = LectorSkills.leer(nombreArchivo, bytes)

    fun skillDesdeDescarga(skill: SkillCatalogada, archivos: Map<String, ByteArray>): LecturaSkills =
        leerSkillDescargada(skill, archivos)

    fun exportar(
        c: Catalogo, p: Perfil, fecha: String,
        archivosTerceros: Map<String, Map<String, ByteArray>> = emptyMap(),
    ) = Exportador.exportar(c, p, fecha, archivosTerceros)

    fun empaquetar(archivos: List<ArchivoGenerado>, salida: OutputStream) = Empaquetador.zip(archivos, salida)

    fun perfilAJson(p: Perfil): String = jsonMotor.encodeToString(p)

    fun formatoPerfil(json: String): Int? =
        ((jsonMotor.parseToJsonElement(json) as? JsonObject)?.get("formato") as? JsonPrimitive)?.intOrNull

    fun perfilDesdeJson(json: String): Perfil = jsonMotor.decodeFromString<Perfil>(json)
}
