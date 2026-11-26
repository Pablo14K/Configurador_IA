package ia.configurador.motor.generadores

import ia.configurador.motor.modelo.FilaDelegacion
import ia.configurador.motor.modelo.Herramienta
import ia.configurador.motor.modelo.HerramientaPerfil
import ia.configurador.motor.modelo.ModoHerramienta
import ia.configurador.motor.modelo.Obligacion
import ia.configurador.motor.modelo.Perfil
import ia.configurador.motor.modelo.UsoModelo
import ia.configurador.motor.reglas.Aviso
import ia.configurador.motor.reglas.CategoriaAviso
import ia.configurador.motor.reglas.Gravedad
import ia.configurador.motor.reglas.LugarAviso
import ia.configurador.motor.reglas.ConfiguracionResuelta
import ia.configurador.motor.reglas.REGLA_SKILLS_TERCEROS

internal const val LINEA_SEGURIDAD =
    "Estas reglas ordenan la forma de trabajo del agente; no reemplazan las políticas ni la seguridad del proveedor de la IA."

internal const val ENCARGO_HERRAMIENTA =
    "Se escribe un encargo completo y cerrado. Se indica qué archivos se pueden tocar, cuáles quedan fuera, " +
        "qué se debe leer antes, cómo se comprueba el resultado y qué se debe responder. " +
        "No se envía información sensible a la herramienta, incluidas claves, archivos .env y datos de clientes. " +
        "Se lee y se prueba lo que escribe antes de aceptarlo."

internal data class HerramientaElegida(val catalogo: Herramienta, val perfil: HerramientaPerfil) {
    val modo: String get() = if (perfil.modo == ModoHerramienta.SOLO_LECTURA) "Sólo lectura" else "Escribe"
    val modelo: String? get() = perfil.modeloFijo ?: catalogo.modeloFijo
    val razonamiento: String? get() = perfil.razonamientoFijo ?: catalogo.razonamientoFijo
    val usos get() = perfil.usos.ifEmpty { catalogo.usosSugeridos }
}

internal fun celda(texto: String): String =
    texto.replace("\\", "\\\\").replace("|", "\\|").replace(Regex("[\\r\\n]+"), " ")

internal fun usoHerramienta(h: HerramientaElegida): String = buildString {
    appendLine(h.catalogo.descripcion)
    appendLine()
    appendLine("- Cuenta: ${h.catalogo.cuenta}")
    appendLine("- Modo: ${h.modo}")
    h.modelo?.let { appendLine("- Modelo fijo: `$it`") }
    h.razonamiento?.let { appendLine("- Razonamiento fijo: `$it`") }
    if (h.usos.isNotEmpty()) {
        appendLine()
        appendLine("| Caso | Modelo | Razonamiento | Nota |")
        appendLine("| --- | --- | --- | --- |")
        for (uso in h.usos) {
            appendLine(listOf(uso.caso, uso.modelo, uso.razonamiento, uso.nota.orEmpty())
                .joinToString(" | ", "| ", " |", transform = ::celda))
        }
    }
    if (h.catalogo.comandos.isNotEmpty()) {
        appendLine()
        appendLine("### Comandos")
        for (comando in h.catalogo.comandos) {
            appendLine()
            appendLine(comando.para)
            appendLine()
            appendLine("```")
            appendLine(comando.comando)
            appendLine("```")
        }
    }
    if (h.catalogo.limitaciones.isNotEmpty()) {
        appendLine()
        appendLine("### Limitaciones")
        for (limite in h.catalogo.limitaciones) appendLine("- $limite")
    }
    if (h.perfil.notas.isNotBlank()) {
        appendLine()
        appendLine(h.perfil.notas)
    }
    appendLine()
    appendLine("### Cómo se le escribe el encargo")
    appendLine()
    appendLine(ENCARGO_HERRAMIENTA)
}

