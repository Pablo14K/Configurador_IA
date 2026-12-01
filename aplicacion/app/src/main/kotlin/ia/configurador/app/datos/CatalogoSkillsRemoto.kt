package ia.configurador.app.datos

import ia.configurador.motor.catalogo.CargadorSkills
import ia.configurador.motor.catalogo.ValidadorSkills
import ia.configurador.motor.modelo.CatalogoSkills
import ia.configurador.motor.seguridad.ControlSeguridad
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import java.time.LocalDate
import java.time.format.DateTimeParseException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

// El catálogo se lee del mismo repositorio de la app, de su carpeta `skills/` (decisiones del usuario, 01/12/2026): el archivo
// que está en `main` es el que reciben las apps instaladas. GitHub sólo lo entrega sin cuenta si el repositorio es público.
internal const val REPOSITORIO_CATALOGO = "Pablo14K/Configurador_IA"
// Relativa a la raíz del repositorio.
internal const val RUTA_CATALOGO = "skills/skills_terceros.json"
internal const val URL_CATALOGO = "https://raw.githubusercontent.com/$REPOSITORIO_CATALOGO/main/$RUTA_CATALOGO"
internal const val CATALOGO_NO_ENCONTRADO = "No se encontró el catálogo en el repositorio de la app. Si el repositorio " +
    "es privado, GitHub no deja leerlo sin una cuenta: hace falta que sea público."
private const val ARCHIVO_CATALOGO = "skills_terceros.json"
// Con 1000 skills el catálogo pesa unos 2,5 MB: los topes dejan lugar para crecer sin abrir la puerta a archivos enormes.
private const val LIMITE_CATALOGO = 16 * 1024 * 1024
internal const val MAXIMO_SKILLS = 5000
private const val CATALOGO_GRANDE = "El catálogo supera el límite de 16 MB."
private val accesoCatalogo = Any()

internal sealed interface ResultadoCatalogo {
    data class Actualizado(val cantidad: Int, val revisadoEl: String, val nuevas: Int = 0) : ResultadoCatalogo
    data class YaEsElUltimo(val revisadoEl: String) : ResultadoCatalogo
    data object SinConexion : ResultadoCatalogo
    data class Invalido(val motivo: String) : ResultadoCatalogo
}

internal data class CatalogoSkillsActivo(val catalogo: CatalogoSkills, val descargado: Boolean)

/** Orden de las versiones del catálogo: primero la fecha y, el mismo día, la edición. */
internal fun CatalogoSkills.esPosteriorA(otro: CatalogoSkills?): Boolean = when {
    otro == null -> true
    revisadoEl != otro.revisadoEl -> revisadoEl > otro.revisadoEl
    else -> edicion > otro.edicion
}

private val catalogoIncluido by lazy {
    runCatching { CargadorSkills.incluido().also { check(ValidadorSkills.validar(it).isEmpty()) } }
}

internal fun catalogoSkillsLocal(carpeta: File): Result<CatalogoSkillsActivo> = catalogoIncluido.map { incluido ->
    val descargado = leerCatalogoDescargado(carpeta)?.takeIf { it.esPosteriorA(incluido) }
    CatalogoSkillsActivo(descargado ?: incluido, descargado != null)
}

internal fun volverAlCatalogoIncluido(carpeta: File) {
    synchronized(accesoCatalogo) {
        Files.deleteIfExists(File(carpeta, ARCHIVO_CATALOGO).toPath())
    }
}

