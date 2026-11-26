package ia.configurador.motor.modelo

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull

/*
 * El catálogo es datos: módulos, opciones, objetivos, plantillas, herramientas externas, IAs y destinos.
 * Vive en `motor/src/main/resources/catalogo/catalogo.json`. Sumar una opción no pide tocar código.
 *
 * Referencias entre opciones (en `requiere`, `excluye`, `sugiere`):
 *   "modulo.opcion"          → la opción está activa (interruptor en true, única con valor, múltiple no vacía,
 *                               número o texto con valor).
 *   "modulo.opcion=valor"    → la opción única tiene ese valor, o la múltiple lo incluye.
 *   "herramienta:codex"      → la herramienta está en el perfil.
 *
 * Variables en los textos de las reglas: {{valor}} (el valor de una opción número/texto), {{proyecto}},
 * {{fecha}}, {{rama}} y cualquier otra que el usuario defina en `Perfil.variables`.
 */

@Serializable
enum class TipoOpcion {
    @SerialName("interruptor") INTERRUPTOR,
    @SerialName("unica") UNICA,
    @SerialName("multiple") MULTIPLE,
    @SerialName("numero") NUMERO,
    @SerialName("texto") TEXTO,
}

/** Cómo de obligatoria es una regla. Se escribe distinto en el archivo final. */
@Serializable
enum class Obligacion {
    @SerialName("siempre") SIEMPRE,
    @SerialName("preferentemente") PREFERENTEMENTE,
    @SerialName("si_conviene") SI_CONVIENE,
}

@Serializable
enum class Sistema {
    @SerialName("todos") TODOS,
    @SerialName("linux") LINUX,
    @SerialName("macos") MACOS,
    @SerialName("windows") WINDOWS,
}

@Serializable
data class Catalogo(
    val formato: Int,
    /** Fecha (AAAA-MM-DD) en que se verificaron los datos de modelos y herramientas. */
    val verificadoEl: String,
    val secciones: List<Seccion>,
    val modulos: List<Modulo>,
    val objetivos: List<Objetivo>,
    val plantillas: List<Plantilla> = emptyList(),
    val herramientas: List<Herramienta>,
    val ias: List<Ia>,
    val destinos: List<Destino>,
    /**
     * Grupos para ordenar objetivos y módulos en la app («General», «Programación», «Documentos y escritura»; pedido del
     * usuario, 26/11/2026). Vacío = un solo grupo.
     */
    val categorias: List<Categoria> = emptyList(),
)

@Serializable
data class Categoria(
    val id: String,
    val titulo: String,
    val descripcion: String = "",
    val icono: String,
    val orden: Int,
)

/** Sección del archivo de reglas generado («Qué manda ante un conflicto», «Calidad»…). */
@Serializable
data class Seccion(
    val id: String,
    val titulo: String,
    val orden: Int,
    /** Párrafo opcional que abre la sección. */
    val intro: String? = null,
)

@Serializable
data class Modulo(
    val id: String,
    val titulo: String,
    val descripcion: String,
    /** Nombre de un ícono de Material Symbols (por ejemplo "rule", "groups", "savings"). */
    val icono: String,
    /** Sección por defecto donde caen las reglas de sus opciones. */
    val seccion: String,
    val orden: Int,
    val opciones: List<Opcion>,
    /** Id de una `Categoria`; vacío = la primera categoría (o sin agrupar). */
    val categoria: String = "",
)

@Serializable
data class Opcion(
    /** Único en todo el catálogo, con el id del módulo delante: "calidad.revision_adversarial". */
    val id: String,
    val titulo: String,
    /** «¿Qué hace esto?»: una o dos oraciones para la persona que usa la app. */
    val ayuda: String,
    val tipo: TipoOpcion,
    /** Sólo se muestra en modo avanzado. */
    val avanzada: Boolean = false,
    /**
     * Valor inicial: true/false (interruptor), "idValor" (única), ["a","b"] (múltiple), 3 (número), "texto" (texto).
     * JsonNull = sin valor (inactiva).
     */
    val porDefecto: JsonElement = JsonNull,
    /** Para única y múltiple. */
    val valores: List<ValorOpcion> = emptyList(),
    /** Reglas que aporta cuando está activa (interruptor en true; número y texto con {{valor}}). */
    val reglas: List<Fragmento> = emptyList(),
    /** Si las reglas van a otra sección que la del módulo. */
    val seccion: String? = null,
    val obligacion: Obligacion = Obligacion.SIEMPRE,
    /** Motivo sugerido; el usuario lo puede reemplazar. */
    val porque: String? = null,
    val requiere: List<String> = emptyList(),
    val excluye: List<String> = emptyList(),
    val sugiere: List<String> = emptyList(),
    /** Para número: el rango (obligatorio) y cuánto sube o baja cada toque de − / + (por defecto 1). */
    val minimo: Int? = null,
    val maximo: Int? = null,
    val paso: Int? = null,
    /** Texto de ejemplo para el campo de texto. */
    val ejemplo: String? = null,
    /**
     * Para texto: valores frecuentes que la persona puede tocar para sumarlos sin escribir (pedido del usuario,
     * 26/11/2026: «¿qué se supone que coloque ahí?»). Se agregan separados por coma.
     */
    val sugerencias: List<String> = emptyList(),
)

