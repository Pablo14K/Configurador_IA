package ia.configurador.app.ui.componentes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import ia.configurador.app.datos.TemaVisual
import ia.configurador.app.ui.efectos.bordeVivo
import ia.configurador.app.ui.efectos.entradaTema
import ia.configurador.app.ui.efectos.rebote
import ia.configurador.app.ui.efectos.toqueTema
import ia.configurador.app.ui.tema.LocalEstiloVisual
import ia.configurador.app.ui.tema.TemaConfigurador
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.sin

private val CurvaExpansionClaude = CubicBezierEasing(0.22f, 0.61f, 0.36f, 1f)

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
    val estilo = LocalEstiloVisual.current
    val animaciones = estilo.animaciones
    val enInspeccion = LocalInspectionMode.current
    val acentos = acentosTarjetaModulo()
    val interaccion = remember { MutableInteractionSource() }
    val brilloSuperficie = if (estilo.oscuro) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.surface
    }

    val alternarExpansion = {
        val nuevoEstado = !estaExpandida
        if (expandida == null) {
            expandidaInterna = nuevoEstado
        }
        onCambioExpandida?.invoke(nuevoEstado)
    }

    var eraExpandida by remember { mutableStateOf(estaExpandida) }
    val pulsoExpansion = remember { Animatable(1f) }
    LaunchedEffect(estaExpandida, animaciones, enInspeccion) {
        if (estaExpandida && !eraExpandida && animaciones && !enInspeccion) {
            pulsoExpansion.snapTo(0f)
            pulsoExpansion.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = when (estilo.visual) {
                        TemaVisual.NORMAL -> 240
                        TemaVisual.CODEX -> 240
                        TemaVisual.CLAUDE -> 340
                        TemaVisual.GEMINI -> 300
                    },
                    easing = LinearEasing,
                ),
            )
        } else if (!animaciones || !estaExpandida) {
            pulsoExpansion.snapTo(1f)
        }
        eraExpandida = estaExpandida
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
        animationSpec = if (animaciones) {
            when (estilo.visual) {
                TemaVisual.NORMAL -> spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium)
                TemaVisual.CODEX -> tween(durationMillis = 180, easing = LinearEasing)
                TemaVisual.CLAUDE -> tween(durationMillis = 300, easing = CurvaExpansionClaude)
                TemaVisual.GEMINI -> tween(durationMillis = 240, easing = FastOutSlowInEasing)
            }
        } else {
            snap()
        },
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
            .entradaTema()
            .rebote(interaccion)
            .bordeVivo(forma = forma, ancho = 1.8.dp, activo = mostrarBordeVivo),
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
                    .toqueTema(interaccion)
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
                        modifier = Modifier.animateContentSize(
                            animationSpec = if (animaciones) {
                                when (estilo.visual) {
                                    TemaVisual.NORMAL -> spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow)
                                    TemaVisual.CODEX -> tween(durationMillis = 180, easing = LinearEasing)
                                    TemaVisual.CLAUDE -> tween(durationMillis = 300, easing = CurvaExpansionClaude)
                                    TemaVisual.GEMINI -> tween(durationMillis = 240, easing = FastOutSlowInEasing)
                                }
                            } else {
                                snap()
                            },
                        ),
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
                enter = entradaExpansionModulo(estilo.visual, animaciones),
                exit = salidaExpansionModulo(estilo.visual, animaciones),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .drawWithCache {
                            if (size.width <= 0f || size.height <= 0f) {
                                return@drawWithCache onDrawWithContent { drawContent() }
                            }

                            val c0 = acentos[0]
                            val c1 = acentos[1 % acentos.size]
                            val c2 = acentos[2 % acentos.size]
                            val altoRastroCodex = 18.dp.toPx()
                            val brushCodex = Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    c0.copy(alpha = 0.22f),
                                    c1.copy(alpha = 0.42f),
                                ),
                                startY = 0f,
                                endY = altoRastroCodex,
                            )

                            val brushClaude = Brush.verticalGradient(
                                colors = listOf(
                                    c0.copy(alpha = 0.12f),
                                    c1.copy(alpha = 0.05f),
                                    Color.Transparent,
                                ),
                            )

                            val anchoBandaGemini = max(size.width * 0.40f, 96.dp.toPx())
                            val margenDiag = size.height * 0.35f
                            val anchoTotalGemini = anchoBandaGemini + margenDiag * 2f
                            val brushGemini = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    c0.copy(alpha = 0.14f),
                                    brilloSuperficie.copy(alpha = 0.26f),
                                    c2.copy(alpha = 0.14f),
                                    Color.Transparent,
                                ),
                                start = Offset(margenDiag, 0f),
                                end = Offset(margenDiag + anchoBandaGemini, size.height * 0.35f),
                            )

                            onDrawWithContent {
                                drawContent()
                                val p = pulsoExpansion.value
                                if (!animaciones || enInspeccion || p >= 0.999f) return@onDrawWithContent

                                val envolvente = sin(p * PI.toFloat()).coerceIn(0f, 1f)
                                clipRect {
                                    when (estilo.visual) {
                                        TemaVisual.CODEX -> {
                                            val yBarrido = size.height * p
                                            translate(left = 0f, top = yBarrido - altoRastroCodex) {
                                                drawRect(
                                                    brush = brushCodex,
                                                    topLeft = Offset.Zero,
                                                    size = Size(size.width, altoRastroCodex),
                                                    alpha = envolvente,
                                                )
                                            }
                                            drawLine(
                                                color = c1.copy(alpha = 0.75f * envolvente),
                                                start = Offset(0f, yBarrido),
                                                end = Offset(size.width, yBarrido),
                                                strokeWidth = 1.5.dp.toPx(),
                                            )
                                        }

                                        TemaVisual.CLAUDE -> {
                                            drawRect(
                                                brush = brushClaude,
                                                alpha = envolvente * 0.85f,
                                            )
                                        }

                                        TemaVisual.GEMINI -> {
                                            val recorrido = size.width + anchoTotalGemini * 2f
                                            val dx = -anchoTotalGemini + p * recorrido
                                            translate(left = dx, top = 0f) {
                                                drawRect(
                                                    brush = brushGemini,
                                                    topLeft = Offset.Zero,
                                                    size = Size(anchoTotalGemini, size.height),
                                                    alpha = envolvente,
                                                )
                                            }
                                        }

                                        TemaVisual.NORMAL -> Unit
                                    }
                                }
                            }
                        },
                ) {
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

private fun entradaExpansionModulo(visual: TemaVisual, animaciones: Boolean): EnterTransition {
    if (!animaciones) return EnterTransition.None
    return when (visual) {
        TemaVisual.NORMAL ->
            expandVertically(
                animationSpec = spring(
                    dampingRatio = 0.75f,
                    stiffness = Spring.StiffnessMediumLow,
                    visibilityThreshold = IntSize(1, 1),
                ),
                expandFrom = Alignment.Top,
            ) + fadeIn(tween(durationMillis = 180))

        TemaVisual.CODEX ->
            expandVertically(
                animationSpec = tween(durationMillis = 220, easing = LinearEasing),
                expandFrom = Alignment.Top,
            ) + fadeIn(tween(durationMillis = 130, easing = LinearEasing))

        TemaVisual.CLAUDE ->
            expandVertically(
                animationSpec = tween(durationMillis = 340, easing = CurvaExpansionClaude),
                expandFrom = Alignment.Top,
            ) + fadeIn(tween(durationMillis = 320, easing = CurvaExpansionClaude))

        TemaVisual.GEMINI ->
            expandVertically(
                animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                expandFrom = Alignment.Top,
            ) + scaleIn(
                animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                initialScale = 0.96f,
                transformOrigin = TransformOrigin(0.5f, 0f),
            ) + fadeIn(tween(durationMillis = 220))
    }
}

private fun salidaExpansionModulo(visual: TemaVisual, animaciones: Boolean): ExitTransition {
    if (!animaciones) return ExitTransition.None
    return when (visual) {
        TemaVisual.NORMAL ->
            shrinkVertically(
                animationSpec = spring(
                    dampingRatio = 0.90f,
                    stiffness = Spring.StiffnessMedium,
                    visibilityThreshold = IntSize(1, 1),
                ),
                shrinkTowards = Alignment.Top,
            ) + fadeOut(tween(durationMillis = 140))

        TemaVisual.CODEX ->
            shrinkVertically(
                animationSpec = tween(durationMillis = 170, easing = LinearEasing),
                shrinkTowards = Alignment.Top,
            ) + fadeOut(tween(durationMillis = 120, easing = LinearEasing))

        TemaVisual.CLAUDE ->
            shrinkVertically(
                animationSpec = tween(durationMillis = 260, easing = CurvaExpansionClaude),
                shrinkTowards = Alignment.Top,
            ) + fadeOut(tween(durationMillis = 220, easing = CurvaExpansionClaude))

        TemaVisual.GEMINI ->
            shrinkVertically(
                animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                shrinkTowards = Alignment.Top,
            ) + scaleOut(
                animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                targetScale = 0.96f,
                transformOrigin = TransformOrigin(0.5f, 0f),
            ) + fadeOut(tween(durationMillis = 160))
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
