package ia.configurador.motor.catalogo

import ia.configurador.motor.generadores.Slug
import ia.configurador.motor.generadores.rutaRelativa
import ia.configurador.motor.importacion.FuenteSkill
import ia.configurador.motor.importacion.LimitesSkills
import ia.configurador.motor.importacion.nombreSkillValido
import ia.configurador.motor.importacion.rutaSkill
import ia.configurador.motor.importacion.rutasSkillCompatibles
import ia.configurador.motor.jsonMotor
import ia.configurador.motor.modelo.CatalogoSkills
import ia.configurador.motor.modelo.ParteSkills
import ia.configurador.motor.modelo.SkillCatalogada
import java.io.InputStream
import java.io.OutputStream
import java.net.URI
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromStream
import kotlinx.serialization.json.encodeToStream

object CargadorSkills {
    fun desdeJson(texto: String): CatalogoSkills = jsonMotor.decodeFromString<CatalogoSkills>(texto)

    /**
     * Lee el catálogo a medida que llega, sin pasarlo antes a un texto en memoria: el catálogo no tiene tope de skills
     * (pedido del usuario, 06/12/2026) y así un archivo grande no ocupa el doble. No cierra [entrada].
     */
    @OptIn(ExperimentalSerializationApi::class)
    fun desdeFlujo(entrada: InputStream): CatalogoSkills = jsonMotor.decodeFromStream<CatalogoSkills>(entrada)

    /** Lee el archivo de una [ParteCatalogo]. No cierra [entrada]. */
    @OptIn(ExperimentalSerializationApi::class)
    fun parteDesdeFlujo(entrada: InputStream): ParteSkills = jsonMotor.decodeFromStream<ParteSkills>(entrada)

    /** Escribe el catálogo (ya con sus partes juntas) sin armarlo antes como texto. No cierra [salida]. */
    @OptIn(ExperimentalSerializationApi::class)
    fun aFlujo(catalogo: CatalogoSkills, salida: OutputStream) = jsonCompacto.encodeToStream(catalogo, salida)
}

private val jsonCompacto = Json(jsonMotor) { prettyPrint = false }

private val repositorioGitHub = Regex("[A-Za-z0-9][A-Za-z0-9-]*/[A-Za-z0-9._-]+")
private val segmentoGitLab = Regex("[A-Za-z0-9._-]+")
private val repositorioCodeberg = Regex("[A-Za-z0-9._-]+/[A-Za-z0-9._-]+")
private val repositorioHuggingFace = Regex("(?:datasets/|spaces/)?[A-Za-z0-9._-]+/[A-Za-z0-9._-]+")
internal val commitSkill = Regex("[A-Fa-f0-9]{40}")
private val fechaMetricas = Regex("\\d{4}-\\d{2}-\\d{2}")
internal val hashSkill = Regex("[A-Fa-f0-9]{64}")
/** Partes del catálogo: sólo archivos .json dentro de `skills/partes/`, sin subcarpetas ni «..». */
private val rutaParte = Regex("partes/[a-z0-9][a-z0-9_-]{0,63}\\.json")

internal fun repositorioSkillValido(fuente: FuenteSkill, repositorio: String): Boolean {
    val formatoValido = when (fuente) {
        FuenteSkill.GITHUB -> repositorioGitHub.matches(repositorio)
        FuenteSkill.GITLAB -> '/' in repositorio && repositorio.split('/').all(segmentoGitLab::matches)
        FuenteSkill.CODEBERG -> repositorioCodeberg.matches(repositorio)
        FuenteSkill.HUGGING_FACE -> repositorioHuggingFace.matches(repositorio)
    }
    return formatoValido && rutaRelativa(repositorio)
}

private fun enlaceSkillValido(skill: SkillCatalogada, fuente: FuenteSkill): Boolean {
    if (!skill.enlace.startsWith("https://${fuente.hostPagina}/${skill.repositorio}/")) return false
    val uri = runCatching { URI(skill.enlace) }.getOrNull() ?: return false
    return uri.host == fuente.hostPagina && uri.path.split('/').none { it == "." || it == ".." }
}

internal fun problemaLimitesSkill(skill: SkillCatalogada): String? =
    "Se admiten entre 0 bytes y 2 MB por archivo.".takeIf { skill.archivos.any { it.tam !in 0L..LimitesSkills.ARCHIVO.toLong() } }
        ?: LimitesSkills.exceso(skill.archivos.size, skill.archivos.sumOf { it.tam })

internal fun rutasCatalogadasValidas(skill: SkillCatalogada): Boolean {
    val rutas = skill.archivos.mapTo(mutableSetOf()) { it.ruta }
    return rutas.size == skill.archivos.size && rutasSkillCompatibles(rutas)
}

