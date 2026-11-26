package ia.configurador.motor.generadores

import ia.configurador.motor.modelo.Herramienta
import ia.configurador.motor.modelo.Paso
import ia.configurador.motor.modelo.Sistema
import ia.configurador.motor.reglas.Aviso
import ia.configurador.motor.reglas.CategoriaAviso
import ia.configurador.motor.reglas.Gravedad
import ia.configurador.motor.reglas.LugarAviso

internal fun scriptBash(
    archivos: List<ArchivoGenerado>,
    herramientas: List<Herramienta>,
    guias: Set<String>,
    avisos: MutableList<AvisoArchivo>,
): String = buildString {
    appendLine($$"""
        #!/usr/bin/env bash
        set -euo pipefail
        raiz="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)"
        destino="${1:-.}"
        mkdir -p -- "$destino"

        copiar() {
            local origen="$raiz/$1" objetivo="$destino/$1" numero=2
            local salida="$objetivo"
            mkdir -p -- "$(dirname -- "$objetivo")"
            if [[ -e "$salida" || -L "$salida" ]]; then
                salida="$objetivo.nuevo"
                while [[ -e "$salida" || -L "$salida" ]]; do
                    salida="$objetivo.nuevo.$numero"
                    numero=$((numero + 1))
                done
                printf 'Se conserva %s. Se guarda %s.\n' "$objetivo" "$salida"
            fi
            (set -o noclobber; cat -- "$origen" > "$salida")
        }

        agregar_fragmento() {
            local archivo="$destino/CLAUDE.md" existente
            local linea
            linea="$(cat -- "$raiz/$1")"
            if [[ -L "$archivo" ]]; then
                printf 'Se conserva el enlace %s.\n' "$archivo"
                return
            fi
            if [[ -e "$archivo" ]]; then
                while IFS= read -r existente || [[ -n "$existente" ]]; do
                    if [[ "${existente%$'\r'}" == "$linea" ]]; then return; fi
                done < "$archivo"
            fi
            if [[ -s "$archivo" ]]; then printf '\n' >> "$archivo"; fi
            printf '%s\n' "$linea" >> "$archivo"
        }

        confirmar() {
            local respuesta
            read -r -p "$1 " respuesta || return 1
            [[ "$respuesta" == [sS] ]]
        }
    """.trimIndent())
    for (archivo in archivos) {
        val funcion = if (archivo.esFragmentoClaude()) "agregar_fragmento" else "copiar"
        appendLine("$funcion ${bashLiteral(archivo.ruta)}")
    }

    for (herramienta in herramientas) {
        for (fase in fases(herramienta)) {
            val pasos = fase.pasos.filter { it.sistema != Sistema.WINDOWS }
            if (pasos.isEmpty()) continue
            appendLine()
            // Se evalúa la presencia de una fase para el sistema antes de pedir confirmación.
            val aplica = pasos.map { condicionBash(it.sistema) }.distinct()
            val condicion = if ("true" in aplica) "true" else aplica.joinToString(" || ")
            appendLine("if $condicion; then")
            for (paso in pasos) {
                appendLine("    ${condicionBash(paso.sistema)} && printf '%s\\n' ${bashLiteral(paso.titulo)}")
            }
            appendLine("    if confirmar ${bashLiteral("¿${fase.accion} ${herramienta.nombre} ahora? [s/N]")}; then")
            for (paso in pasos) {
                appendLine("        if ${condicionBash(paso.sistema)}; then")
                val comandos = comandosPermitidos(herramienta, paso, "Bash", paso.comandos, guias, avisos)
                val nota = paso.nota.orEmpty()
                if (paso.loHaceElUsuario) {
                    val mensaje = nota.ifBlank { "Completar este paso antes de continuar." }
                    appendLine("            printf '%s\\n' ${bashLiteral("Lo hace la persona: $mensaje")}")
                    if (comandos.isNotEmpty()) {
                        appendLine("            if confirmar ${bashLiteral("¿Ejecutar «${paso.titulo}» ahora? [s/N]")}; then")
                        comandos.forEach { appendLine(it) }
                        appendLine("            fi")
                    }
                    appendLine("            read -r -p 'Se pulsa Intro al completar el paso. ' respuesta")
                } else {
                    if (comandos.isEmpty() && nota.isBlank()) appendLine("            :")
                    comandos.forEach { appendLine(it) }
                    if (nota.isNotBlank()) appendLine("            printf '%s\\n' ${bashLiteral(nota)}")
                }
                appendLine("        fi")
            }
            appendLine("    fi")
            appendLine("fi")
        }
    }
}

