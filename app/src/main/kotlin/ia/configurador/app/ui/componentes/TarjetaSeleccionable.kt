package ia.configurador.app.ui.componentes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ia.configurador.app.ui.tema.TemaConfigurador

/** Indica si la tarjeta forma parte de una elección única o de una múltiple. */
enum class ModoSeleccion {
    UNICA,
    MULTIPLE,
}

/**
 * Tarjeta grande seleccionable para elegir la IA principal o los objetivos del asistente.
 * Muestra borde destacado y marca de verificación cuando está seleccionada.
 */
@Composable
fun TarjetaSeleccionable(
    titulo: String,
    descripcion: String,
    icono: ImageVector,
    seleccionada: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    modo: ModoSeleccion = ModoSeleccion.UNICA,
    etiqueta: String? = null,
    habilitada: Boolean = true,
    accionSecundaria: Pair<String, () -> Unit>? = null,
) {
    val colorFondo by animateColorAsState(
        targetValue = when {
            !habilitada -> MaterialTheme.colorScheme.surfaceContainerLowest
            seleccionada -> MaterialTheme.colorScheme.primaryContainer
            else -> MaterialTheme.colorScheme.surfaceContainerLow
        },
        animationSpec = tween(durationMillis = 180),
        label = "FondoTarjetaSeleccionable",
    )
    val colorBorde by animateColorAsState(
        targetValue = when {
            !habilitada -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            seleccionada -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.outlineVariant
        },
        animationSpec = tween(durationMillis = 180),
        label = "BordeTarjetaSeleccionable",
    )
    val colorFondoIcono by animateColorAsState(
        targetValue = when {
            !habilitada -> MaterialTheme.colorScheme.surfaceContainerHigh
            seleccionada -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.surfaceContainerHigh
        },
        animationSpec = tween(durationMillis = 180),
        label = "FondoIconoSeleccionable",
    )
    val colorIcono by animateColorAsState(
        targetValue = when {
            !habilitada -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
            seleccionada -> MaterialTheme.colorScheme.onPrimary
            else -> MaterialTheme.colorScheme.primary
        },
        animationSpec = tween(durationMillis = 180),
        label = "TinteIconoSeleccionable",
    )

    val colorTitulo = when {
        !habilitada -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
        seleccionada -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }
    val colorDescripcion = when {
        !habilitada -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
        seleccionada -> MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val modificadorInteraccion = when (modo) {
        ModoSeleccion.UNICA -> Modifier.selectable(
            selected = seleccionada,
            enabled = habilitada,
            role = Role.RadioButton,
            onClick = onClick,
        )
        ModoSeleccion.MULTIPLE -> Modifier.toggleable(
            value = seleccionada,
            enabled = habilitada,
            role = Role.Checkbox,
            onValueChange = { onClick() },
        )
    }

    val forma = Formas.tarjetaDestacada

    Surface(
        shape = forma,
        color = colorFondo,
        border = BorderStroke(
            width = if (seleccionada) 2.dp else 1.dp,
            color = colorBorde,
        ),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .clip(forma)
            .then(modificadorInteraccion)
            .semantics(mergeDescendants = true) {
                contentDescription = buildString {
                    append(titulo)
                    if (!etiqueta.isNullOrBlank()) {
                        append(", ")
                        append(etiqueta)
                    }
                    append(". ")
                    append(descripcion)
                    append(if (seleccionada) ". Seleccionada" else ". Sin seleccionar")
                }
            },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Espacio.md),
            horizontalArrangement = Arrangement.spacedBy(Espacio.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(Formas.campo)
                    .background(colorFondoIcono),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icono,
                    contentDescription = null,
                    tint = colorIcono,
                    modifier = Modifier.size(24.dp),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Espacio.xs),
            ) {
                if (!etiqueta.isNullOrBlank()) {
                    Surface(
                        shape = Formas.pildora,
                        color = if (seleccionada) {
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        },
                    ) {
                        Text(
                            text = etiqueta,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (seleccionada) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            },
                            modifier = Modifier.padding(
                                horizontal = Espacio.sm,
                                vertical = 2.dp,
                            ),
                        )
                    }
                }
                Text(
                    text = titulo,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colorTitulo,
                )
                Text(
                    text = descripcion,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorDescripcion,
                )
                if (accionSecundaria != null) {
                    TextButton(
                        onClick = accionSecundaria.second,
                        enabled = habilitada,
                        contentPadding = PaddingValues(horizontal = Espacio.xs),
                    ) { Text(accionSecundaria.first) }
                }
            }

            IndicadorSeleccion(
                seleccionada = seleccionada,
                modo = modo,
                habilitada = habilitada,
            )
        }
    }
}