internal suspend fun buscarCatalogoNuevo(red: RedSkills, actual: CatalogoSkills, carpeta: File): ResultadoCatalogo {
    val bytes = try {
        red.bajar(URL_CATALOGO, LIMITE_CATALOGO)
    } catch (_: DescargaDemasiadoGrande) {
        return ResultadoCatalogo.Invalido(CATALOGO_GRANDE)
    } catch (_: ArchivoNoEncontrado) {
        return ResultadoCatalogo.Invalido(CATALOGO_NO_ENCONTRADO)
    } catch (error: FuenteRedirigida) {
        return ResultadoCatalogo.Invalido(error.message.orEmpty())
    } catch (error: IOException) {
        return if (error.sinConexion()) ResultadoCatalogo.SinConexion
        else ResultadoCatalogo.Invalido("No se pudo descargar el catálogo. Vuelve a intentarlo más tarde.")
    }
    return withContext(Dispatchers.IO) {
        if (bytes.size > LIMITE_CATALOGO) return@withContext ResultadoCatalogo.Invalido(CATALOGO_GRANDE)
        val nuevo = decodificarCatalogo(bytes)
            ?: return@withContext ResultadoCatalogo.Invalido("El archivo del catálogo no se pudo leer.")
        val problema = problemaCatalogo(nuevo)
        if (problema != null) return@withContext ResultadoCatalogo.Invalido(problema)

        synchronized(accesoCatalogo) {
            ensureActive()
            val masNuevo = listOfNotNull(actual, catalogoIncluido.getOrNull(), leerCatalogoDescargado(carpeta))
                .reduce { a, b -> if (b.esPosteriorA(a)) b else a }
            if (!nuevo.esPosteriorA(masNuevo)) ResultadoCatalogo.YaEsElUltimo(masNuevo.revisadoEl)
            else try {
                guardarCatalogo(carpeta, bytes)
                ResultadoCatalogo.Actualizado(nuevo.skills.size, nuevo.revisadoEl, nuevas = nuevo.skills.size - actual.skills.size)
            } catch (_: IOException) {
                ResultadoCatalogo.Invalido("No se pudo guardar el catálogo. Comprueba que tengas espacio y vuelve a intentarlo.")
            } catch (_: SecurityException) {
                ResultadoCatalogo.Invalido("Android no permitió guardar el catálogo. Vuelve a intentarlo.")
            }
        }
    }
}

private fun leerCatalogoDescargado(carpeta: File): CatalogoSkills? {
    val bytes = try {
        File(carpeta, ARCHIVO_CATALOGO).inputStream().use { it.readHasta(LIMITE_CATALOGO) }
    } catch (_: IOException) {
        null
    } catch (_: SecurityException) {
        null
    } ?: return null
    return decodificarCatalogo(bytes)?.takeIf { problemaCatalogo(it) == null }
}

private fun decodificarCatalogo(bytes: ByteArray): CatalogoSkills? = try {
    CargadorSkills.desdeJson(bytes.decodeToString(throwOnInvalidSequence = true))
} catch (_: IllegalArgumentException) {
    null
} catch (_: IOException) {
    null
}

private fun problemaCatalogo(catalogo: CatalogoSkills): String? {
    if (catalogo.formato != 1) return "El formato del catálogo no es compatible con esta versión de la app."
    if (catalogo.skills.size > MAXIMO_SKILLS) return "El catálogo supera el límite de $MAXIMO_SKILLS skills."
    val fecha = try {
        LocalDate.parse(catalogo.revisadoEl)
    } catch (_: DateTimeParseException) {
        return "La fecha de revisión del catálogo debe ser válida y usar el formato AAAA-MM-DD."
    }
    if (fecha.year !in 1..9999 || fecha.toString() != catalogo.revisadoEl) {
        return "La fecha de revisión del catálogo debe usar el formato AAAA-MM-DD."
    }
    ValidadorSkills.validar(catalogo).firstOrNull()?.let {
        return "El catálogo tiene un dato inválido en ${it.ruta}. ${it.mensaje}"
    }
    val indice = catalogo.skills.indexOfFirst {
        ControlSeguridad.revisar(it.titulo).isNotEmpty() || ControlSeguridad.revisar(it.descripcion).isNotEmpty()
    }
    return if (indice >= 0) "El título o la descripción de la skill ${indice + 1} no superó el control de seguridad." else null
}

private fun guardarCatalogo(carpeta: File, bytes: ByteArray) {
    val directorio = Files.createDirectories(carpeta.toPath())
    val temporal = Files.createTempFile(directorio, "catalogo-", ".tmp")
    try {
        temporal.toFile().outputStream().use { salida ->
            salida.write(bytes)
            salida.fd.sync()
        }
        Files.move(temporal, directorio.resolve(ARCHIVO_CATALOGO), ATOMIC_MOVE, REPLACE_EXISTING)
    } finally {
        Files.deleteIfExists(temporal)
    }
}
