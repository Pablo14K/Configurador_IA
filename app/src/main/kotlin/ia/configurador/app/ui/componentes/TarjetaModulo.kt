package ia.configurador.app.ui.componentes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Verified
import androidx.compose.material.icons.outlined.WarningAmber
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ia.configurador.app.ui.tema.TemaConfigurador

/**
 * Tarjeta expandible de módulo que resume cuántas opciones tiene activas,
 * si presenta conflictos y despliega sus filas de configuración.
 */
@Composable
fun TarjetaModulo(
    titulo: String,
    descripcion: String,
    icono: ImageVector,
    opcionesActivas: Int,
    modifier: Modifier = Modifier,
    cantidadConflictos: Int = 0,
    expandidaInicialmente: Boolean = false,
    expandida: Boolean? = null,
    onCambioExpandida: ((Boolean) -> Unit)? = null,
    contenido: @Composable ColumnScope.() -> Unit,
) {
    var expandidaInterna by remember { mutableStateOf(expandidaInicialmente) }
    val estaExpandida = expandida ?: expandidaInterna

    val alternarExpansion = {
        val nuevoEstado = !estaExpandida
        if (expandida == null) {
            expandidaInterna = nuevoEstado
        }
        onCambioExpandida?.invoke(nuevoEstado)
    }

    val tieneConflictos = cantidadConflictos > 0
    val colorBorde by animateColorAsState(
        targetValue = when {
            tieneConflictos -> MaterialTheme.colorScheme.error.copy(alpha = 0.65f)
            estaExpandida -> MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
            else -> MaterialTheme.colorScheme.outlineVariant
        },
        animationSpec = tween(durationMillis = 180),
        label = "BordeTarjetaModulo",
    )
    val rotacionFlecha by animateFloatAsState(
        targetValue = if (estaExpandida) 180f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "RotacionFlechaModulo",
    )

    val textoActivas = when (opcionesActivas) {
        0 -> "Sin opciones activas"
        1 -> "1 opción activa"
        else -> "$opcionesActivas opciones activas"
    }
    val textoConflictos = when (cantidadConflictos) {
        1 -> "1 conflicto"
        else -> "$cantidadConflictos conflictos"
    }

    val forma = Formas.tarjetaDestacada

    Surface(
        shape = forma,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (tieneConflictos || estaExpandida) 1.5.dp else 1.dp,
            color = colorBorde,
        ),
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = tween(durationMillis = 220)),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .clip(forma)
                    .clickable(
                        role = Role.Button,
                        onClickLabel = if (estaExpandida) "Contraer $titulo" else "Expandir $titulo",
                        onClick = { alternarExpansion() },
                    )
                    .semantics(mergeDescendants = true) {
                        stateDescription = if (estaExpandida) "Expandido" else "Contraído"
                    }
                    .padding(Espacio.md),
                horizontalArrangement = Arrangement.spacedBy(Espacio.md),
                verticalAlignment = Alignment.Top,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(Formas.campo)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icono,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(24.dp),
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(Espacio.xs),
                ) {
                    Text(
                        text = titulo,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = descripcion,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = if (estaExpandida) 4 else 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(Espacio.sm),
                        verticalArrangement = Arrangement.spacedBy(Espacio.xs),
                        modifier = Modifier.padding(top = Espacio.xs),
                    ) {
                        InsigniaEstadoModulo(
                            texto = textoActivas,
                            colorFondo = if (opcionesActivas > 0) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            colorTexto = if (opcionesActivas > 0) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )

                        if (tieneConflictos) {
                            InsigniaEstadoModulo(
                                texto = textoConflictos,
                                icono = Icons.Outlined.WarningAmber,
                                descripcionIcono = "Conflicto detectado",
                                colorFondo = MaterialTheme.colorScheme.errorContainer,
                                colorTexto = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.size(Espacio.toqueMinimo),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.ExpandMore,
                        contentDescription = if (estaExpandida) {
                            "Contraer módulo $titulo"
                        } else {
                            "Expandir módulo $titulo"
                        },
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.rotate(rotacionFlecha),
                    )
                }
            }

            AnimatedVisibility(
                visible = estaExpandida,
                enter = expandVertically(tween(220)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(180)) + fadeOut(tween(140)),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(Espacio.md),
                        verticalArrangement = Arrangement.spacedBy(Espacio.md),
                        content = contenido,
                    )
                }
            }
        }
    }
}

@Composable
private fun InsigniaEstadoModulo(
    texto: String,
    colorFondo: androidx.compose.ui.graphics.Color,
    colorTexto: androidx.compose.ui.graphics.Color,
    icono: ImageVector? = null,
    descripcionIcono: String? = null,
) {
    Surface(
        shape = Formas.pildora,
        color = colorFondo,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Espacio.sm, vertical = Espacio.xs),
            horizontalArrangement = Arrangement.spacedBy(Espacio.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icono != null) {
                Icon(
                    imageVector = icono,
                    contentDescription = descripcionIcono,
                    tint = colorTexto,
                    modifier = Modifier.size(14.dp),
                )
            }
            Text(
                text = texto,
                style = MaterialTheme.typography.labelSmall,
                color = colorTexto,
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun VistaPreviaTarjetaModulo() {
    TemaConfigurador(colorDinamico = false) {
        var revisionAdversarial by remember { mutableStateOf(true) }
        var pruebaDosDirecciones by remember { mutableStateOf(true) }

        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Espacio.md),
                verticalArrangement = Arrangement.spacedBy(Espacio.md),
            ) {
                TarjetaModulo(
                    titulo = "Calidad",
                    descripcion = "Cómo revisa la IA cada cambio antes de dar una tarea por terminada.",
                    icono = Icons.Outlined.Verified,
                    opcionesActivas = 2,
                    cantidadConflictos = 1,
                    expandidaInicialmente = true,
                ) {
                    FilaInterruptor(
                        titulo = "Revisión adversarial obligatoria",
                        ayuda = "Pide revisar todo el diff buscando fallos antes de dar la entrega por lista.",
                        activada = revisionAdversarial,
                        onCambio = { revisionAdversarial = it },
                        mostrarObligacion = true,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    FilaInterruptor(
                        titulo = "Prueba en las dos direcciones",
                        ayuda = "Comprueba que la prueba falle sin el cambio y pase cuando el arreglo está aplicado.",
                        activada = pruebaDosDirecciones,
                        onCambio = { pruebaDosDirecciones = it },
                    )
                }

                TarjetaModulo(
                    titulo = "Delegación",
                    descripcion = "Cuándo reparte trabajo a otros agentes o herramientas y con qué límites.",
                    icono = Icons.Outlined.Groups,
                    opcionesActivas = 3,
                    cantidadConflictos = 0,
                    expandidaInicialmente = false,
                ) {
                    Text(
                        text = "Opciones del módulo de delegación",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }
}
