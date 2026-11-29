package ia.configurador.motor.importacion

import ia.configurador.motor.generadores.Slug
import ia.configurador.motor.generadores.rutaRelativa
import ia.configurador.motor.modelo.SkillTercero
import ia.configurador.motor.reglas.Aviso
import ia.configurador.motor.reglas.CategoriaAviso
import ia.configurador.motor.reglas.Gravedad
import ia.configurador.motor.reglas.LugarAviso
import ia.configurador.motor.seguridad.ControlSeguridad
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.SequenceInputStream
import java.nio.charset.CharacterCodingException
import java.util.zip.CRC32
import java.util.zip.Inflater
import java.util.zip.InflaterInputStream

data class LecturaSkills(val skills: List<SkillLeida>, val nombresTexto: List<String>, val avisos: List<Aviso>)
data class SkillLeida(val skill: SkillTercero, val archivos: Map<String, ByteArray>)

object LimitesSkills {
    const val TOTAL = 10 * 1024 * 1024
    const val ARCHIVO = 2 * 1024 * 1024
    const val ARCHIVOS = 300
    const val ENTRADAS = 2_000
    const val SKILLS = 20
    // Un ZIP válido puede ocupar más que lo descomprimido por sus encabezados y comentarios.
    const val ZIP = 16 * 1024 * 1024

    fun exceso(cantidad: Int, bytes: Long): String? = when {
        cantidad > ARCHIVOS -> "Se admiten hasta 300 archivos."
        bytes > TOTAL -> "Se admiten hasta 10 MB descomprimidos en total."
        else -> null
    }
}

internal val ubicacionSkills = LugarAviso.Opcion("terceros.lista")
private val extensionesTexto = setOf("md", "txt", "json", "yaml", "yml")
private val extensionesScript = setOf("sh", "bash", "zsh", "ps1", "bat", "cmd", "py", "js", "mjs", "ts", "rb", "pl", "exe", "com", "msi")
private val reservadosWindows = setOf("con", "prn", "aux", "nul", "conin$", "conout$") +
    (1..9).flatMap { listOf("com$it", "lpt$it") } + "¹²³".flatMap { listOf("com$it", "lpt$it") }

fun rutaSkill(ruta: String): String? = ruta.replace('\\', '/').takeIf { normalizada ->
    rutaRelativa(normalizada) && normalizada.split('/').none {
        it.endsWith(' ') || it.endsWith('.') || it.substringBefore('.').trimEnd().lowercase() in reservadosWindows
    }
}

fun rutasSkillCompatibles(rutas: Set<String>): Boolean {
    if (rutas.any { rutaSkill(it) != it }) return false
    val archivos = rutas.mapTo(mutableSetOf()) { it.lowercase() }
    return archivos.size == rutas.size && archivos.none { ruta ->
        generateSequence(ruta.carpeta()) { it.carpeta().takeIf(String::isNotEmpty) }.any { it in archivos }
    }
}

fun nombreSkillValido(nombre: String): Boolean =
    nombre.length in 1..64 && nombre.first() != '_' && nombre.last() != '_' &&
        nombre.all { it in 'a'..'z' || it in '0'..'9' || it == '_' } && rutaSkill(nombre) == nombre

fun nombreSkillDisponible(base: String, ocupados: Set<String>, separador: String = "_"): String =
    if (base !in ocupados && nombreSkillValido(base)) base
    else generateSequence(2) { it + 1 }.map { "${base.take(40).trimEnd('_')}$separador$it" }.first { it !in ocupados }

internal fun textoUtf8(bytes: ByteArray): String? = try {
    bytes.decodeToString(throwOnInvalidSequence = true)
} catch (_: CharacterCodingException) {
    null
}

internal fun avisoArchivoSkill(titulo: String, quePaso: String, motivo: String, categoria: CategoriaAviso = CategoriaAviso.ARCHIVO) =
    Aviso(Gravedad.ADVERTENCIA, categoria, titulo, quePaso, motivo,
        "Corrige el archivo o elige una copia y vuelve a subirla.", ubicacionSkills)

internal fun revisarArchivosSkill(nombre: String, archivos: Map<String, ByteArray>): Aviso? {
    for ((ruta, bytes) in archivos) {
        if (ruta.extension() !in extensionesTexto) continue
        val texto = textoUtf8(bytes) ?: return avisoArchivoSkill("Se omitió la skill «$nombre»",
            "No se pudo leer «$ruta».", "El archivo de texto debe estar codificado en UTF-8.")
        avisoTextoSkill(nombre, ruta, texto)?.let { return it }
    }
    return null
}

