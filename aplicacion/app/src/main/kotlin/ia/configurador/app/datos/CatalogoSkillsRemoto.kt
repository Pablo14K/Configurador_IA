package ia.configurador.app.datos

import ia.configurador.motor.catalogo.CargadorSkills
import ia.configurador.motor.catalogo.ValidadorSkills
import ia.configurador.motor.modelo.CatalogoSkills
import ia.configurador.motor.modelo.ParteCatalogo
import ia.configurador.motor.modelo.ParteSkills
import ia.configurador.motor.seguridad.ControlSeguridad
import java.io.File
import java.io.IOException
import java.io.InputStreamReader
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction
import java.nio.channels.FileChannel
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import java.nio.file.StandardOpenOption
import java.nio.file.attribute.BasicFileAttributes
import java.security.MessageDigest
import java.time.LocalDate
import java.time.format.DateTimeParseException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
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
/** Las partes del catálogo están en `skills/` del mismo repositorio ([ParteCatalogo.ruta] es relativa a esa carpeta). */
internal fun urlParteCatalogo(ruta: String): String =
    "https://raw.githubusercontent.com/$REPOSITORIO_CATALOGO/main/${RUTA_CATALOGO.substringBeforeLast('/')}/$ruta"
internal const val LISTA_A_MEDIAS = "La lista se está actualizando en el repositorio. Vuelve a deslizarla en unos minutos."
private const val ARCHIVO_CATALOGO = "skills_terceros.json"
private const val PREFIJO_TEMPORAL = "catalogo-"
private const val SUFIJO_TEMPORAL = ".tmp"
private const val MEGA = 1024 * 1024
private val accesoCatalogo = Any()

/**
 * El catálogo no tiene tope de skills ni de megas (pedido del usuario, 06/12/2026): sólo se rechaza uno que no entraría en
 * la memoria que Android le da a la app. Abierto ocupa unas 2,5 veces lo que pesa el archivo (en la JVM, 1,2 el catálogo y
 * 0,3 el índice de búsqueda; en Android los textos con tildes ocupan el doble) y, mientras se actualiza, conviven dos
 * versiones: se admite hasta 1/10 de esa memoria. Con 256 MB son 25 MB, unas 13.000 skills con el tamaño de hoy; con 512 MB,
 * el doble.
 */
internal fun limiteCatalogoBytes(memoriaApp: Long = Runtime.getRuntime().maxMemory()): Long = memoriaApp / 10

/** El catálogo se leyó pero su índice de búsqueda no entró en la memoria (no debería pasar con [limiteCatalogoBytes]). */
internal class CatalogoSinMemoria : IllegalStateException("El catálogo no entra en la memoria de este teléfono.")

/** Carga el catálogo activo y arma su índice de búsqueda (fuera del hilo de la pantalla). */
internal fun catalogoSkillsConIndice(carpeta: File): Result<CatalogoSkillsActivo> =
    catalogoSkillsLocal(carpeta).fold(
        onSuccess = { activo ->
            try {
                activo.catalogo.indice()
                Result.success(activo)
            } catch (_: OutOfMemoryError) {
                Result.failure(CatalogoSinMemoria())
            }
        },
        onFailure = { Result.failure(it) },
    )

internal fun catalogoDemasiadoGrande(limiteBytes: Long): String =
    "El catálogo nuevo no entra en la memoria de este teléfono (admite hasta ${limiteBytes / MEGA} MB). La app no " +
        "limita la cantidad de skills."

internal sealed interface ResultadoCatalogo {
    data class Actualizado(val cantidad: Int, val revisadoEl: String, val nuevas: Int = 0) : ResultadoCatalogo
    data class YaEsElUltimo(val revisadoEl: String) : ResultadoCatalogo
    data object SinConexion : ResultadoCatalogo
    data class Invalido(val motivo: String) : ResultadoCatalogo
}

/** La lista de skills que muestra la app: siempre la última que se bajó del repositorio (la app no trae una propia). */
internal data class CatalogoSkillsActivo(val catalogo: CatalogoSkills)

