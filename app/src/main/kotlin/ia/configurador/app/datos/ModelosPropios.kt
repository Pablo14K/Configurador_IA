package ia.configurador.app.datos

import ia.configurador.motor.catalogo.ModelosPropios
import ia.configurador.motor.catalogo.validar
import ia.configurador.motor.modelo.Modelo
import java.io.File
import java.nio.file.Files
import java.nio.file.NoSuchFileException
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
internal data class ModeloPropio(val modelo: Modelo, val verificadoEl: String)

internal data class GrupoModelos(val id: String, val esHerramienta: Boolean)

@Serializable
internal data class DatosModelosPropios(
    val herramientas: Map<String, List<ModeloPropio>> = emptyMap(),
    val ias: Map<String, List<ModeloPropio>> = emptyMap(),
) {
    fun modelos() = ModelosPropios(
        herramientas.mapValues { (_, modelos) -> modelos.map { it.modelo } },
        ias.mapValues { (_, modelos) -> modelos.map { it.modelo } },
    )

    fun de(grupo: GrupoModelos) = (if (grupo.esHerramienta) herramientas else ias)[grupo.id].orEmpty()

    fun con(grupo: GrupoModelos, lista: List<ModeloPropio>): DatosModelosPropios {
        val grupos = if (grupo.esHerramienta) herramientas else ias
        val nuevos = if (lista.isEmpty()) grupos - grupo.id else grupos + (grupo.id to lista)
        return if (grupo.esHerramienta) copy(herramientas = nuevos) else copy(ias = nuevos)
    }
}

internal class RepositorioModelosPropios(private val carpeta: File) {
    private val archivo = File(carpeta, "modelos-propios.json").toPath()
    private val acceso = Mutex()
    private val mutable = MutableStateFlow<Result<DatosModelosPropios>?>(null)
    val estado = mutable.asStateFlow()

    suspend fun cargar() = enDisco {
        mutable.value = try {
            Result.success(leer())
        } catch (cancelacion: CancellationException) {
            throw cancelacion
        } catch (error: Exception) {
            Result.failure(error)
        }
    }

    suspend fun actualizar(cambio: (DatosModelosPropios) -> DatosModelosPropios) = enDisco {
        val anteriores = mutable.value?.getOrThrow() ?: leer()
        val nuevos = cambio(anteriores)
        val errores = validar(nuevos.modelos())
        if (errores.isNotEmpty()) throw ModeloPropioInvalido(errores.joinToString("\n"))
        if (nuevos != anteriores) {
            Files.createDirectories(carpeta.toPath())
            val temporal = Files.createTempFile(carpeta.toPath(), "modelos-", ".tmp")
            try {
                Files.write(temporal, json.encodeToString(nuevos).toByteArray(Charsets.UTF_8))
                Files.move(temporal, archivo, ATOMIC_MOVE, REPLACE_EXISTING)
            } finally {
                Files.deleteIfExists(temporal)
            }
        }
        mutable.value = Result.success(nuevos)
    }

    private fun leer(): DatosModelosPropios {
        val texto = try {
            Files.readAllBytes(archivo).toString(Charsets.UTF_8)
        } catch (_: NoSuchFileException) {
            return DatosModelosPropios()
        }
        val datos = json.decodeFromString<DatosModelosPropios>(texto)
        require(validar(datos.modelos()).isEmpty())
        return datos
    }

    private suspend fun <T> enDisco(operacion: () -> T): T = withContext(Dispatchers.IO) {
        acceso.withLock { operacion() }
    }

    private companion object {
        val json = Json { prettyPrint = true }
    }
}

internal class ModeloPropioInvalido(mensaje: String) : IllegalArgumentException(mensaje)
