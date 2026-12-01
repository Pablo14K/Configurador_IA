package ia.configurador.app.datos

import ia.configurador.motor.Motor
import ia.configurador.motor.importacion.LimitesSkills
import ia.configurador.motor.importacion.SkillLeida
import ia.configurador.motor.modelo.Perfil
import ia.configurador.motor.modelo.SkillCatalogada
import ia.configurador.motor.seguridad.ControlSeguridad
import java.io.File
import java.io.IOException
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
import kotlinx.serialization.SerializationException

internal class PerfilDanado : IOException()
internal data class InventarioPerfiles(val perfiles: List<Perfil>, val danados: List<String>)

class RepositorioPerfiles(
    private val carpeta: File,
    carpetaTerceros: File = File(carpeta, "terceros"),
) {
    private val terceros = ArchivosTerceros(carpetaTerceros)
    private val acceso = Mutex()
    private val revision = MutableStateFlow(0L)
    val cambios = revision.asStateFlow()

    suspend fun listar(): List<Perfil> = inventario().perfiles

    internal suspend fun inventario(): InventarioPerfiles = enDisco(::leerInventario)

    private fun leerInventario(): InventarioPerfiles {
        val orden = compareByDescending<Pair<Perfil, Long>> { it.first.modificadoEl }
            .thenByDescending { it.second }.thenBy { it.first.nombre }.thenBy { it.first.id }
        val danados = mutableListOf<String>()
        val archivos = carpeta.listFiles() ?: if (Files.notExists(carpeta.toPath())) emptyArray()
        else throw IOException("No se pudo leer la carpeta de configuraciones.")
        val validos = archivos.mapNotNull { archivo ->
            val id = archivo.name.takeIf { archivo.isFile && it.endsWith(EXTENSION) }
                ?.removeSuffix(EXTENSION)?.takeIf(::idPerfilValido) ?: return@mapNotNull null
            try {
                abrirArchivo(archivo, id)?.let { it to archivo.lastModified() }
            } catch (_: PerfilDanado) {
                danados.add(id)
                null
            } catch (_: IOException) {
                null
            }
        }.sortedWith(orden).map { it.first }
        return InventarioPerfiles(validos, danados.sorted())
    }

    suspend fun obtener(id: String): Perfil? = enDisco { leer(archivo(id), id) }

    internal suspend fun abrir(id: String): Perfil? = enDisco { abrirArchivo(archivo(id), id) }

    internal suspend fun borrarDanado(id: String) = enDisco {
        val archivo = archivo(id)
        try {
            check(abrirArchivo(archivo, id) == null)
        } catch (_: PerfilDanado) {
            if (Files.deleteIfExists(archivo.toPath())) {
                revision.value++
                terceros.borrarPerfil(id)
            }
        }
    }

    suspend fun guardar(perfil: Perfil) = guardar(perfil, emptyMap())

    internal suspend fun guardar(perfil: Perfil, adjuntos: AdjuntosTerceros) = enDisco {
        val anterior = abrirArchivo(archivo(perfil.id), perfil.id)
        val nombresAnteriores = anterior?.skillsTerceros.orEmpty().map { it.nombre }.toSet()
        val nuevos = adjuntos.filterKeys { it !in nombresAnteriores }
        escribirConAdjuntos(perfil, nuevos)
        val conservados = perfil.skillsTerceros.map { it.nombre }.toSet()
        terceros.limpiar(perfil.id, conservados)
    }

    internal suspend fun agregarSkillCatalogo(id: String, catalogada: SkillCatalogada, leida: SkillLeida): String = enDisco {
        val perfil = abrirArchivo(archivo(id), id) ?: return@enDisco "La configuración ya no está disponible. Elige otra de Guardadas."
        if (catalogada.estaAgregada(perfil)) return@enDisco "La skill ya está agregada a «${perfil.nombre}»."
        if (perfil.skillsTerceros.size >= LimitesSkills.SKILLS)
            throw ImportacionInvalida("El perfil admite hasta 20 skills.")
        val ocupados = perfil.skillsTerceros.mapTo(mutableSetOf()) { it.nombre }
        val nombre = nombreSkillCatalogoDisponible(leida.skill.nombre, ocupados)
        val nuevos = mapOf(nombre to leida.archivos)
        validarLimitesSkills(terceros.leer(perfil) + nuevos)
        escribirConAdjuntos(perfil.copy(
            skillsTerceros = perfil.skillsTerceros + leida.skill.copy(nombre = nombre),
            modificadoEl = LocalDate.now().toString(),
        ), nuevos)
        "Se agregó «${catalogada.titulo}» a «${perfil.nombre}»."
    }

    internal suspend fun leerTerceros(perfil: Perfil): AdjuntosTerceros = enDisco { terceros.leer(perfil) }

    internal suspend fun archivosParaCopia() = enDisco {
        val inventario = leerInventario()
        archivosCopia(inventario.perfiles, terceros::leer) to inventario.danados.size
    }

    suspend fun borrar(id: String): Perfil? = borrarConAdjuntos(id)?.perfil

    internal suspend fun borrarConAdjuntos(id: String): ArchivoImportado.Configuracion? = enDisco {
        val archivo = archivo(id)
        val perfil = leer(archivo, id) ?: return@enDisco null
        val adjuntos = terceros.leer(perfil)
        if (!Files.deleteIfExists(archivo.toPath())) return@enDisco null
        revision.value++
        terceros.borrarPerfil(id)
        ArchivoImportado.Configuracion(perfil, adjuntos)
    }

    suspend fun renombrar(id: String, nombre: String): Perfil? = enDisco {
        val perfil = leer(archivo(id), id) ?: return@enDisco null
        perfil.copy(nombre = nombre, modificadoEl = LocalDate.now().toString()).also(::escribir)
    }

    suspend fun duplicar(id: String): Perfil? = enDisco {
        val original = leer(archivo(id), id) ?: return@enDisco null
        val hoy = LocalDate.now().toString()
        val duplicado = original.copy(
            id = UUID.randomUUID().toString(),
            nombre = "${original.nombre} (copia)",
            creadoEl = hoy,
            modificadoEl = hoy,
        )
        terceros.copiar(original, duplicado.id)
        try {
            escribir(duplicado)
        } catch (error: Exception) {
            terceros.borrarPerfil(duplicado.id)
            throw error
        }
        duplicado
    }

    suspend fun importar(perfil: Perfil): Perfil = importar(perfil, emptyMap())

    internal suspend fun importar(perfil: Perfil, adjuntos: AdjuntosTerceros): Perfil = enDisco {
        guardarConIdDisponible(perfil, adjuntos)
    }

    internal suspend fun importarCopia(perfiles: List<PerfilEnCopia>): List<PerfilEnCopia> = enDisco {
        perfiles.filter { entrada ->
            try {
                guardarConIdDisponible(entrada.perfil, entrada.adjuntos)
                false
            } catch (_: IOException) {
                true
            } catch (_: SecurityException) {
                true
            }
        }
    }

    private fun guardarConIdDisponible(perfil: Perfil, adjuntos: AdjuntosTerceros): Perfil {
        // También se conserva un archivo ilegible si ocupa ese identificador.
        val id = perfil.id.takeIf { idPerfilValido(it) && !archivo(it).exists() }
            ?: generateSequence { UUID.randomUUID().toString() }.first { !archivo(it).exists() }
        // El flujo de archivos permite importar con el nombre original tras confirmar los avisos.
        val nombre = perfil.nombre.takeIf { ControlSeguridad.revisar(it).isEmpty() } ?: "Configuración"
        return perfil.copy(id = id, nombre = nombre).also { escribirConAdjuntos(it, adjuntos) }
    }

    private fun escribirConAdjuntos(perfil: Perfil, adjuntos: AdjuntosTerceros) {
        val escritos = mutableListOf<String>()
        try {
            validarLimitesSkills(adjuntos)
            for ((nombre, archivos) in adjuntos) {
                // Puede quedar una carpeta sin metadata si se interrumpió un guardado anterior.
                terceros.borrar(perfil.id, nombre)
                terceros.guardar(perfil.id, nombre, archivos)
                escritos.add(nombre)
            }
            escribir(perfil)
        } catch (error: Exception) {
            escritos.forEach { terceros.borrar(perfil.id, it) }
            throw error
        }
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
        require(idPerfilValido(id)) { "Identificador de perfil inválido." }
        return File(carpeta, "$id$EXTENSION")
    }

    private companion object {
        const val EXTENSION = ".configia.json"
    }
}