/**
 * Todavía no se bajó ninguna lista. Desde la 0.22.0 la app no trae la lista adentro (pedido del usuario, 06/12/2026: las
 * skills viven en sus repositorios y la lista, en el de la app): la pantalla invita a deslizar hacia abajo para traerla.
 */
internal class SinListaDeSkills : IllegalStateException("Todavía no se bajó la lista de skills.")

/** Orden de las versiones del catálogo: primero la fecha y, el mismo día, la edición. */
internal fun CatalogoSkills.esPosteriorA(otro: CatalogoSkills?): Boolean = when {
    otro == null -> true
    revisadoEl != otro.revisadoEl -> revisadoEl > otro.revisadoEl
    else -> edicion > otro.edicion
}

/**
 * El catálogo descargado ya leído y validado (o `null` si el archivo no sirve), con la fecha y el tamaño del archivo: las
 * pantallas comparten el mismo objeto en lugar de leer y validar otra vez miles de skills cada una.
 */
private class CatalogoLeido(val archivo: File, val modificado: Long, val tam: Long, val catalogo: CatalogoSkills?)

@Volatile private var catalogoLeido: CatalogoLeido? = null

internal fun catalogoSkillsLocal(carpeta: File): Result<CatalogoSkillsActivo> =
    leerCatalogoDescargado(carpeta)?.let { Result.success(CatalogoSkillsActivo(it)) } ?: Result.failure(SinListaDeSkills())

/** Borra la lista guardada en el teléfono (para las pruebas; la app no tiene un botón para esto). */
internal fun olvidarListaDeSkills(carpeta: File) {
    synchronized(accesoCatalogo) {
        Files.deleteIfExists(File(carpeta, ARCHIVO_CATALOGO).toPath())
        catalogoLeido = null
    }
}

/**
 * Baja la lista de `main` y, si es más nueva que la que hay, la guarda. [actual] es la que muestra la pantalla (`null` si
 * todavía no hay ninguna). Si la lista viene en partes, baja cada una, comprueba su tamaño y su sha256, y las junta.
 */