private fun condicionBash(sistema: Sistema): String = when (sistema) {
    Sistema.TODOS -> "true"
    Sistema.LINUX -> $$"""[[ "$(uname -s)" == Linux ]]"""
    Sistema.MACOS -> $$"""[[ "$(uname -s)" == Darwin ]]"""
    Sistema.WINDOWS -> "false"
}

internal fun scriptPowerShell(
    archivos: List<ArchivoGenerado>,
    herramientas: List<Herramienta>,
    guias: Set<String>,
    avisos: MutableList<AvisoArchivo>,
): String = buildString {
    // Windows PowerShell reconoce UTF-8 con BOM, incluidos los nombres y las preguntas.
    append('\uFEFF')
    appendLine($$"""
        param([string]$Destino = '.')
        $ErrorActionPreference = 'Stop'
        $Raiz = Split-Path -Parent $PSScriptRoot
        $Destino = $ExecutionContext.SessionState.Path.GetUnresolvedProviderPathFromPSPath($Destino)
        [void][IO.Directory]::CreateDirectory($Destino)

        function Copiar([string]$Ruta) {
            $Origen = Join-Path $Raiz $Ruta
            $Objetivo = Join-Path $Destino $Ruta
            [void][IO.Directory]::CreateDirectory([IO.Path]::GetDirectoryName($Objetivo))
            $Salida = $Objetivo
            if (Test-Path -LiteralPath $Salida) {
                $Salida = "$Objetivo.nuevo"
                $Numero = 2
                while (Test-Path -LiteralPath $Salida) {
                    $Salida = "$Objetivo.nuevo.$Numero"
                    $Numero++
                }
                Write-Host "Se conserva $Objetivo. Se guarda $Salida."
            }
            [IO.File]::Copy($Origen, $Salida, $false)
        }

        function Agregar-Fragmento([string]$Ruta) {
            $Archivo = Join-Path $Destino 'CLAUDE.md'
            $Linea = [IO.File]::ReadAllText((Join-Path $Raiz $Ruta)).TrimEnd([char[]]"`r`n")
            $Salto = [Environment]::NewLine
            if (Test-Path -LiteralPath $Archivo) {
                $Entrada = Get-Item -LiteralPath $Archivo -Force
                if ($Entrada.Attributes -band [IO.FileAttributes]::ReparsePoint) {
                    Write-Host "Se conserva el enlace $Archivo."
                    return
                }
                if ([IO.File]::ReadAllLines($Archivo) -ccontains $Linea) { return }
                if ($Entrada.Length -gt 0) { $Linea = $Salto + $Linea }
            }
            [IO.File]::AppendAllText($Archivo, $Linea + $Salto)
        }
    """.trimIndent())
    for (archivo in archivos) {
        val funcion = if (archivo.esFragmentoClaude()) "Agregar-Fragmento" else "Copiar"
        appendLine("$funcion ${psLiteral(archivo.ruta)}")
    }

    for (herramienta in herramientas) {
        for (fase in fases(herramienta)) {
            val pasos = fase.pasos.filter { it.sistema == Sistema.TODOS || it.sistema == Sistema.WINDOWS }
            if (pasos.isEmpty()) continue
            appendLine()
            for (paso in pasos) appendLine("Write-Host ${psLiteral(paso.titulo)}")
            val pregunta = psLiteral("¿${fase.accion} ${herramienta.nombre} ahora? [s/N]")
            appendLine("if ((Read-Host $pregunta) -ieq 's') {")
            for (paso in pasos) {
                val compatibles = if (paso.sistema == Sistema.TODOS) paso.comandos.filterNot(::tieneEntradaDeBash) else paso.comandos
                if (compatibles.size != paso.comandos.size) {
                    val aviso = avisoSinPowerShell(
                        herramienta, paso, paso.comandos.size - compatibles.size, guias,
                    )
                    avisos.add(aviso)
                    appendLine("    Write-Host ${psLiteral(aviso.aviso.mensaje + " " + aviso.aviso.comoSeArregla)}")
                }
                val comandos = comandosPermitidos(herramienta, paso, "PowerShell", compatibles, guias, avisos)
                val nota = paso.nota.orEmpty()
                if (paso.loHaceElUsuario) {
                    val mensaje = nota.ifBlank { "Completar este paso antes de continuar." }
                    appendLine("    Write-Host ${psLiteral("Lo hace la persona: $mensaje")}")
                    if (comandos.isNotEmpty()) {
                        val confirmacion = psLiteral("¿Ejecutar «${paso.titulo}» ahora? [s/N]")
                        appendLine("    if ((Read-Host $confirmacion) -ieq 's') {")
                    }
                }
                for (comando in comandos) {
                    appendLine($$"""    $global:LASTEXITCODE = 0""")
                    appendLine(comando)
                    appendLine($$"""    if ($LASTEXITCODE -ne 0) { throw "El comando terminó con el código $LASTEXITCODE." }""")
                }
                if (paso.loHaceElUsuario) {
                    if (comandos.isNotEmpty()) appendLine("    }")
                    appendLine("    [void](Read-Host 'Se pulsa Intro al completar el paso')")
                } else if (nota.isNotBlank()) {
                    appendLine("    Write-Host ${psLiteral(nota)}")
                }
            }
            appendLine("}")
        }
    }
}

