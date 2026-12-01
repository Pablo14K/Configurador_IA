package ia.configurador.motor.modelo

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/*
 * El perfil es lo que arma el usuario. Se guarda en el teléfono y viaja dentro del zip como
 * `perfil.configia.json`, para volver a abrirlo y modificarlo en la app.
 */

@Serializable
enum class ModoHerramienta {
    @SerialName("solo_lectura") SOLO_LECTURA,
    @SerialName("escribe") ESCRIBE,
}

@Serializable
enum class FormatoInstalador {
    /** Sólo la guía en Markdown para que la siga el agente. */
    @SerialName("guia") GUIA,
    /** Sólo los scripts (`instalar.sh`, `instalar.ps1`). */
    @SerialName("scripts") SCRIPTS,
    @SerialName("ambos") AMBOS,
}

@Serializable
data class Perfil(
    val formato: Int = FORMATO_ACTUAL,
    val id: String,
    val nombre: String,
    /** Cuándo tiene que usar la IA estas reglas (la `description` de una skill de Claude Code). */
    val descripcion: String = "",
    /** AAAA-MM-DD. */
    val creadoEl: String,
    val modificadoEl: String,
    val destinoPrincipal: String,
    /** Otros destinos para los que también se exporta (multi-destino). */
    val destinosExtra: List<String> = emptyList(),
    val objetivos: List<String> = emptyList(),
    /** opcionId → valor (mismo formato que `Opcion.porDefecto`). Lo que no está, toma el valor por defecto. */
    val selecciones: Map<String, JsonElement> = emptyMap(),
    /** opcionId → obligación elegida por el usuario. */
    val obligaciones: Map<String, Obligacion> = emptyMap(),
    /** opcionId → porqué escrito por el usuario (reemplaza el sugerido). */
    val porques: Map<String, String> = emptyMap(),
    val herramientas: List<HerramientaPerfil> = emptyList(),
    val delegacion: List<FilaDelegacion> = emptyList(),
    val reglasPropias: List<ReglaPropia> = emptyList(),
    /** seccionId → texto de la sección editado a mano. Si existe, reemplaza a lo generado para esa sección. */
    val ediciones: Map<String, String> = emptyMap(),
    /** Orden de «qué manda ante un conflicto», de mayor a menor. Vacío = el del catálogo. */
    val prioridades: List<String> = emptyList(),
    val variables: Map<String, String> = emptyMap(),
    val exportacion: OpcionesExportacion = OpcionesExportacion(),
    /**
     * objetivoId → lo que ese objetivo cambió al aplicarse, para poder deshacerlo al quitarlo (pedido del usuario,
     * 26/11/2026: «quitarle la selección tiene que deshacer sus cambios»).
     */
    val aportesObjetivos: Map<String, AporteObjetivo> = emptyMap(),
    /**
     * Skills de terceros que la persona subió como archivo (pedido del usuario, 26/11/2026). Aquí van sólo los datos;
     * los archivos los guarda la app junto al perfil y viajan dentro del zip.
     */
    val skillsTerceros: List<SkillTercero> = emptyList(),
) {
    companion object {
        const val FORMATO_ACTUAL = 1
    }
}

@Serializable
data class HerramientaPerfil(
    val id: String,
    /** Si el zip incluye cómo instalarla (si no, sólo cómo usarla). */
    val instalar: Boolean = true,
    val modo: ModoHerramienta = ModoHerramienta.ESCRIBE,
    val modeloFijo: String? = null,
    val razonamientoFijo: String? = null,
    /** Qué modelo usar en cada caso. Vacío = `Herramienta.usosSugeridos`. */
    val usos: List<UsoModelo> = emptyList(),
    val notas: String = "",
)

/** Una fila de la tabla de delegación: situación → quién → modelo → razonamiento. */
@Serializable
data class FilaDelegacion(
    val situacion: String,
    /** "director", un id de herramienta ("codex") o un agente («Agente de lectura»). */
    val quien: String,
    val modelo: String = "",
    val razonamiento: String = "",
    val nota: String = "",
)

@Serializable
data class ReglaPropia(
    val id: String,
    val texto: String,
    val seccion: String,
    val obligacion: Obligacion = Obligacion.SIEMPRE,
    val porque: String? = null,
)

@Serializable
data class OpcionesExportacion(
    val instalador: FormatoInstalador = FormatoInstalador.AMBOS,
    val incluirPerfil: Boolean = true,
    val incluirPorques: Boolean = true,
    /** Rutas de archivos que el usuario sacó del zip. */
    val excluidos: List<String> = emptyList(),
    /** Sin extensión. Vacío = el nombre corto del perfil. */
    val nombreZip: String = "",
)

/** Lo que cambió un objetivo al aplicarse. */
@Serializable
data class AporteObjetivo(
    /** opcionId → la selección explícita que había antes (JsonNull = no había, tomaba su valor por defecto). */
    val anteriores: Map<String, JsonElement> = emptyMap(),
    /** Herramientas que el objetivo sumó porque no estaban. */
    val herramientasAgregadas: List<String> = emptyList(),
)

/** Una skill de terceros subida por la persona (de un zip o de un .md). */
@Serializable
data class SkillTercero(
    /** Nombre de la carpeta de la skill (slug, único dentro del perfil). */
    val nombre: String,
    /** La `description` de su SKILL.md, si la trae. */
    val descripcion: String = "",
    /** Nombre del archivo del que salió, para mostrarlo. */
    val origen: String = "",
    /** Rutas relativas de sus archivos dentro de la carpeta de la skill. */
    val archivos: List<String> = emptyList(),
    /** Si va dentro del zip exportado (y la instala el instalador). */
    val incluirEnZip: Boolean = true,
    /** Trae scripts o hooks: hay que revisarlos antes de activarla. */
    val traeScripts: Boolean = false,
    /** Del catálogo, marcada como skill para que el texto no parezca de IA: el agente avisa al entregar. */
    val evadeDeteccion: Boolean = false,
)