@Composable
private fun IndicadorSeleccion(
    seleccionada: Boolean,
    modo: ModoSeleccion,
    habilitada: Boolean,
) {
    val formaIndicador = when (modo) {
        ModoSeleccion.UNICA -> CircleShape
        ModoSeleccion.MULTIPLE -> RoundedCornerShape(6.dp)
    }
    val fondoIndicador by animateColorAsState(
        targetValue = when {
            !seleccionada -> Color.Transparent
            !habilitada -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.24f)
            else -> MaterialTheme.colorScheme.primary
        },
        animationSpec = tween(durationMillis = 160),
        label = "FondoIndicadorSeleccion",
    )
    val bordeIndicador by animateColorAsState(
        targetValue = when {
            !habilitada -> MaterialTheme.colorScheme.outline.copy(alpha = 0.38f)
            seleccionada -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.outline
        },
        animationSpec = tween(durationMillis = 160),
        label = "BordeIndicadorSeleccion",
    )

    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(formaIndicador)
            .background(fondoIndicador)
            .border(width = 1.5.dp, color = bordeIndicador, shape = formaIndicador),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedVisibility(
            visible = seleccionada,
            enter = fadeIn(tween(150)) + scaleIn(tween(150), initialScale = 0.7f),
            exit = fadeOut(tween(120)) + scaleOut(tween(120), targetScale = 0.7f),
        ) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun VistaPreviaTarjetaSeleccionable() {
    TemaConfigurador(colorDinamico = false) {
        var iaElegida by remember { mutableStateOf("claude") }
        var precisionActiva by remember { mutableStateOf(true) }
        var ahorroActivo by remember { mutableStateOf(false) }

        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Espacio.md),
                verticalArrangement = Arrangement.spacedBy(Espacio.sm),
            ) {
                Text(
                    text = "Elige la IA que vas a usar",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TarjetaSeleccionable(
                    titulo = "Claude Code",
                    descripcion = "Genera una skill lista para .claude/skills/ y su línea para CLAUDE.md.",
                    icono = Icons.Outlined.SmartToy,
                    seleccionada = iaElegida == "claude",
                    modo = ModoSeleccion.UNICA,
                    etiqueta = "SKILL.md",
                    onClick = { iaElegida = "claude" },
                )
                TarjetaSeleccionable(
                    titulo = "Codex CLI",
                    descripcion = "Arma AGENTS.md en la raíz del proyecto con el modelo que indiques.",
                    icono = Icons.Outlined.Code,
                    seleccionada = iaElegida == "codex",
                    modo = ModoSeleccion.UNICA,
                    onClick = { iaElegida = "codex" },
                )
                Text(
                    text = "Combina tus objetivos",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = Espacio.sm),
                )
                TarjetaSeleccionable(
                    titulo = "Máxima precisión",
                    descripcion = "Revisión adversarial, evidencia con archivo:línea y pruebas en dos direcciones.",
                    icono = Icons.Outlined.Verified,
                    seleccionada = precisionActiva,
                    modo = ModoSeleccion.MULTIPLE,
                    onClick = { precisionActiva = !precisionActiva },
                )
                TarjetaSeleccionable(
                    titulo = "Gastar menos",
                    descripcion = "Delega lo mecánico a modelos económicos y avisa antes de consumir de más.",
                    icono = Icons.Outlined.Speed,
                    seleccionada = ahorroActivo,
                    modo = ModoSeleccion.MULTIPLE,
                    onClick = { ahorroActivo = !ahorroActivo },
                )
            }
        }
    }
}