private fun ArchivoGenerado.esFragmentoClaude(): Boolean =
    tipo == TipoArchivo.FRAGMENTO && ruta == "CLAUDE.md.fragmento"

private fun bashLiteral(texto: String): String = "'${texto.replace("'", "'\"'\"'")}'"
private fun psLiteral(texto: String): String = buildString {
    append('\'')
    for (caracter in texto) {
        if (caracter in "'‘’") append(caracter)
        append(caracter)
    }
    append('\'')
}

internal fun avisoSinPowerShell(
    h: Herramienta, paso: Paso, cantidad: Int, guias: Set<String>, enGuia: Boolean = false,
): AvisoArchivo = avisoInstalador(
    h, paso, if (enGuia) "La guía de PowerShell" else "El instalador de PowerShell", cantidad,
    if (cantidad == 1) "Ese comando es de Bash y no tiene versión para PowerShell."
    else "Esos comandos son de Bash y no tienen versión para PowerShell.",
    guias, enGuia,
)

private fun avisoInstalador(
    h: Herramienta, paso: Paso, origen: String, cantidad: Int, motivo: String, guias: Set<String>,
    enGuia: Boolean = false,
): AvisoArchivo {
    val guia = "instaladores/${h.id}.md"
    val solucion = when {
        enGuia -> "Consulta las instrucciones de instalación de «${h.nombre}» para Windows o completa el paso en Bash."
        guia in guias -> "Sigue ese paso a mano con $guia."
        else -> "Exporta con «Guía y scripts» e incluye $guia para seguir ese paso a mano."
    }
    val comandos = if (cantidad == 1) "un comando" else "$cantidad comandos"
    return AvisoArchivo(Aviso(
        Gravedad.INFORMACION, CategoriaAviso.INSTALADOR, "Paso de instalación incompleto",
        "$origen dejó fuera $comandos del paso «${paso.titulo}» de «${h.nombre}».",
        motivo, solucion, LugarAviso.Archivo(guia),
    ), cantidad)
}

private fun comandosPermitidos(
    h: Herramienta,
    paso: Paso,
    destino: String,
    comandos: List<String>,
    guias: Set<String>,
    avisos: MutableList<AvisoArchivo>,
): List<String> {
    val restringido = Regex("""\bsudo\b|\bcurl\b[^|]*\|[^\r\n]*(?:\bbash\b|\bsh\b)""", RegexOption.IGNORE_CASE)
    val (omitidos, permitidos) = comandos.partition { restringido.containsMatchIn(it) }
    if (omitidos.isNotEmpty()) {
        avisos.add(avisoInstalador(
            h, paso, "El instalador de $destino", omitidos.size,
            "Los instaladores nunca usan sudo ni ejecutan descargas sin leerlas.", guias,
        ))
    }
    return permitidos
}
