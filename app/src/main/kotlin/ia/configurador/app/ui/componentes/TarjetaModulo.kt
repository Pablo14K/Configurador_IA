package ia.configurador.app.ui.componentes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ia.configurador.app.ui.efectos.bordeVivo
import ia.configurador.app.ui.efectos.rebote
import ia.configurador.app.ui.tema.LocalEstiloVisual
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
    val animaciones = LocalEstiloVisual.current.animaciones
    val acentos = acentosTarjetaModulo()
    val interaccion = remember { MutableInteractionSource() }

    val alternarExpansion = {
        val nuevoEstado = !estaExpandida
        if (expandida == null) {
            expandidaInterna = nuevoEstado
        }
        onCambioExpandida?.invoke(nuevoEstado)
    }

    val tieneConflictos = cantidadConflictos > 0
    val estaActiva = opcionesActivas > 0
    val mostrarBordeVivo = estaExpandida && !tieneConflictos

    val colorSuperficie by animateColorAsState(
        targetValue = if (estaExpandida) {
            MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.90f)
        },
        animationSpec = if (animaciones) tween(durationMillis = 180) else snap(),
        label = "SuperficieTarjetaModulo",
    )
    val colorBorde by animateColorAsState(
        targetValue = when {
            tieneConflictos -> MaterialTheme.colorScheme.error.copy(alpha = 0.72f)
            estaActiva -> acentos[0].copy(alpha = 0.45f)
            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.80f)
        },
        animationSpec = if (animaciones) tween(durationMillis = 180) else snap(),
        label = "BordeTarjetaModulo",
    )
    val rotacionFlecha by animateFloatAsState(
        targetValue = if (estaExpandida) 180f else 0f,
        animationSpec = if (animaciones) tween(durationMillis = 200) else snap(),
        label = "RotacionFlechaModulo",
    )

    val textoActivas = when (opcionesActivas) {
        0 -> "Sin opciones activas"
        1 -> "1 opción activa"
        else -> "$opcionesActivas opciones activas"
    }
    val forma = Formas.tarjetaDestacada
    val colorError = MaterialTheme.colorScheme.error

    Surface(
        shape = forma,
        color = colorSuperficie,
        border = if (mostrarBordeVivo) {
            null
        } else {
            BorderStroke(
                width = if (tieneConflictos) 1.5.dp else 1.dp,
                color = colorBorde,
            )
        },
        modifier = modifier
            .fillMaxWidth()
            .rebote(interaccion)
            .bordeVivo(forma = forma, ancho = 1.8.dp, activo = mostrarBordeVivo)
            .animateContentSize(
                animationSpec = if (animaciones) tween(durationMillis = 220) else snap(),
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawWithCache {
                    val anchoFranja = 4.dp.toPx()
                    val margenVertical = 14.dp.toPx()
                    val radioFranja = CornerRadius(anchoFranja / 2f, anchoFranja / 2f)
                    val colorGlow = when {
                        tieneConflictos -> colorError.copy(alpha = 0.10f)
                        estaExpandida -> acentos[0].copy(alpha = 0.12f)
                        estaActiva -> acentos[0].copy(alpha = 0.08f)
                        else -> Color.Transparent
                    }
                    val brillo = Brush.radialGradient(
                        colors = listOf(colorGlow, Color.Transparent),
                        center = Offset(34.dp.toPx(), 32.dp.toPx()),
                        radius = 110.dp.toPx(),
                    )
                    val franja = when {
                        tieneConflictos -> Brush.verticalGradient(
                            colors = listOf(colorError.copy(alpha = 0.85f), colorError.copy(alpha = 0.45f)),
                        )
                        estaActiva || estaExpandida -> Brush.verticalGradient(
                            colors = acentos.map { it.copy(alpha = if (estaExpandida) 0.90f else 0.78f) },
                        )
                        else -> null
                    }

                    onDrawBehind {
                        if (colorGlow != Color.Transparent) {
                            drawRect(brush = brillo)
                        }
                        if (franja != null) {
                            val altoFranja = (size.height - margenVertical * 2f).coerceAtLeast(8.dp.toPx())
                            drawRoundRect(
                                brush = franja,
                                topLeft = Offset(0f, (size.height - altoFranja) / 2f),
                                size = Size(anchoFranja, altoFranja),
                                cornerRadius = radioFranja,
                            )
                        }
                    }
                },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .clip(forma)
                    .clickable(
                        interactionSource = interaccion,
                        indication = LocalIndication.current,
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
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f))
                        .border(
                            width = 1.dp,
                            color = if (tieneConflictos) {
                                MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
                            } else {
                                acentos[0].copy(alpha = if (estaActiva || estaExpandida) 0.45f else 0.20f)
                            },
                            shape = Formas.campo,
                        ),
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
                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.92f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f)
                            },
                            colorTexto = if (opcionesActivas > 0) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )

                        if (tieneConflictos) {
                            InsigniaConflictos(cantidadConflictos)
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
                enter = if (animaciones) expandVertically(tween(220)) + fadeIn(tween(180)) else EnterTransition.None,
                exit = if (animaciones) shrinkVertically(tween(180)) + fadeOut(tween(140)) else ExitTransition.None,
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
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
internal fun InsigniaConflictos(cantidad: Int) {
    InsigniaEstadoModulo(
        texto = if (cantidad == 1) "1 conflicto" else "$cantidad conflictos",
        icono = Icons.Outlined.WarningAmber,
        descripcionIcono = "Conflicto detectado",
        colorFondo = MaterialTheme.colorScheme.errorContainer,
        colorTexto = MaterialTheme.colorScheme.onErrorContainer,
    )
}

@Composable
private fun InsigniaEstadoModulo(
    texto: String,
    colorFondo: Color,
    colorTexto: Color,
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

@Composable
private fun acentosTarjetaModulo(): List<Color> {
    val acentos = LocalEstiloVisual.current.acentos
    val esquema = MaterialTheme.colorScheme
    return remember(acentos, esquema.primary, esquema.secondary, esquema.tertiary) {
        when {
            acentos.isEmpty() -> listOf(esquema.primary, esquema.secondary, esquema.tertiary)
            acentos.size == 1 -> listOf(acentos[0], esquema.tertiary)
            else -> acentos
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
