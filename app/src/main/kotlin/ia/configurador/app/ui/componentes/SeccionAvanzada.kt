package ia.configurador.app.ui.componentes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ia.configurador.app.ui.tema.TemaConfigurador

@Composable
fun SeccionAvanzada(
    titulo: String = "Opciones avanzadas",
    descripcion: String,
    cantidad: Int,
    activas: Int,
    expandida: Boolean,
    onCambioExpandida: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    contenido: @Composable ColumnScope.() -> Unit,
) {
    val rotacionFlecha by animateFloatAsState(
        targetValue = if (expandida) 180f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "RotacionFlechaAvanzada",
    )
    val opciones = if (cantidad == 1) "1 opción" else "$cantidad opciones"
    val seleccionadas = if (activas == 1) "1 activa" else "$activas activas"

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = Formas.campo,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Espacio.toqueMinimo)
                    .clip(Formas.campo)
                    .clickable(
                        role = Role.Button,
                        onClickLabel = if (expandida) "Plegar" else "Desplegar",
                        onClick = { onCambioExpandida(!expandida) },
                    )
                    .semantics(mergeDescendants = true) {
                        stateDescription = if (expandida) "desplegado" else "plegado"
                    }
                    .padding(Espacio.sm),
                verticalArrangement = Arrangement.spacedBy(Espacio.xs),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Espacio.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Tune,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = titulo,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "$opciones · $seleccionadas",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(
                        imageVector = Icons.Filled.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.rotate(rotacionFlecha),
                    )
                }
                Text(
                    text = descripcion,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            AnimatedVisibility(
                visible = expandida,
                enter = expandVertically(tween(220)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(180)) + fadeOut(tween(140)),
            ) {
                Column {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(Espacio.sm),
                        verticalArrangement = Arrangement.spacedBy(Espacio.sm),
                        content = contenido,
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun VistaPreviaSeccionAvanzada() {
    TemaConfigurador(colorDinamico = false) {
        var expandida by remember { mutableStateOf(true) }
        Surface(color = MaterialTheme.colorScheme.background) {
            SeccionAvanzada(
                descripcion = "Ajustes de umbrales, archivos y comandos.",
                cantidad = 1,
                activas = 1,
                expandida = expandida,
                onCambioExpandida = { expandida = it },
                modifier = Modifier.padding(Espacio.md),
            ) {
                FilaNumero(
                    titulo = "Umbral de contexto",
                    ayuda = "Avisa cuando el contexto supera el umbral.",
                    valor = 200,
                    minimo = 50,
                    maximo = 500,
                    unidad = "mil tokens",
                    onCambio = {},
                )
            }
        }
    }
}