object ValidadorSkills {
    fun validar(c: CatalogoSkills): List<ProblemaCatalogo> = buildList {
        if (c.revisadoEl.isBlank()) add(ProblemaCatalogo("revisadoEl", "Completa la fecha de revisión."))
        if (c.metricasAl != null && !fechaMetricas.matches(c.metricasAl))
            add(ProblemaCatalogo("metricasAl", "Usa una fecha AAAA-MM-DD."))
        if (c.edicion < 0) add(ProblemaCatalogo("edicion", "La edición no puede ser negativa."))
        val rutasPartes = mutableSetOf<String>()
        for ((i, parte) in c.partes.withIndex()) {
            val ruta = "partes[$i]"
            if (!rutaParte.matches(parte.ruta) || !rutasPartes.add(parte.ruta))
                add(ProblemaCatalogo("$ruta.ruta", "Usa una ruta única dentro de partes/, terminada en .json."))
            if (parte.tam < 0) add(ProblemaCatalogo("$ruta.tam", "El tamaño no puede ser negativo."))
            if (!hashSkill.matches(parte.sha256)) add(ProblemaCatalogo("$ruta.sha256", "Usa 64 dígitos hexadecimales."))
        }
        val categorias = c.categorias.associateBy { it.id }
        val idsCategorias = mutableSetOf<String>()
        for ((i, categoria) in c.categorias.withIndex()) {
            val ruta = "categorias[$i]"
            if (Slug.de(categoria.id) != categoria.id || !idsCategorias.add(categoria.id))
                add(ProblemaCatalogo("$ruta.id", "Usa un slug único."))
            if (categoria.titulo.isBlank()) add(ProblemaCatalogo("$ruta.titulo", "Completa el título."))
            if (categoria.grupo !in setOf("programacion", "documentos"))
                add(ProblemaCatalogo("$ruta.grupo", "El grupo debe ser programacion o documentos."))
        }
        val idsSkills = mutableSetOf<String>()
        for ((i, skill) in c.skills.withIndex()) {
            val ruta = "skills[$i]"
            if (Slug.de(skill.id) != skill.id || !nombreSkillValido(skill.id) || !idsSkills.add(skill.id))
                add(ProblemaCatalogo("$ruta.id", "Usa un slug único válido como nombre de carpeta."))
            val textos = mapOf(
                "titulo" to skill.titulo, "nombreRepositorio" to skill.nombreRepositorio,
                "descripcion" to skill.descripcion, "ia" to skill.ia, "licencia" to skill.licencia,
                "revisadoEl" to skill.revisadoEl,
            )
            for ((campo, valor) in textos) {
                if (valor.isBlank()) add(ProblemaCatalogo("$ruta.$campo", "Completa este campo."))
            }
            if (skill.categoria !in categorias) add(ProblemaCatalogo("$ruta.categoria", "Elige una categoría del catálogo."))
            if ((skill.estrellas ?: 0) < 0) add(ProblemaCatalogo("$ruta.estrellas", "Las estrellas no pueden ser negativas."))
            if ((skill.descargas ?: 0) < 0) add(ProblemaCatalogo("$ruta.descargas", "Las descargas no pueden ser negativas."))
            if (skill.evadeDeteccion && skill.categoria != "documentos")
                add(ProblemaCatalogo("$ruta.categoria", "Las skills para que el texto no parezca de IA van en «documentos»."))
            val fuente = FuenteSkill.de(skill.fuente)
            if (fuente == null) {
                add(ProblemaCatalogo("$ruta.fuente", "Elige github, gitlab, codeberg o huggingface."))
            } else {
                if (!repositorioSkillValido(fuente, skill.repositorio))
                    add(ProblemaCatalogo("$ruta.repositorio", "Usa una ruta de repositorio válida para ${fuente.hostPagina}."))
                if (!enlaceSkillValido(skill, fuente))
                    add(ProblemaCatalogo("$ruta.enlace", "Usa un enlace HTTPS al repositorio en ${fuente.hostPagina}."))
            }
            if (!commitSkill.matches(skill.commit))
                add(ProblemaCatalogo("$ruta.commit", "El commit debe tener 40 dígitos hexadecimales."))
            if (skill.ruta.isNotEmpty() && rutaSkill(skill.ruta) != skill.ruta)
                add(ProblemaCatalogo("$ruta.ruta", "Usa una ruta relativa válida."))
            if (skill.archivos.isEmpty() || !rutasCatalogadasValidas(skill))
                add(ProblemaCatalogo("$ruta.archivos", "Incluye archivos con rutas relativas, únicas y compatibles."))
            problemaLimitesSkill(skill)?.let { add(ProblemaCatalogo("$ruta.archivos", it)) }
            for ((j, archivo) in skill.archivos.withIndex()) {
                if (!hashSkill.matches(archivo.sha256))
                    add(ProblemaCatalogo("$ruta.archivos[$j].sha256", "Usa 64 dígitos hexadecimales."))
            }
        }
        // Hasta la 0.19.2 se exigía al menos 60 % del grupo programación; el usuario lo levantó al pedir llegar a 1000
        // skills (01/12/2026): ya no hay proporción obligatoria entre categorías.
    }
}