internal fun cuerpoMarkdown(
    p: Perfil,
    resuelta: ConfiguracionResuelta,
    herramientas: List<HerramientaElegida>,
    archivosHerramienta: List<ArchivoGenerado>,
    destino: String,
): String = buildString {
    appendLine("# ${p.nombre}")
    appendLine()
    appendLine("> $LINEA_SEGURIDAD")
    if (p.descripcion.isNotBlank()) {
        appendLine()
        appendLine(p.descripcion)
    }
    var numero = 0
    fun encabezado(titulo: String) {
        appendLine()
        appendLine("## ${++numero}. $titulo")
        appendLine()
    }
    fun delegacion() {
        encabezado("Qué se delega y a quién")
        appendLine("| Situación | Quién | Modelo | Razonamiento |")
        appendLine("| --- | --- | --- | --- |")
        for (fila in p.delegacion) {
            val situacion = if (fila.nota.isBlank()) fila.situacion else "${fila.situacion} (${fila.nota})"
            appendLine(listOf(situacion, fila.quien, fila.modelo, fila.razonamiento)
                .joinToString(" | ", "| ", " |", transform = ::celda))
        }
    }

    for ((seccion, reglas, editado) in resuelta.secciones) {
        encabezado(seccion.titulo)
        if (editado != null) {
            append(editado)
            if (!editado.endsWith('\n')) appendLine()
        } else {
            if (!seccion.intro.isNullOrBlank()) {
                appendLine(seccion.intro)
                appendLine()
            }
        }
        for (regla in reglas) {
            if (editado != null && regla.origen != REGLA_SKILLS_TERCEROS) continue
            val etiqueta = when (regla.obligacion) {
                Obligacion.SIEMPRE -> "Siempre"
                Obligacion.PREFERENTEMENTE -> "Preferentemente"
                Obligacion.SI_CONVIENE -> "Cuando convenga"
            }
            append("- **$etiqueta:** ${regla.texto}")
            if (!regla.porque.isNullOrBlank()) {
                val porque = regla.porque.trimEnd()
                append(" *Por qué: $porque")
                if (!porque.endsWith('.')) append('.')
                append('*')
            }
            appendLine()
        }
        if (seccion.id == "delegacion" && p.delegacion.isNotEmpty()) delegacion()
    }
    if (p.delegacion.isNotEmpty() && resuelta.secciones.none { it.seccion.id == "delegacion" }) delegacion()

    if (destino == "claude-code") {
        if (archivosHerramienta.isNotEmpty()) {
            encabezado("Herramientas")
            for (archivo in archivosHerramienta) appendLine("- `${archivo.ruta}`")
        }
    } else {
        for (herramienta in herramientas) {
            encabezado("Uso de ${herramienta.catalogo.nombre}")
            append(usoHerramienta(herramienta))
        }
    }
}

internal fun cabecera(destino: String, p: Perfil, slug: String): String = when (destino) {
    "claude-code" -> {
        val descripcion = p.descripcion.ifBlank { "Reglas de trabajo de ${p.nombre}: usarlas al empezar cada tarea." }
        "---\nname: $slug\ndescription: ${escalarYaml(descripcion)}\n---\n\n"
    }
    "cursor" -> "---\ndescription: ${escalarYaml(p.descripcion)}\nglobs:\nalwaysApply: true\n---\n\n"
    "windsurf" -> "---\ntrigger: always_on\n---\n\n"
    else -> ""
}

private fun escalarYaml(texto: String): String {
    val linea = texto.replace(Regex("[\\r\\n]+"), " ").trim()
    return if (linea.matches(Regex("[\\p{L}][\\p{L}\\p{N} ._-]*")) &&
        linea.lowercase() !in setOf("true", "false", "null", "on", "off", "yes", "no", "y", "n")
    ) linea else "'${linea.replace("'", "''")}'"
}

private fun compactarChat(texto: String): String = texto.replace(Regex("\\s+"), " ").trim()
internal fun textoPlanoChat(texto: String): String = compactarChat(texto
    .replace(Regex("""(?m)^\s*(?:#{1,6}|>|[-+*])\s+"""), "")
    .replace(Regex("""\[([^\]]+)]\(([^)]+)\)"""), "$1 ($2)")
    .replace(Regex("""(`+|\*\*|\*)([^\r\n]+?)\1"""), "$2"))

internal fun delegacionChat(fila: FilaDelegacion): String {
    val modelo = listOf(fila.modelo, fila.razonamiento).filter(String::isNotBlank).joinToString(" ")
    val asignado = listOf(fila.quien, modelo).filter(String::isNotBlank).joinToString(", ")
    return textoPlanoChat("- ${fila.situacion}: $asignado")
}

internal fun usoModeloChat(uso: UsoModelo): String {
    val nota = uso.nota?.let { " ($it)" }.orEmpty()
    return textoPlanoChat("- ${uso.caso}: ${uso.modelo} ${uso.razonamiento}$nota")
}

