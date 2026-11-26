package ia.configurador.app.ui.componentes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ia.configurador.app.ui.tema.TemaConfigurador

/** Archivo generado listo para mostrar en la vista previa. */
data class ArchivoVistaPrevia(
    val ruta: String,
    val contenido: String,
    val tokensEstimados: Int,
    val etiqueta: String = ruta.substringAfterLast('/').ifBlank { ruta },
    val binario: Boolean = false,
)

/**
 * Visor de archivos del .zip con pestañas desplazables, contador de tokens estimados,
 * contenido monoespaciado seleccionable con scroll y acción «Copiar».
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VistaPreviaArchivo(
    archivos: List<ArchivoVistaPrevia>,
    indiceSeleccionado: Int,
    onSeleccionarArchivo: (Int) -> Unit,
    onCopiar: (ArchivoVistaPrevia) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (archivos.isEmpty()) {
        EstadoVacio(
            icono = Icons.Outlined.Description,
            titulo = "Sin archivos para mostrar",
            mensaje = "Elige al menos una opción o un destino para ver la vista previa.",
            modifier = modifier,
        )
        return
    }

    val indiceSeguro = indiceSeleccionado.coerceIn(0, archivos.lastIndex)
    val archivoActual = archivos[indiceSeguro]

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val alturaAcotada = constraints.hasBoundedHeight

        Column(
            modifier = if (alturaAcotada) Modifier.fillMaxSize() else Modifier.fillMaxWidth(),
        ) {
            PrimaryScrollableTabRow(
                selectedTabIndex = indiceSeguro,
                modifier = Modifier.fillMaxWidth(),
                edgePadding = Espacio.md,
            ) {
                archivos.forEachIndexed { indice, archivo ->
                    Tab(
                        selected = indice == indiceSeguro,
                        onClick = { onSeleccionarArchivo(indice) },
                        text = {
                            Text(
                                text = archivo.etiqueta,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Espacio.md, vertical = Espacio.sm),
                verticalArrangement = Arrangement.spacedBy(Espacio.sm),
            ) {
                Text(
                    text = archivoActual.ruta,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = FontFamily.Monospace,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = Formas.pildora,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Text(
                            text = if (archivoActual.binario) "Archivo binario" else "~${archivoActual.tokensEstimados} tokens",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(
                                horizontal = Espacio.sm,
                                vertical = Espacio.xs,
                            ),
                        )
                    }

                    FilledTonalButton(
                        onClick = { onCopiar(archivoActual) },
                        enabled = !archivoActual.binario,
                        modifier = Modifier.heightIn(min = Espacio.toqueMinimo),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier
                                .padding(end = Espacio.sm)
                                .size(18.dp),
                        )
                        Text("Copiar")
                    }
                }
            }

            val modificadorVisor = if (alturaAcotada) {
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
            } else {
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 200.dp, max = 420.dp)
            }

            Surface(
                shape = Formas.tarjeta,
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = modificadorVisor
                    .padding(horizontal = Espacio.md)
                    .padding(bottom = Espacio.md),
            ) {
                key(indiceSeguro) {
                    val scrollEstado = rememberScrollState()
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(scrollEstado)
                            .padding(Espacio.md),
                    ) {
                        SelectionContainer {
                            Text(
                                text = archivoActual.contenido,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    lineHeight = 20.sp,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 520)
@Composable
private fun VistaPreviaArchivoPreview() {
    TemaConfigurador(colorDinamico = false) {
        val archivos = listOf(
            ArchivoVistaPrevia(
                ruta = ".claude/skills/mi_configuracion/SKILL.md",
                tokensEstimados = 420,
                contenido = """
                    ---
                    name: mi_configuracion
                    description: Reglas de trabajo para el proyecto.
                    ---

                    # Mi configuración

                    > Estas reglas ordenan la forma de trabajo del agente; no reemplazan las políticas ni la seguridad del proveedor.

                    ## 1. Revisión y pruebas

                    - **Siempre:** Se realiza una revisión adversarial del diff completo antes de entregar.
                    - **Siempre:** Cada prueba se verifica en las dos direcciones.
                """.trimIndent(),
            ),
            ArchivoVistaPrevia(
                ruta = ".claude/skills/mi_configuracion/herramientas/codex.md",
                tokensEstimados = 285,
                contenido = """
                    # Codex CLI

                    - Código chico o mediano: `gpt-6.2-sol` (`high`).
                    - Cambios grandes: `gpt-6.2-sol` (`xhigh`).
                    - Sin red en su sandbox; no hace commit.
                """.trimIndent(),
            ),
            ArchivoVistaPrevia(
                ruta = "LEEME.md",
                tokensEstimados = 190,
                contenido = "# Cómo instalar tu configuración\n\n1. Descomprime el .zip en la raíz del proyecto.\n2. Pide al agente que lea INSTALAR.md.",
            ),
        )
        var indice by remember { mutableIntStateOf(0) }

        Surface(color = MaterialTheme.colorScheme.background) {
            VistaPreviaArchivo(
                archivos = archivos,
                indiceSeleccionado = indice,
                onSeleccionarArchivo = { indice = it },
                onCopiar = {},
                modifier = Modifier.height(520.dp),
            )
        }
    }
}