internal suspend fun buscarCatalogoNuevo(
    red: RedSkills,
    actual: CatalogoSkills?,
    carpeta: File,
    limiteBytes: Long = limiteCatalogoBytes(),
): ResultadoCatalogo {
    // Todo se baja directo a archivos temporales de la misma carpeta: no se junta en memoria y la lista que sirve se mueve
    // en un paso. Se crean sin poder cancelarse a medias, para que el `finally` siempre los conozca y los borre.
    val temporales = mutableListOf<File>()
    suspend fun nuevoTemporal(): File = withContext(NonCancellable + Dispatchers.IO) {
        val directorio = Files.createDirectories(carpeta.toPath())
        if (temporales.isEmpty()) borrarTemporalesViejos(directorio.toFile())
        Files.createTempFile(directorio, PREFIJO_TEMPORAL, SUFIJO_TEMPORAL).toFile().also { temporales += it }
    }
    try {
        val archivoIndice = nuevoTemporal()
        currentCoroutineContext().ensureActive()
        bajarParteDeLaLista(red, URL_CATALOGO, limiteBytes, archivoIndice, esParte = false)?.let { return it }
        val indice = withContext(Dispatchers.IO) {
            if (archivoIndice.length() > limiteBytes) return@withContext ResultadoCatalogo.Invalido(catalogoDemasiadoGrande(limiteBytes))
            when (val lectura = leerArchivoCatalogo(archivoIndice)) {
                LecturaCatalogo.SinMemoria -> ResultadoCatalogo.Invalido(catalogoDemasiadoGrande(limiteBytes))
                LecturaCatalogo.Ilegible -> ResultadoCatalogo.Invalido("El archivo del catálogo no se pudo leer.")
                is LecturaCatalogo.Leido -> problemaCatalogo(lectura.catalogo)?.let { ResultadoCatalogo.Invalido(it) } ?: lectura.catalogo
            }
        }
        if (indice !is CatalogoSkills) return indice as ResultadoCatalogo
        // Antes de bajar las partes: si no es más nueva, no hace falta.
        withContext(Dispatchers.IO) { masNueva(actual, carpeta, limiteBytes) }?.let { masNuevo ->
            if (!indice.esPosteriorA(masNuevo)) return ResultadoCatalogo.YaEsElUltimo(masNuevo.revisadoEl)
        }

        var nuevo = indice
        var archivoNuevo = archivoIndice
        if (indice.partes.isNotEmpty()) {
            val skills = ArrayList(indice.skills)
            var restante = limiteBytes - archivoIndice.length()
            for (parte in indice.partes) {
                if (parte.tam > restante) return ResultadoCatalogo.Invalido(catalogoDemasiadoGrande(limiteBytes))
                val archivoParte = nuevoTemporal()
                bajarParteDeLaLista(red, urlParteCatalogo(parte.ruta), parte.tam, archivoParte, esParte = true)?.let { return it }
                val leida = withContext(Dispatchers.IO) {
                    val igual = archivoParte.length() == parte.tam && sha256(archivoParte).equals(parte.sha256, ignoreCase = true)
                    val lectura = if (igual) leerArchivoParte(archivoParte) else null
                    Files.deleteIfExists(archivoParte.toPath())
                    lectura
                }
                when (leida) {
                    null -> return ResultadoCatalogo.Invalido(LISTA_A_MEDIAS)
                    LecturaParte.SinMemoria -> return ResultadoCatalogo.Invalido(catalogoDemasiadoGrande(limiteBytes))
                    LecturaParte.Ilegible -> return ResultadoCatalogo.Invalido("Una parte del catálogo no se pudo leer.")
                    is LecturaParte.Leida -> skills += leida.parte.skills
                }
                restante -= parte.tam
            }
            nuevo = indice.copy(skills = skills, partes = emptyList())
            problemaCatalogo(nuevo)?.let { return ResultadoCatalogo.Invalido(it) }
            archivoNuevo = nuevoTemporal()
            withContext(Dispatchers.IO) { archivoNuevo.outputStream().buffered().use { CargadorSkills.aFlujo(nuevo, it) } }
        }

        return withContext(Dispatchers.IO) {
            synchronized(accesoCatalogo) {
                ensureActive()
                val masNuevo = masNueva(actual, carpeta, limiteBytes)
                if (masNuevo != null && !nuevo.esPosteriorA(masNuevo)) ResultadoCatalogo.YaEsElUltimo(masNuevo.revisadoEl)
                else try {
                    instalarCatalogo(carpeta, archivoNuevo, nuevo)
                    ResultadoCatalogo.Actualizado(
                        nuevo.skills.size, nuevo.revisadoEl, nuevas = nuevo.skills.size - (actual?.skills?.size ?: 0),
                    )
                } catch (_: IOException) {
                    ResultadoCatalogo.Invalido(NO_SE_PUDO_GUARDAR)
                } catch (_: SecurityException) {
                    ResultadoCatalogo.Invalido(ANDROID_NO_PERMITIO)
                }
            }
        }
    } catch (_: IOException) {
        return ResultadoCatalogo.Invalido(NO_SE_PUDO_GUARDAR)
    } catch (_: SecurityException) {
        return ResultadoCatalogo.Invalido(ANDROID_NO_PERMITIO)
    } catch (_: OutOfMemoryError) {
        // Al juntar las partes conviven el índice, lo ya leído y la lista entera: si no entra, se avisa en vez de cerrar.
        return ResultadoCatalogo.Invalido(catalogoDemasiadoGrande(limiteBytes))
    } finally {
        withContext(NonCancellable + Dispatchers.IO) {
            for (temporal in temporales) {
                try {
                    Files.deleteIfExists(temporal.toPath())
                } catch (_: IOException) {
                } catch (_: SecurityException) {
                }
            }
        }
    }
}

