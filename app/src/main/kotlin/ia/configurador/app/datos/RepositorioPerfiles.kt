package ia.configurador.app.datos

import ia.configurador.motor.Motor
import ia.configurador.motor.modelo.Perfil
import java.io.File
import java.io.IOException
import kotlinx.serialization.SerializationException
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal class PerfilDanado : IOException()
internal data class InventarioPerfiles(val perfiles: List<Perfil>, val danados: List<String>)

class RepositorioPerfiles(private val carpeta: File) {
    private val acceso = Mutex()
    private val revision = MutableStateFlow(0L)
    val cambios = revision.asStateFlow()

    suspend fun listar(): List<Perfil> = inventario().perfiles

    internal suspend fun inventario(): InventarioPerfiles = enDisco {
        val orden = compareByDescending<Pair<Perfil, Long>> { it.first.modificadoEl }
            .thenByDescending { it.second }.thenBy { it.first.nombre }.thenBy { it.first.id }
        val danados = mutableListOf<String>()
        val archivos = carpeta.listFiles() ?: if (Files.notExists(carpeta.toPath())) emptyArray()
        else throw IOException("No se pudo leer la carpeta de configuraciones.")
        val validos = archivos.mapNotNull { archivo ->
            val id = archivo.name.takeIf { archivo.isFile && it.endsWith(EXTENSION) }
                ?.removeSuffix(EXTENSION)?.takeIf(::idValido) ?: return@mapNotNull null
            try {
                abrirArchivo(archivo, id)?.let { it to archivo.lastModified() }
            } catch (_: PerfilDanado) {
                danados.add(id)
                null
            } catch (_: IOException) {
                null
            }
        }.sortedWith(orden).map { it.first }
        InventarioPerfiles(validos, danados.sorted())
    }

    suspend fun obtener(id: String): Perfil? = enDisco { leer(archivo(id), id) }

    internal suspend fun abrir(id: String): Perfil? = enDisco { abrirArchivo(archivo(id), id) }

    internal suspend fun borrarDanado(id: String) = enDisco {
        val archivo = archivo(id)
        try {
            check(abrirArchivo(archivo, id) == null)
        } catch (_: PerfilDanado) {
            if (Files.deleteIfExists(archivo.toPath())) revision.value++
        }
    }

    suspend fun guardar(perfil: Perfil) = enDisco { escribir(perfil) }

    suspend fun borrar(id: String): Perfil? = enDisco {
        val archivo = archivo(id)
        val perfil = leer(archivo, id)
        if (Files.deleteIfExists(archivo.toPath())) revision.value++
        perfil
    }

    suspend fun renombrar(id: String, nombre: String): Perfil? = enDisco {
        val perfil = leer(archivo(id), id) ?: return@enDisco null
        perfil.copy(nombre = nombre, modificadoEl = LocalDate.now().toString()).also(::escribir)
    }

    suspend fun duplicar(id: String): Perfil? = enDisco {
        val original = leer(archivo(id), id) ?: return@enDisco null
        val hoy = LocalDate.now().toString()
        original.copy(
            id = UUID.randomUUID().toString(),
            nombre = "${original.nombre} (copia)",
            creadoEl = hoy,
            modificadoEl = hoy,
        ).also(::escribir)
    }

    suspend fun importar(perfil: Perfil): Perfil = enDisco {
        guardarConIdDisponible(perfil)
    }

    internal suspend fun importarCopia(perfiles: List<PerfilEnCopia>): List<PerfilEnCopia> = enDisco {
        perfiles.filter { entrada ->
            try {
                guardarConIdDisponible(entrada.perfil)
                false
            } catch (_: IOException) {
                true
            } catch (_: SecurityException) {
                true
            }
        }
    }

    private fun guardarConIdDisponible(perfil: Perfil): Perfil {
        // También se conserva un archivo ilegible si ocupa ese identificador.
        val id = perfil.id.takeIf { idValido(it) && !archivo(it).exists() }
            ?: generateSequence { UUID.randomUUID().toString() }.first { !archivo(it).exists() }
        return perfil.copy(id = id).also(::escribir)
    }

    private suspend fun <T> enDisco(operacion: () -> T): T = withContext(Dispatchers.IO) {
        acceso.withLock { operacion() }
    }

    private fun leer(archivo: File, id: String): Perfil? =
        runCatching { abrirArchivo(archivo, id) }.getOrNull()

    private fun abrirArchivo(archivo: File, id: String): Perfil? {
        val texto = try {
            Files.readAllBytes(archivo.toPath()).toString(Charsets.UTF_8)
        } catch (_: java.nio.file.NoSuchFileException) {
            return null
        }
        val perfil = try {
            Motor.perfilDesdeJson(texto)
        } catch (_: SerializationException) {
            throw PerfilDanado()
        } catch (_: IllegalArgumentException) {
            throw PerfilDanado()
        }
        return perfil.takeIf { it.id == id } ?: throw PerfilDanado()
    }

    private fun escribir(perfil: Perfil) {
        val destino = archivo(perfil.id)
        Files.createDirectories(carpeta.toPath())
        val temporal = Files.createTempFile(carpeta.toPath(), "perfil-", ".tmp")
        try {
            Files.write(temporal, Motor.perfilAJson(perfil).toByteArray(Charsets.UTF_8))
            Files.move(temporal, destino.toPath(), ATOMIC_MOVE, REPLACE_EXISTING)
            revision.value++
        } finally {
            Files.deleteIfExists(temporal)
        }
    }

    private fun archivo(id: String): File {
        require(idValido(id)) { "Identificador de perfil inválido." }
        return File(carpeta, "$id$EXTENSION")
    }

    private fun idValido(id: String): Boolean =
        id.isNotBlank() && id !in listOf(".", "..") &&
            id.toByteArray(Charsets.UTF_8).size <= 200 &&
            id.none { it == '/' || it == '\\' || it.isISOControl() }

    private companion object {
        const val EXTENSION = ".configia.json"
    }
}
