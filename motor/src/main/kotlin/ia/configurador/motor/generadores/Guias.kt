package ia.configurador.motor.generadores

import ia.configurador.motor.modelo.Herramienta
import ia.configurador.motor.modelo.Paso
import ia.configurador.motor.modelo.Sistema
import ia.configurador.motor.modelo.SkillTercero

internal val ArchivoGenerado.seCopia: Boolean
    get() = tipo in setOf(TipoArchivo.REGLAS, TipoArchivo.HERRAMIENTA, TipoArchivo.FRAGMENTO, TipoArchivo.CONTINUACION, TipoArchivo.SKILL_TERCERO)

internal data class FaseInstalacion(val titulo: String, val accion: String, val pasos: List<Paso>)

internal fun fases(h: Herramienta): List<FaseInstalacion> = listOf(
    FaseInstalacion("Instalación", "Instalar", h.instalacion),
    FaseInstalacion("Inicio de sesión", "Iniciar sesión en", h.inicioSesion),
    FaseInstalacion("Comprobación", "Comprobar", h.comprobacion),
)

internal fun tieneEntradaDeBash(comando: String): Boolean =
    Regex("""<\s*/dev/null(?:\s|$)""").containsMatchIn(comando)

internal fun guiaHerramienta(h: Herramienta, avisos: MutableList<AvisoArchivo>): String = buildString {
    appendLine("# Instalación de ${h.nombre}")
    for ((titulo, _, pasos) in fases(h)) {
        appendLine()
        appendLine("## $titulo")
        if (pasos.isEmpty()) {
            appendLine()
            appendLine("No hay pasos indicados para esta etapa.")
        }
        val versionesWindows = pasos.filter { it.sistema == Sistema.WINDOWS }.map { it.titulo }.toSet()
        for (paso in pasos) {
            val sistema = when (paso.sistema) {
                Sistema.TODOS -> "Todos los sistemas"
                Sistema.LINUX -> "Linux"
                Sistema.MACOS -> "macOS"
                Sistema.WINDOWS -> "Windows"
            }
            appendLine()
            appendLine("### ${paso.titulo} ($sistema)")
            if (paso.comandos.isNotEmpty()) {
                val lenguajes = when {
                    paso.sistema == Sistema.WINDOWS -> listOf("powershell")
                    paso.sistema == Sistema.TODOS && paso.titulo !in versionesWindows -> listOf("bash", "powershell")
                    else -> listOf("bash")
                }
                for (lenguaje in lenguajes) {
                    val comandos = if (lenguaje == "powershell" && paso.sistema == Sistema.TODOS) {
                        val compatibles = paso.comandos.filterNot(::tieneEntradaDeBash)
                        if (compatibles.size != paso.comandos.size) {
                            avisos.add(avisoSinPowerShell(h, paso, paso.comandos.size - compatibles.size, emptySet(), enGuia = true))
                            appendLine()
                            appendLine("Se requiere una variante para PowerShell de los comandos que usan la entrada de Bash.")
                        }
                        compatibles
                    } else paso.comandos
                    if (comandos.isEmpty()) continue
                    appendLine()
                    appendLine("```$lenguaje")
                    comandos.forEach { appendLine(it) }
                    appendLine("```")
                }
            }
            if (paso.loHaceElUsuario || !paso.nota.isNullOrBlank()) {
                appendLine()
                if (paso.loHaceElUsuario) {
                    appendLine("Lo hace la persona: ${paso.nota.orEmpty().ifBlank { "Completar este paso antes de continuar." }}")
                } else {
                    appendLine(paso.nota)
                }
            }
        }
    }
    appendLine()
    appendLine("## Si no está disponible")
    appendLine()
    appendLine("Se detiene el trabajo y se pregunta a la persona si se sigue sin ${h.nombre} o si primero se instala.")
}

internal fun guiaInstalar(archivos: List<ArchivoGenerado>): String = buildString {
    appendLine("# Instalar la configuración")
    appendLine()
    appendLine("> $LINEA_SEGURIDAD")
    appendLine()
    appendLine("## 1. Copiar las reglas")
    appendLine()
    appendLine("Se copia cada archivo indicado a su ruta relativa a la raíz del proyecto. Si la ruta ya existe, se guarda " +
        "al lado como `<archivo>.nuevo` y se avisa. Si esa ruta también existe, se usa el primer sufijo libre (`.nuevo.2`, `.nuevo.3`, etc.).")
    appendLine()
    for (archivo in archivos.filter { it.seCopia && it.tipo != TipoArchivo.SKILL_TERCERO }) {
        if (archivo.ruta == "CLAUDE.md.fragmento" && archivo.tipo == TipoArchivo.FRAGMENTO) {
            appendLine("- `CLAUDE.md.fragmento`: se agrega su línea a `CLAUDE.md` sólo si aún no está. Si el archivo no existe, se crea.")
        } else {
            appendLine("- `${archivo.ruta}`")
        }
    }
    appendLine()
    val skills = archivos.filter { it.tipo == TipoArchivo.SKILL_TERCERO }
    if (skills.isNotEmpty()) {
        appendLine("### Skills de terceros incluidas")
        appendLine()
        appendLine("Revisa los scripts y hooks de estas skills antes de activarlas. El instalador sólo copia sus archivos.")
        appendLine()
        skills.forEach { appendLine("- `${it.ruta}`") }
        appendLine()
    }
    appendLine("## 2. Preparar las herramientas")
    appendLine()
    val guias = archivos.filter { it.tipo == TipoArchivo.INSTALADOR }
    val scripts = archivos.filter { it.tipo == TipoArchivo.SCRIPT }
    if (guias.isEmpty() && scripts.isEmpty()) appendLine("Se comprueba la disponibilidad de las herramientas configuradas.")
    for (guia in guias) appendLine("- Se sigue `${guia.ruta}`.")
    if (guias.isEmpty() && scripts.isNotEmpty()) {
        appendLine("Si se necesita instalar una herramienta, se ejecuta el instalador del sistema y se confirma la instalación cuando se solicite.")
        for (script in scripts) appendLine("- `${script.ruta}`")
    }
    appendLine()
    appendLine("La persona termina el inicio de sesión. Se le muestran el enlace y el código que entregue la herramienta.")
    appendLine()
    appendLine("## 3. Comprobar y cargar")
    appendLine()
    appendLine("Se verifica que los archivos estén en las rutas indicadas y que las herramientas elegidas respondan. " +
        "Se cargan las reglas según el destino y se confirma la instalación con un resumen de las reglas activas.")
    appendLine()
    appendLine("No se guarda ninguna credencial en un archivo. Se consulta antes de cambiar la configuración global. Ante una duda, se pregunta.")
}