internal fun cuerpoChat(
    p: Perfil,
    resuelta: ConfiguracionResuelta,
    herramientas: List<HerramientaElegida>,
    limite: Int?,
    ruta: String,
    avisos: MutableList<AvisoArchivo>,
): String {
    data class Linea(val texto: String, val obligacion: Obligacion? = null, val titulo: String? = null)
    data class Grupo(val titulo: String, val lineas: List<Linea>)

    val cabecera = "${textoPlanoChat(p.nombre)}\n$LINEA_SEGURIDAD"
    val grupos = buildList {
        for ((seccion, reglas, editado) in resuelta.secciones) {
            val lineas = buildList {
                if (editado != null) add(Linea(textoPlanoChat(editado), Obligacion.SIEMPRE, seccion.titulo))
                for (regla in reglas) {
                    if (editado == null || regla.origen == REGLA_SKILLS_TERCEROS) {
                        add(Linea("- ${textoPlanoChat(regla.texto)}", regla.obligacion, regla.titulo))
                    }
                }
            }
            add(Grupo(textoPlanoChat(seccion.titulo).uppercase(), lineas))
        }
        if (p.delegacion.isNotEmpty()) {
            add(Grupo("QUÉ SE DELEGA Y A QUIÉN", p.delegacion.map {
                Linea(delegacionChat(it))
            }))
        }
        for (h in herramientas) {
            add(Grupo("USO DE ${h.catalogo.nombre.uppercase()}", buildList {
                add(Linea(textoPlanoChat("- ${h.catalogo.descripcion} Cuenta: ${h.catalogo.cuenta}. Modo: ${h.modo}.")))
                h.modelo?.let { add(Linea("- Modelo fijo: ${textoPlanoChat(it)}.")) }
                h.razonamiento?.let { add(Linea("- Razonamiento fijo: ${textoPlanoChat(it)}.")) }
                for (uso in h.usos) add(Linea(usoModeloChat(uso)))
                for (comando in h.catalogo.comandos) {
                    add(Linea("- ${textoPlanoChat(comando.para)}: ${compactarChat(comando.comando)}"))
                }
                for (limitacion in h.catalogo.limitaciones) add(Linea("- ${textoPlanoChat(limitacion)}"))
                if (h.perfil.notas.isNotBlank()) add(Linea("- ${textoPlanoChat(h.perfil.notas)}"))
                add(Linea("- Cómo se le escribe el encargo. $ENCARGO_HERRAMIENTA"))
            }))
        }
    }

    val activas = grupos.map { it.lineas.indices.toMutableSet() }
    val longitudes = grupos.map { grupo -> grupo.lineas.sumOf { it.texto.length + 1 } }.toMutableList()
    fun aporte(indice: Int): Int =
        if (activas[indice].isEmpty()) 0 else 2 + grupos[indice].titulo.length + longitudes[indice]

    var longitud = cabecera.length + grupos.indices.sumOf(::aporte)
    fun quitar(grupo: Int, linea: Int) {
        val anterior = aporte(grupo)
        activas[grupo].remove(linea)
        longitudes[grupo] -= grupos[grupo].lineas[linea].texto.length + 1
        longitud -= anterior - aporte(grupo)
    }

    val maximo = limite?.coerceAtLeast(0) ?: Int.MAX_VALUE
    val omitidas = mutableListOf<String>()
    val datosOmitidos = mutableListOf<String>()
    for (obligacion in listOf(Obligacion.SI_CONVIENE, Obligacion.PREFERENTEMENTE, Obligacion.SIEMPRE, null)) {
        for (grupo in grupos.indices.reversed()) {
            for (linea in grupos[grupo].lineas.indices.reversed()) {
                if (longitud <= maximo) break
                if (grupos[grupo].lineas[linea].obligacion == obligacion) {
                    quitar(grupo, linea)
                    val titulo = grupos[grupo].lineas[linea].titulo
                    if (titulo == null) datosOmitidos.add(grupos[grupo].titulo) else omitidas.add(titulo)
                }
            }
        }
    }
    fun listar(titulos: List<String>): String {
        val distintos = titulos.distinct()
        val primeros = distintos.take(5).joinToString(", ") { "«$it»" }
        return if (distintos.size > 5) "$primeros y ${distintos.size - 5} más" else primeros
    }
    fun avisarRecorte(titulo: String, quePaso: String, cantidad: Int) {
        avisos.add(AvisoArchivo(Aviso(
            Gravedad.ADVERTENCIA, CategoriaAviso.LIMITE, titulo, quePaso,
            "Ese destino usa un campo de instrucciones personalizadas con un límite de $maximo caracteres.",
            "Quita opciones que no necesites, márcalas como «Cuando convenga» para que salgan primero al recortar o exporta para otra IA.",
            LugarAviso.Archivo(ruta),
        ), cantidad))
    }
    if (omitidas.isNotEmpty()) avisarRecorte(
        "Se recortaron las reglas para chat", "Quedaron fuera reglas de ${listar(omitidas)}.", omitidas.size,
    )
    if (datosOmitidos.isNotEmpty()) avisarRecorte(
        "Se recortaron los datos para chat", "Quedaron fuera datos de ${listar(datosOmitidos)}.", datosOmitidos.size,
    )
    if (cabecera.length > maximo) {
        avisarRecorte("Se acortó el encabezado para chat", "El encabezado quedó cortado en la versión para chat.", 1)
        val corte = if (maximo > 0 && cabecera[maximo - 1].isHighSurrogate()) maximo - 1 else maximo
        return cabecera.take(corte)
    }
    return buildString {
        append(cabecera)
        for (i in grupos.indices) {
            if (activas[i].isEmpty()) continue
            append("\n\n")
            append(grupos[i].titulo)
            for (j in activas[i]) {
                append('\n')
                append(grupos[i].lineas[j].texto)
            }
        }
    }
}
