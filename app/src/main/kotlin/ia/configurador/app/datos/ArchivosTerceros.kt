package ia.configurador.app.datos

import ia.configurador.motor.importacion.LimitesSkills
import ia.configurador.motor.importacion.nombreSkillValido
import ia.configurador.motor.importacion.rutaSkill
import ia.configurador.motor.importacion.rutasSkillCompatibles
import ia.configurador.motor.modelo.Perfil
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.LinkOption.NOFOLLOW_LINKS
import java.nio.file.Path
import java.nio.file.StandardCopyOption.ATOMIC_MOVE

internal typealias AdjuntosTerceros = Map<String, Map<String, ByteArray>>

internal class ArchivosTerceros(carpeta: File) {
    private val raiz = carpeta.toPath().toAbsolutePath().normalize()

    fun guardar(perfilId: String, nombre: String, archivos: Map<String, ByteArray>) {
        val perfil = carpetaPerfil(perfilId)
        val destino = carpetaSkill(perfilId, nombre)
        require(rutasSkillCompatibles(archivos.keys)) { "La skill contiene una ruta inválida." }
        validarLimitesSkills(mapOf(nombre to archivos))
        if (Files.exists(destino, NOFOLLOW_LINKS)) throw IOException("Ya existe esa carpeta de la skill.")
        Files.createDirectories(perfil)
        val temporal = Files.createTempDirectory(perfil, ".skill-")
        try {
            for ((ruta, bytes) in archivos) {
                val archivo = resolverRuta(temporal, ruta)
                Files.createDirectories(archivo.parent)
                Files.write(archivo, bytes)
            }
            Files.move(temporal, destino, ATOMIC_MOVE)
        } finally {
            borrarArbol(temporal)
        }
    }

    fun leer(perfil: Perfil): AdjuntosTerceros = buildMap {
        var cantidad = 0
        var total = 0L
        for (skill in perfil.skillsTerceros.distinctBy { it.nombre }) {
            if (!nombreSkillValido(skill.nombre)) continue
            val carpeta = carpetaSkill(perfil.id, skill.nombre)
            val archivos = linkedMapOf<String, ByteArray>()
            for (ruta in skill.archivos.distinct()) {
                if (rutaSkill(ruta) != ruta) continue
                val archivo = resolverRuta(carpeta, ruta)
                if (!Files.isRegularFile(archivo, NOFOLLOW_LINKS)) continue
                val datos = Files.newInputStream(archivo, NOFOLLOW_LINKS).use {
                    it.readHasta(LimitesSkills.ARCHIVO)
                } ?: throw IOException("Se admiten hasta 2 MB por archivo de skill.")
                total += datos.size
                LimitesSkills.exceso(++cantidad, total)?.let { throw IOException(it) }
                archivos[ruta] = datos
            }
            if (archivos.isNotEmpty()) {
                if (size >= LimitesSkills.SKILLS) throw IOException("Se admiten hasta 20 skills.")
                put(skill.nombre, archivos)
            }
        }
    }

    fun borrar(perfilId: String, nombre: String) = borrarArbol(carpetaSkill(perfilId, nombre))

    fun borrarPerfil(perfilId: String) = borrarArbol(carpetaPerfil(perfilId))

    fun limpiar(perfilId: String, conservar: Set<String>) {
        val perfil = carpetaPerfil(perfilId)
        if (!Files.isDirectory(perfil, NOFOLLOW_LINKS)) return
        Files.newDirectoryStream(perfil).use { carpetas ->
            for (carpeta in carpetas) {
                if (carpeta.fileName.toString() !in conservar) borrarArbol(carpeta)
            }
        }
    }

    fun copiar(origen: Perfil, destinoId: String) {
        val adjuntos = leer(origen)
        val escritos = mutableListOf<String>()
        try {
            for ((nombre, archivos) in adjuntos) {
                guardar(destinoId, nombre, archivos)
                escritos.add(nombre)
            }
        } catch (error: Exception) {
            escritos.forEach { borrar(destinoId, it) }
            throw error
        }
    }

    private fun carpetaPerfil(id: String): Path {
        require(idPerfilValido(id)) { "Identificador de perfil inválido." }
        comprobarEnlace(raiz)
        return raiz.resolve(id).also(::comprobarEnlace)
    }

    private fun carpetaSkill(id: String, nombre: String): Path {
        require(nombreSkillValido(nombre)) { "Nombre de skill inválido." }
        return carpetaPerfil(id).resolve(nombre).also(::comprobarEnlace)
    }

    private fun resolverRuta(base: Path, ruta: String): Path =
        ruta.split('/').fold(base) { carpeta, segmento -> carpeta.resolve(segmento).also(::comprobarEnlace) }

    private fun comprobarEnlace(ruta: Path) {
        if (Files.isSymbolicLink(ruta)) throw IOException("La carpeta de skills contiene un enlace simbólico.")
    }

    private fun borrarArbol(ruta: Path) {
        if (!Files.exists(ruta, NOFOLLOW_LINKS)) return
        Files.walk(ruta).use { arbol -> arbol.sorted(Comparator.reverseOrder()).forEach(Files::delete) }
    }
}

internal fun idPerfilValido(id: String): Boolean =
    id.isNotBlank() && id !in listOf(".", "..") &&
        id.toByteArray(Charsets.UTF_8).size <= 200 && id.none { it == '/' || it == '\\' || it.isISOControl() }

internal fun validarLimitesSkills(adjuntos: AdjuntosTerceros) {
    val archivos = adjuntos.values.flatMap { it.values }
    val motivo = LimitesSkills.exceso(archivos.size, archivos.sumOf { it.size.toLong() })
        ?: "Se admiten hasta 2 MB por archivo de skill.".takeIf { archivos.any { it.size > LimitesSkills.ARCHIVO } }
        ?: "Se admiten hasta 20 skills.".takeIf { adjuntos.size > LimitesSkills.SKILLS }
    if (motivo != null) throw ImportacionInvalida(motivo)
}