internal fun avisoTextoSkill(nombre: String, ruta: String, texto: String): Aviso? =
    ControlSeguridad.revisar(texto).firstOrNull()?.let {
        Aviso(Gravedad.ADVERTENCIA, CategoriaAviso.SEGURIDAD, "Se omitió la skill «$nombre»",
            "En «$ruta» se detectó «${it.fragmento}».", it.motivo,
            "Corrige el texto marcado y vuelve a subir la skill.", ubicacionSkills)
    }

internal object LectorSkills {
    fun leer(nombreArchivo: String, bytes: ByteArray): LecturaSkills {
        val origen = nombreArchivo.replace('\\', '/').substringAfterLast('/').filterNot(Char::isISOControl)
        val extension = origen.extension()
        val avisos = mutableListOf<Aviso>()
        return try {
            when (extension) {
                "zip" -> {
                    if (bytes.size > LimitesSkills.ZIP) throw Limite("El ZIP supera el tamaño de carga de 16 MB.")
                    leerZip(origen, bytes, avisos)
                }
                "md", "txt" -> {
                    if (bytes.size > LimitesSkills.ARCHIVO) throw Limite("Se admiten hasta 2 MB por archivo.")
                    if (extension == "md") {
                        leerCandidatas(origen, listOf(Candidata(origen.sinExtension(), mapOf("SKILL.md" to bytes))), avisos)
                    } else {
                        val texto = textoUtf8(bytes) ?: throw IOException()
                        LecturaSkills(emptyList(), texto.removePrefix("\uFEFF").lineSequence()
                            .map(String::trim).filter(String::isNotEmpty).toList(), avisos)
                    }
                }
                else -> LecturaSkills(emptyList(), emptyList(), listOf(avisoArchivoSkill(
                    "Formato de skills incompatible", "No se pudo importar «$origen».", "Elige un archivo .zip, .md o .txt.",
                )))
            }
        } catch (limite: Limite) {
            avisos.add(avisoArchivoSkill("Límite de skills superado", "No se importó «$origen».",
                limite.message.orEmpty(), CategoriaAviso.LIMITE))
            LecturaSkills(emptyList(), emptyList(), avisos)
        } catch (_: IOException) {
            avisos.add(avisoArchivoSkill("No se pudo leer «$origen»", "El archivo quedó sin importar.",
                if (extension == "zip") "El ZIP está incompleto o dañado." else "El texto debe estar codificado en UTF-8."))
            LecturaSkills(emptyList(), emptyList(), avisos)
        } catch (_: IllegalArgumentException) {
            avisos.add(avisoArchivoSkill("No se pudo leer «$origen»", "El archivo quedó sin importar.",
                "El ZIP contiene entradas que no se pueden leer."))
            LecturaSkills(emptyList(), emptyList(), avisos)
        }
    }