/** La más nueva entre la que muestra la pantalla y la guardada (`null` si no hay ninguna). */
private fun masNueva(actual: CatalogoSkills?, carpeta: File, limiteBytes: Long): CatalogoSkills? =
    listOfNotNull(actual, leerCatalogoDescargado(carpeta, limiteBytes)).reduceOrNull { a, b -> if (b.esPosteriorA(a)) b else a }

/** Baja un archivo de la lista; devuelve el resultado que hay que mostrar si falló, o `null` si se bajó. */
private suspend fun bajarParteDeLaLista(
    red: RedSkills, url: String, limiteBytes: Long, destino: File, esParte: Boolean,
): ResultadoCatalogo? = try {
    red.bajarAArchivo(url, limiteBytes, destino)
    null
} catch (_: DescargaDemasiadoGrande) {
    // Una parte más grande que la anotada es de otra versión de la lista.
    ResultadoCatalogo.Invalido(if (esParte) LISTA_A_MEDIAS else catalogoDemasiadoGrande(limiteBytes))
} catch (_: ArchivoNoEncontrado) {
    ResultadoCatalogo.Invalido(if (esParte) LISTA_A_MEDIAS else CATALOGO_NO_ENCONTRADO)
} catch (error: FuenteRedirigida) {
    ResultadoCatalogo.Invalido(error.message.orEmpty())
} catch (error: IOException) {
    if (error.sinConexion()) ResultadoCatalogo.SinConexion
    else ResultadoCatalogo.Invalido("No se pudo descargar el catálogo. Vuelve a intentarlo más tarde.")
}

private sealed interface LecturaParte {
    data class Leida(val parte: ParteSkills) : LecturaParte
    data object Ilegible : LecturaParte
    data object SinMemoria : LecturaParte
}

private fun leerArchivoParte(archivo: File): LecturaParte = try {
    if (!utf8Valido(archivo)) LecturaParte.Ilegible
    else archivo.inputStream().buffered().use { LecturaParte.Leida(CargadorSkills.parteDesdeFlujo(it)) }
} catch (_: IllegalArgumentException) {
    LecturaParte.Ilegible
} catch (_: IOException) {
    LecturaParte.Ilegible
} catch (_: SecurityException) {
    LecturaParte.Ilegible
} catch (_: OutOfMemoryError) {
    LecturaParte.SinMemoria
}

private fun sha256(archivo: File): String {
    val resumen = MessageDigest.getInstance("SHA-256")
    archivo.inputStream().use { entrada ->
        val buffer = ByteArray(8192)
        while (true) {
            val leidos = entrada.read(buffer)
            if (leidos == -1) break
            resumen.update(buffer, 0, leidos)
        }
    }
    return resumen.digest().joinToString("") { "%02x".format(it) }
}

private const val NO_SE_PUDO_GUARDAR = "No se pudo guardar el catálogo. Comprueba que tengas espacio y vuelve a intentarlo."
private const val ANDROID_NO_PERMITIO = "Android no permitió guardar el catálogo. Vuelve a intentarlo."

/** Restos de descargas que se cortaron al cerrarse la app (una descarga en curso los toca a cada momento). */
private fun borrarTemporalesViejos(directorio: File) {
    val limite = System.currentTimeMillis() - TimeUnit.HOURS.toMillis(1)
    directorio.listFiles { archivo ->
        archivo.name.startsWith(PREFIJO_TEMPORAL) && archivo.name.endsWith(SUFIJO_TEMPORAL) && archivo.lastModified() < limite
    }?.forEach { it.delete() }
}