@Serializable
data class ValorOpcion(
    val id: String,
    val titulo: String,
    val ayuda: String = "",
    val reglas: List<Fragmento> = emptyList(),
    val requiere: List<String> = emptyList(),
    val excluye: List<String> = emptyList(),
    val sugiere: List<String> = emptyList(),
)

/** Un trozo de regla que termina en el archivo generado. */
@Serializable
data class Fragmento(
    val texto: String,
    /** Si va a otra sección que la de su opción. */
    val seccion: String? = null,
    /** Si difiere de la obligación de su opción. */
    val obligacion: Obligacion? = null,
    val porque: String? = null,
    /** Vacío = todos los destinos. Si no, sólo se escribe para esos destinos ("claude-code", "codex"…). */
    val soloDestinos: List<String> = emptyList(),
)

/** Preset del paso 2 («Gastar menos», «Máxima precisión»…). Deja opciones marcadas; después se ajusta todo. */
@Serializable
data class Objetivo(
    val id: String,
    val titulo: String,
    val descripcion: String,
    val icono: String,
    /** opcionId → valor, con el mismo formato que `Opcion.porDefecto`. */
    val selecciones: Map<String, JsonElement> = emptyMap(),
    /** Herramientas que sugiere sumar (ids de `Herramienta`). */
    val herramientas: List<String> = emptyList(),
    /** Id de una `Categoria`; vacío = la primera categoría (o sin agrupar). */
    val categoria: String = "",
)

/** Configuración completa lista para usar («Director + Codex + Gemini», «Revisor estricto»…). */
@Serializable
data class Plantilla(
    val id: String,
    val titulo: String,
    val descripcion: String,
    val destinoPrincipal: String,
    val objetivos: List<String> = emptyList(),
    val selecciones: Map<String, JsonElement> = emptyMap(),
    val herramientas: List<HerramientaPerfil> = emptyList(),
    val delegacion: List<FilaDelegacion> = emptyList(),
    val reglasPropias: List<ReglaPropia> = emptyList(),
    val prioridades: List<String> = emptyList(),
)

/** Herramienta externa que el agente principal puede usar como ayudante (Codex, Gemini/Antigravity…). */
@Serializable
data class Herramienta(
    val id: String,
    val nombre: String,
    val descripcion: String,
    val proveedor: String,
    /** Qué cuenta o suscripción usa y de qué cupo consume. */
    val cuenta: String,
    val verificadoEl: String,
    val modelos: List<Modelo>,
    val modeloFijo: String? = null,
    val razonamientoFijo: String? = null,
    val instalacion: List<Paso>,
    val inicioSesion: List<Paso>,
    val comprobacion: List<Paso>,
    /** Cómo la usa el agente, comando por comando. */
    val comandos: List<Comando> = emptyList(),
    /** Lo que no puede hacer (sin red, no hace commit…). */
    val limitaciones: List<String> = emptyList(),
    val usosSugeridos: List<UsoModelo> = emptyList(),
    /** Reglas que se suman a la skill cuando la herramienta está en el perfil. */
    val reglasDeUso: List<Fragmento> = emptyList(),
)

@Serializable
data class Modelo(
    val id: String,
    val nombre: String,
    /** Niveles de razonamiento que acepta, de menor a mayor. */
    val razonamientos: List<String>,
    /** Ventana de contexto en tokens, si se conoce. */
    val contexto: Int? = null,
    val nota: String? = null,
)

@Serializable
data class Paso(
    val titulo: String,
    val comandos: List<String> = emptyList(),
    val nota: String? = null,
    val sistema: Sistema = Sistema.TODOS,
    /** El paso lo termina la persona (escribir un código, aceptar permisos). */
    val loHaceElUsuario: Boolean = false,
)

@Serializable
data class Comando(
    val para: String,
    val comando: String,
)

@Serializable
data class UsoModelo(
    /** Tipo de trabajo: «Código chico o mediano con sus pruebas», «Documentación»… */
    val caso: String,
    val modelo: String,
    val razonamiento: String,
    val nota: String? = null,
)

/** IA que puede ser el agente principal (la que lee las reglas). */
@Serializable
data class Ia(
    val id: String,
    val nombre: String,
    /** Destino que le corresponde por defecto. */
    val destino: String,
    val modelos: List<Modelo> = emptyList(),
    val verificadoEl: String,
)

/** Formato de salida: dónde y cómo lee las reglas cada IA. */
@Serializable
data class Destino(
    val id: String,
    val nombre: String,
    val descripcion: String,
    /** Ruta del archivo de reglas dentro del zip; puede llevar {{nombre}} (el nombre corto del perfil). */
    val archivoReglas: String,
    /** Límite de caracteres del campo donde se pega (instrucciones personalizadas de una app web), si existe. */
    val limiteCaracteres: Int? = null,
)