    private fun leerZip(origen: String, bytes: ByteArray, avisos: MutableList<Aviso>): LecturaSkills {
        val entradas = DirectorioZip(bytes)
        val archivos = linkedMapOf<String, ByteArray>()
        val ejecutables = mutableSetOf<String>()
        val rutas = mutableSetOf<String>()
        var cantidad = 0
        var total = 0
        val buffer = ByteArray(8192)
        for (entrada in entradas.archivos) {
            val original = entrada.nombre.replace('\\', '/')
            val directorio = original.endsWith('/')
            val ruta = rutaSkill(if (directorio) original.dropLast(1) else original)
            if (!directorio && ++cantidad > LimitesSkills.ARCHIVOS) throw Limite("Se admiten hasta 300 archivos.")
            val guardar = when {
                ruta == null -> {
                    avisos.add(avisoArchivoSkill("Ruta inválida en el ZIP", "Se omitió «${entrada.nombre}».",
                        "Usa rutas relativas dentro del ZIP, sin segmentos «..»."))
                    false
                }
                directorio || ruta.split('/').any { it.equals("__MACOSX", true) || it.equals(".DS_Store", true) } -> false
                !rutas.add(ruta.lowercase()) -> throw IOException("Ruta repetida")
                else -> true
            }
            val salida = if (guardar) ByteArrayOutputStream() else null
            val crc = CRC32()
            var tamano = 0
            entradas.leer(entrada) { flujo ->
                while (true) {
                    val leidos = flujo.read(buffer)
                    if (leidos == -1) break
                    tamano += leidos
                    total += leidos
                    if (tamano > LimitesSkills.ARCHIVO) throw Limite("«$original» supera los 2 MB por archivo.")
                    if (total > LimitesSkills.TOTAL) throw Limite("Se admiten hasta 10 MB descomprimidos en total.")
                    crc.update(buffer, 0, leidos)
                    salida?.write(buffer, 0, leidos)
                }
            }
            if (tamano != entrada.tamano || crc.value.toInt() != entrada.crc) throw IOException("Entrada dañada")
            if (ruta != null && salida != null) {
                archivos[ruta] = salida.toByteArray()
                if (entrada.ejecutable) ejecutables.add(ruta)
            }
        }
        if (!rutasSkillCompatibles(archivos.keys)) throw IOException("Rutas incompatibles")
        val marcadores = archivos.keys.filter { it.substringAfterLast('/').equals("SKILL.md", true) }
        if (marcadores.any { it.count { caracter -> caracter == '/' } > 4 }) {
            avisos.add(avisoArchivoSkill("Carpeta de skill demasiado profunda",
                "Se omitieron las skills con SKILL.md a más de cuatro niveles.",
                "El ZIP admite carpetas de skills de hasta cuatro niveles.", CategoriaAviso.LIMITE))
        }
        val carpetas = marcadores.associateBy { it.carpeta() }
        val candidatas = if (marcadores.isEmpty()) {
            archivos.filterKeys { it.extension() == "md" }.map { (ruta, contenido) ->
                Candidata(ruta.substringAfterLast('/').sinExtension(), mapOf("SKILL.md" to contenido),
                    if (ruta in ejecutables) setOf("SKILL.md") else emptySet())
            }
        } else {
            val porCarpeta = archivos.entries.groupBy { (ruta, _) ->
                generateSequence(ruta.carpeta()) { carpeta -> carpeta.takeIf(String::isNotEmpty)?.carpeta() }
                    .firstOrNull { it in carpetas }
            }
            carpetas.filterValues { it.count { caracter -> caracter == '/' } <= 4 }.map { (carpeta, marcador) ->
                val prefijo = if (carpeta.isEmpty()) "" else "$carpeta/"
                val miembros = porCarpeta.getValue(carpeta)
                Candidata(carpeta.substringAfterLast('/').ifBlank { origen.sinExtension() },
                    miembros.associate { (ruta, contenido) ->
                        (if (ruta == marcador) "SKILL.md" else ruta.removePrefix(prefijo)) to contenido
                    },
                    miembros.filter { it.key in ejecutables }.map { if (it.key == marcador) "SKILL.md" else it.key.removePrefix(prefijo) }.toSet(),
                )
            }
        }
        if (candidatas.isEmpty() && avisos.isEmpty()) {
            avisos.add(avisoArchivoSkill("No se encontraron skills", "«$origen» quedó sin importar.",
                "Incluye un SKILL.md por carpeta de skill o agrega archivos .md al ZIP."))
        }
        return leerCandidatas(origen, candidatas, avisos)
    }

    private fun leerCandidatas(origen: String, candidatas: List<Candidata>, avisos: MutableList<Aviso>): LecturaSkills {
        val ocupados = mutableSetOf<String>()
        val skills = mutableListOf<SkillLeida>()
        for (candidata in candidatas) {
            if (skills.size == LimitesSkills.SKILLS) {
                avisos.add(avisoArchivoSkill("Límite de skills superado", "Quedaron skills fuera de «$origen».",
                    "Se admiten hasta 20 skills por ZIP.", CategoriaAviso.LIMITE))
                break
            }
            val (base, archivos, ejecutables) = candidata
            val metadatos = textoUtf8(archivos.getValue("SKILL.md"))?.let(::metadatosGuia).orEmpty()
            val nombre = nombreSkillDisponible(Slug.de(metadatos["name"] ?: base), ocupados)
            val descripcion = metadatos["description"].orEmpty()
            val aviso = revisarArchivosSkill(nombre, archivos) ?: avisoTextoSkill(nombre, "SKILL.md", descripcion)
            if (aviso != null) {
                avisos.add(aviso)
                continue
            }
            val scripts = contarScriptsSkill(archivos, ejecutables)
            if (scripts > 0) avisos.add(avisoScriptsSkill(nombre, scripts))
            ocupados.add(nombre)
            skills.add(SkillLeida(SkillTercero(nombre, descripcion, origen, archivos.keys.toList(), traeScripts = scripts > 0), archivos))
        }
        return LecturaSkills(skills, emptyList(), avisos)
    }

    private data class Candidata(val base: String, val archivos: Map<String, ByteArray>, val ejecutables: Set<String> = emptySet())
}

private fun String.carpeta() = substringBeforeLast('/', "")
private fun String.extension() = substringAfterLast('.', "").lowercase()
private fun String.sinExtension() = substringBeforeLast('.')

internal fun contarScriptsSkill(archivos: Map<String, ByteArray>, ejecutables: Set<String> = emptySet()): Int =
    archivos.count { (ruta, contenido) ->
        ruta in ejecutables || ruta.extension() in extensionesScript || esEjecutable(contenido) ||
            ruta.split('/').dropLast(1).any { it.equals("hooks", true) }
    }