internal fun guiaLeeme(
    archivos: List<ArchivoGenerado>, comprobaciones: List<Comprobacion>, skills: List<SkillTercero>,
): String = buildString {
    appendLine("# Configurador IA")
    appendLine()
    appendLine("Este paquete contiene tus reglas de trabajo y las instrucciones para usarlas en tu proyecto.")
    appendLine()
    appendLine("## Archivos")
    appendLine()
    appendLine("- `LEEME.md` · Esta guía.")
    for (archivo in archivos) {
        val herramienta = archivo.ruta.substringAfterLast('/').substringBefore('.').replaceFirstChar { it.uppercase() }
        val descripcion = when (archivo.tipo) {
            TipoArchivo.REGLAS -> "Reglas de trabajo para la IA."
            TipoArchivo.HERRAMIENTA -> "Cuándo y cómo usar $herramienta, con qué modelo y razonamiento en cada caso."
            TipoArchivo.INSTALADOR -> "Cómo instalar $herramienta, iniciar sesión y comprobar que responde."
            TipoArchivo.GUIA -> "Instrucciones de instalación para el agente."
            TipoArchivo.SCRIPT -> if (archivo.ruta.endsWith(".ps1")) "Instalador para Windows (PowerShell)." else "Instalador para Linux y macOS (bash)."
            TipoArchivo.FRAGMENTO -> "Línea para incorporar a `CLAUDE.md`."
            TipoArchivo.PERFIL -> "Perfil editable para volver a abrir en Configurador IA."
            TipoArchivo.SKILL_TERCERO -> "Archivo de una skill de terceros."
            TipoArchivo.CONTINUACION -> "Plantilla para dejar por escrito cómo retomar el trabajo."
        }
        appendLine("- `${archivo.ruta}` · $descripcion")
    }
    appendLine()
    if (skills.isNotEmpty()) {
        appendLine("## Skills de terceros incluidas")
        appendLine()
        for (skill in skills) {
            val descripcion = skill.descripcion.lineSequence().joinToString(" ").trim()
            appendLine("- `${skill.nombre}`" + if (descripcion.isBlank()) "" else " · $descripcion")
        }
        appendLine()
    }
    appendLine("## Instalación en tres pasos")
    appendLine()
    if (archivos.any { it.tipo == TipoArchivo.SCRIPT }) {
        appendLine("1. Descomprime el ZIP en la raíz de tu proyecto o ejecuta el instalador de tu sistema desde una copia descomprimida.")
    } else {
        appendLine("1. Descomprime el ZIP en la raíz de tu proyecto. Conserva los archivos existentes cuando tu descompresor te pregunte.")
    }
    if (archivos.any { it.ruta == "INSTALAR.md" && it.tipo == TipoArchivo.GUIA }) {
        appendLine("2. Pídele a tu agente que lea `INSTALAR.md` y siga las instrucciones que correspondan.")
    } else {
        appendLine("2. Pídele a tu agente que cargue el archivo de reglas de tu destino.")
    }
    appendLine("3. Comprueba que tu IA tomó las reglas. Pregúntale «¿Qué reglas de trabajo tienes activas? Resúmelas en cinco puntos.»")
    if (comprobaciones.isNotEmpty()) {
        appendLine()
        appendLine("## Preguntas para comprobar las reglas")
        appendLine()
        for ((pregunta, respuesta) in comprobaciones) {
            appendLine("- **$pregunta**")
            appendLine("  Respuesta esperada: $respuesta")
        }
    }
    if (archivos.any { it.tipo == TipoArchivo.REGLAS && it.ruta.endsWith(".txt") }) {
        appendLine()
        appendLine("Si usas un chat web, copia el texto de las reglas en el campo de instrucciones personalizadas o del proyecto.")
    }
    appendLine()
    appendLine("Las reglas no reemplazan la seguridad de la IA. Ninguna credencial viaja en el ZIP.")
}