/** Bajo el mismo candado que la descarga: dos pantallas que abren a la vez no leen dos veces miles de skills. */
private fun leerCatalogoDescargado(carpeta: File, limiteBytes: Long = limiteCatalogoBytes()): CatalogoSkills? =
    synchronized(accesoCatalogo) {
        val archivo = File(carpeta, ARCHIVO_CATALOGO).absoluteFile
        val atributos = try {
            Files.readAttributes(archivo.toPath(), BasicFileAttributes::class.java)
        } catch (_: IOException) {
            return null
        } catch (_: SecurityException) {
            return null
        }
        val modificado = atributos.lastModifiedTime().to(TimeUnit.NANOSECONDS)
        val tam = atributos.size()
        catalogoLeido?.takeIf { it.archivo == archivo && it.modificado == modificado && it.tam == tam }?.let { return it.catalogo }
        val lectura = if (tam > limiteBytes) LecturaCatalogo.Ilegible else leerArchivoCatalogo(archivo)
        // Quedarse sin memoria puede ser pasajero: no se recuerda, y la próxima vez se vuelve a intentar.
        if (lectura == LecturaCatalogo.SinMemoria) return null
        val catalogo = (lectura as? LecturaCatalogo.Leido)?.catalogo?.takeIf { problemaCatalogo(it) == null }
        catalogoLeido = CatalogoLeido(archivo, modificado, tam, catalogo)
        catalogo
    }

private sealed interface LecturaCatalogo {
    data class Leido(val catalogo: CatalogoSkills) : LecturaCatalogo
    data object Ilegible : LecturaCatalogo
    data object SinMemoria : LecturaCatalogo
}

private fun leerArchivoCatalogo(archivo: File): LecturaCatalogo = try {
    if (!utf8Valido(archivo)) LecturaCatalogo.Ilegible
    else archivo.inputStream().buffered().use { LecturaCatalogo.Leido(CargadorSkills.desdeFlujo(it)) }
} catch (_: IllegalArgumentException) {
    LecturaCatalogo.Ilegible
} catch (_: IOException) {
    LecturaCatalogo.Ilegible
} catch (_: SecurityException) {
    LecturaCatalogo.Ilegible
} catch (_: OutOfMemoryError) {
    // Último resguardo si el teléfono tiene menos memoria libre de la que calcula limiteCatalogoBytes.
    LecturaCatalogo.SinMemoria
}

/**
 * Como antes de leerlo por flujo (que cambiaría los bytes inválidos por «�» sin avisar): un archivo que no es UTF-8 válido
 * se rechaza. Se recorre por partes, sin juntarlo en memoria.
 */
private fun utf8Valido(archivo: File): Boolean {
    val decodificador = Charsets.UTF_8.newDecoder()
        .onMalformedInput(CodingErrorAction.REPORT)
        .onUnmappableCharacter(CodingErrorAction.REPORT)
    return try {
        InputStreamReader(archivo.inputStream(), decodificador).use { lector ->
            val buffer = CharArray(8192)
            while (lector.read(buffer) != -1) Unit
        }
        true
    } catch (_: CharacterCodingException) {
        false
    }
}

private fun problemaCatalogo(catalogo: CatalogoSkills): String? {
    if (catalogo.formato != 1) return "El formato del catálogo no es compatible con esta versión de la app."
    // Sin tope de cantidad de skills (pedido del usuario, 06/12/2026; hasta la 0.19.2 eran 1000 y en la 0.20.0, 5000).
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

/** Asienta en disco el archivo bajado y lo pone en lugar del anterior en un solo paso; el leído queda como el activo. */
private fun instalarCatalogo(carpeta: File, temporal: File, catalogo: CatalogoSkills) {
    FileChannel.open(temporal.toPath(), StandardOpenOption.WRITE).use { it.force(true) }
    val destino = File(carpeta, ARCHIVO_CATALOGO).absoluteFile
    Files.move(temporal.toPath(), destino.toPath(), ATOMIC_MOVE, REPLACE_EXISTING)
    val atributos = Files.readAttributes(destino.toPath(), BasicFileAttributes::class.java)
    catalogoLeido = CatalogoLeido(destino, atributos.lastModifiedTime().to(TimeUnit.NANOSECONDS), atributos.size(), catalogo)
}
