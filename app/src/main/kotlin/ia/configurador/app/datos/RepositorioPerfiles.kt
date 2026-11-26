package ia.configurador.app.datos

import ia.configurador.motor.Motor
import ia.configurador.motor.modelo.Perfil
import java.io.File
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

class RepositorioPerfiles(private val carpeta: File) {
    private val acceso = Mutex()
    private val revision = MutableStateFlow(0L)
    val cambios = revision.asStateFlow()

    suspend fun listar(): List<Perfil> = enDisco {
        val orden = compareByDescending<Pair<Perfil, Long>> { it.first.modificadoEl }
            .thenByDescending { it.second }.thenBy { it.first.nombre }.thenBy { it.first.id }
        carpeta.listFiles().orEmpty().mapNotNull { archivo ->
            val id = archivo.name.takeIf { archivo.isFile && it.endsWith(EXTENSION) }
                ?.removeSuffix(EXTENSION) ?: return@mapNotNull null
            leer(archivo, id)?.let { it to archivo.lastModified() }
        }.sortedWith(orden).map { it.first }
    }

    suspend fun obtener(id: String): Perfil? = enDisco { leer(archivo(id), id) }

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
        // También se conserva un archivo ilegible si ocupa ese identificador.
        val id = perfil.id.takeIf { idValido(it) && !archivo(it).exists() }
            ?: UUID.randomUUID().toString()
        perfil.copy(id = id).also(::escribir)
    }

    private suspend fun <T> enDisco(operacion: () -> T): T = withContext(Dispatchers.IO) {
        acceso.withLock { operacion() }
    }

    private fun leer(archivo: File, id: String): Perfil? =
        runCatching { Motor.perfilDesdeJson(archivo.readText()) }.getOrNull()?.takeIf { it.id == id }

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
