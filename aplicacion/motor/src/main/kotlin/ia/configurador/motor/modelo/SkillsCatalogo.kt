package ia.configurador.motor.modelo

import kotlinx.serialization.Serializable

/*
 * Catálogo de skills de terceros (pedido del usuario, 29/11/2026): skills públicas encontradas en GitHub, revisadas
 * por seguridad y fijadas a un commit. Vive en `skills/skills_terceros.json`, en la raíz del repositorio. Desde la 0.22.0 no
 * viene dentro de la app (pedido del usuario, 06/12/2026): la app lo baja de `main` al deslizar la lista de Skills, así que
 * sumar skills nunca pide una app nueva.
 *
 * Cada archivo se descarga de raw.githubusercontent.com en ESE commit y se comprueba su sha256 antes de guardarlo:
 * lo que se instala es exactamente lo que se revisó. Si el autor cambia la skill después, no se descarga lo nuevo.
 *
 * URL de cada archivo según la fuente (con `ruta` vacía, sin ese segmento; cada segmento codificado para URL):
 * - github:      https://raw.githubusercontent.com/{repositorio}/{commit}/{ruta}/{archivo.ruta}
 * - gitlab:      https://gitlab.com/{repositorio}/-/raw/{commit}/{ruta}/{archivo.ruta}
 * - codeberg:    https://codeberg.org/{repositorio}/raw/commit/{commit}/{ruta}/{archivo.ruta}
 * - huggingface: https://huggingface.co/{repositorio}/resolve/{commit}/{ruta}/{archivo.ruta}
 *   (para datasets o spaces, `repositorio` empieza con «datasets/» o «spaces/»).
 */

@Serializable
data class CatalogoSkills(
    val formato: Int,
    /** AAAA-MM-DD de la última revisión del catálogo. */
    val revisadoEl: String,
    val categorias: List<CategoriaSkill>,
    val skills: List<SkillCatalogada>,
    /** AAAA-MM-DD en que se midieron las estrellas y las descargas de las skills (null si no se midieron). */
    val metricasAl: String? = null,
    /**
     * Número de publicación (pedido del usuario, 01/12/2026: actualizar la lista deslizándola). Se sube cada vez que se
     * publica el catálogo; con `revisadoEl` ordena las versiones, así dos publicaciones del mismo día se distinguen.
     */
    val edicion: Int = 0,
    /**
     * Más archivos con skills de esta misma versión del catálogo, en la carpeta `skills/` del mismo repositorio (desde la
     * 0.22.0): cuando la lista crezca y un solo archivo se acerque al máximo de GitHub (100 MB), las skills se reparten en
     * partes y la app las junta. Las apps anteriores ignoran este campo.
     */
    val partes: List<ParteCatalogo> = emptyList(),
)

/**
 * Una parte del catálogo. [ruta] es relativa a `skills/` y va en `partes/` («partes/parte_002.json»). [tam] y [sha256]
 * atan la parte a esta versión: si GitHub todavía entrega una copia vieja de la parte (guarda copias unos minutos), no
 * coincide y la app no mezcla versiones.
 */
@Serializable
data class ParteCatalogo(val ruta: String, val tam: Long, val sha256: String)

/** Contenido del archivo de una [ParteCatalogo]. */
@Serializable
data class ParteSkills(val skills: List<SkillCatalogada>)

@Serializable
data class CategoriaSkill(
    val id: String,
    val titulo: String,
    /** "programacion" o "documentos": la proporción pedida es al menos 60 % de programación (incluido diseño). */
    val grupo: String,
)

@Serializable
data class SkillCatalogada(
    val id: String,
    /** Título en español para mostrar («Humanizador»). */
    val titulo: String,
    /** "dueño/repositorio" en GitHub. */
    val repositorio: String,
    /** Nombre corto del repositorio para mostrar («humanizer»). */
    val nombreRepositorio: String,
    /** Carpeta de la skill dentro del repositorio ("" si está en la raíz). */
    val ruta: String,
    /** Commit revisado (40 caracteres hexadecimales). */
    val commit: String,
    /** Qué hace, en español, en dos o tres oraciones. */
    val descripcion: String,
    /** Id de una `CategoriaSkill`. */
    val categoria: String,
    /** Para qué IA está pensada: "general" o el id de un destino del catálogo ("claude-code", "codex"…). */
    val ia: String = "general",
    /** Licencia SPDX o similar («MIT», «Apache-2.0», «CC-BY-4.0»). */
    val licencia: String,
    /** Página de la skill en GitHub, en el commit revisado. */
    val enlace: String,
    val archivos: List<ArchivoCatalogado>,
    /** Trae scripts o hooks: hay que revisarlos antes de activarla. */
    val traeScripts: Boolean = false,
    /**
     * Busca que un texto no parezca escrito por IA o que no se note que se usó IA (decisión del usuario, 30/11/2026).
     * Va en la categoría «documentos» y, al entregar, el agente avisa que ninguna skill garantiza pasar los detectores.
     */
    val evadeDeteccion: Boolean = false,
    /** AAAA-MM-DD de la revisión de seguridad de esta skill. */
    val revisadoEl: String,
    /**
     * Dónde está publicada (pedido del usuario, 01/12/2026): "github" (por defecto), "gitlab", "codeberg" o "huggingface".
     * En todas se descarga el commit revisado y se verifica cada archivo por sha256. Ver `UrlsSkills` para el host de cada una.
     */
    val fuente: String = "github",
    /**
     * Estrellas del repositorio de origen (GitHub, GitLab o Codeberg; «me gusta» en Hugging Face) al medir el catálogo
     * (pedido del usuario, 01/12/2026). Es la cantidad de personas que lo marcaron: ningún sitio publica una nota de 1 a 5.
     * Es del repositorio entero, no de cada skill. Null si no se pudo medir.
     */
    val estrellas: Long? = null,
    /**
     * Instalaciones de esta skill que registra skills.sh (con la CLI `skills`, sin repetir equipos) al medir el catálogo.
     * Null si skills.sh no la conoce (pasa con las publicadas fuera de GitHub).
     */
    val descargas: Long? = null,
)

@Serializable
data class ArchivoCatalogado(
    /** Ruta relativa dentro de la carpeta de la skill. */
    val ruta: String,
    val tam: Long,
    val sha256: String,
)