internal fun avisoScriptsSkill(nombre: String, scripts: Int): Aviso {
    val detalle = if (scripts > 0) "$scripts scripts o hooks" else "scripts o hooks"
    return Aviso(
        Gravedad.INFORMACION, CategoriaAviso.ARCHIVO, "\"$nombre\" trae $detalle: revísalos antes de activarla",
        "La skill incluye archivos que pueden ejecutarse.", "Su contenido puede realizar acciones en el proyecto.",
        "Lee los scripts y hooks antes de activar la skill.", ubicacionSkills,
    )
}

private fun esEjecutable(bytes: ByteArray): Boolean {
    if (bytes.size < 2) return false
    if (bytes[0] == '#'.code.toByte() && bytes[1] == '!'.code.toByte()) return true
    if (bytes[0] == 'M'.code.toByte() && bytes[1] == 'Z'.code.toByte()) return true
    if (bytes.size < 4) return false
    val firma = (0..3).fold(0) { valor, i -> (valor shl 8) or (bytes[i].toInt() and 255) }
    return firma.toUInt() in setOf(0x7f454c46u, 0xfeedfaceu, 0xfeedfacfu, 0xcefaedfeu, 0xcffaedfeu)
}

// Se leen los nombres y modos Unix del directorio central. Las rutas se validan antes de conservar los datos.
private class DirectorioZip(private val bytes: ByteArray) {
    private fun u16(i: Int) = (bytes[i].toInt() and 255) or ((bytes[i + 1].toInt() and 255) shl 8)
    private fun u32(i: Int) = u16(i) or (u16(i + 2) shl 16)

    private val fin = (bytes.size - 22 downTo (bytes.size - 22 - 65535).coerceAtLeast(0)).firstOrNull {
        u32(it) == 0x06054b50 && it + 22 + u16(it + 20) == bytes.size
    } ?: throw IOException("Falta el directorio central")
    private val inicio = u32(fin + 16)
    val archivos: List<Entrada> = buildList {
        val cantidad = u16(fin + 10)
        if (cantidad > LimitesSkills.ENTRADAS) throw Limite("El ZIP admite hasta 2.000 entradas.")
        if (u32(fin + 4) != 0 || u16(fin + 8) != cantidad || inicio !in 0..fin ||
            u32(fin + 12) != fin - inicio) throw IOException("Directorio central inválido")
        var indice = inicio
        repeat(cantidad) {
            if (indice > fin - 46 || u32(indice) != 0x02014b50) throw IOException("Directorio central inválido")
            val largoNombre = u16(indice + 28)
            val siguiente = indice + 46 + largoNombre + u16(indice + 30) + u16(indice + 32)
            if (siguiente > fin) throw IOException("Falta una entrada")
            val nombre = bytes.decodeToString(indice + 46, indice + 46 + largoNombre, throwOnInvalidSequence = true)
            val sistema = bytes[indice + 5].toInt()
            val modo = u16(indice + 40)
            val metodo = u16(indice + 10)
            val tamano = u32(indice + 24)
            val comprimido = u32(indice + 20)
            val cabecera = u32(indice + 42)
            if (tamano < 0 || tamano > LimitesSkills.ARCHIVO) throw Limite("«$nombre» supera los 2 MB por archivo.")
            if (u16(indice + 8) and 1 != 0 || metodo !in setOf(0, 8) || comprimido < 0 ||
                cabecera !in 0..inicio - 30 || u32(cabecera) != 0x04034b50 || u16(cabecera + 8) != metodo) {
                throw IOException("Entrada incompatible")
            }
            val datos = cabecera + 30 + u16(cabecera + 26) + u16(cabecera + 28)
            if (datos > inicio || comprimido > inicio - datos) throw IOException("Entrada incompleta")
            add(Entrada(nombre, tamano, u32(indice + 16), sistema in setOf(3, 19) && modo and 0x49 != 0,
                datos, comprimido, metodo))
            indice = siguiente
        }
        if (indice != fin) throw IOException("Directorio central incompleto")
    }

    fun leer(entrada: Entrada, recibir: (InputStream) -> Unit) {
        val flujo = ByteArrayInputStream(bytes, entrada.datos, entrada.comprimido)
        if (entrada.metodo == 0) {
            recibir(flujo)
        } else {
            val inflater = Inflater(true)
            try {
                val datos = SequenceInputStream(flujo, byteArrayOf(0).inputStream())
                InflaterInputStream(datos, inflater).use(recibir)
            } finally {
                inflater.end()
            }
        }
    }

    data class Entrada(val nombre: String, val tamano: Int, val crc: Int, val ejecutable: Boolean,
        val datos: Int, val comprimido: Int, val metodo: Int)
}

private class Limite(motivo: String) : IOException(motivo)
