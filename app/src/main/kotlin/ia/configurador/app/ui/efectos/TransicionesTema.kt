package ia.configurador.app.ui.efectos

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import ia.configurador.app.datos.TemaVisual
import ia.configurador.app.ui.componentes.Espacio
import ia.configurador.app.ui.componentes.Formas
import ia.configurador.app.ui.tema.LocalEstiloVisual
import ia.configurador.app.ui.tema.TemaConfigurador
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin
import kotlinx.coroutines.delay

private val CurvaClaude = CubicBezierEasing(0.22f, 0.61f, 0.36f, 1f)
private const val MAX_INDICE_ESCALONADO = 8
private const val DEMORA_ESCALONADA_MS = 35L
private const val RADIO_BRUSH_TOQUE = 200f
private const val CANTIDAD_ESTRELLAS_TOQUE = 7

/**
 * Transición de entrada hacia adelante entre pantallas del `NavHost`, adaptada a la personalidad de [visual].
 */
fun AnimatedContentTransitionScope<*>.entradaPantalla(visual: TemaVisual): EnterTransition = when (visual) {
    TemaVisual.NORMAL ->
        slideIntoContainer(
            towards = AnimatedContentTransitionScope.SlideDirection.Start,
            animationSpec = spring(
                dampingRatio = 0.85f,
                stiffness = Spring.StiffnessMediumLow,
                visibilityThreshold = IntOffset(1, 1),
            ),
            initialOffset = { it / 3 },
        ) + fadeIn(tween(durationMillis = 200)) +
            scaleIn(tween(durationMillis = 220, easing = FastOutSlowInEasing), initialScale = 0.97f)

    TemaVisual.CODEX ->
        expandVertically(
            animationSpec = tween(durationMillis = 230, easing = LinearEasing),
            expandFrom = Alignment.Top,
        ) + fadeIn(tween(durationMillis = 150, easing = LinearEasing)) +
            slideInHorizontally(
                animationSpec = spring(
                    dampingRatio = 0.32f,
                    stiffness = Spring.StiffnessHigh,
                    visibilityThreshold = IntOffset(1, 1),
                ),
                initialOffsetX = { (it * 0.012f).toInt().coerceIn(4, 10) },
            )

    TemaVisual.CLAUDE ->
        fadeIn(tween(durationMillis = 380, easing = CurvaClaude)) +
            slideIntoContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.Up,
                animationSpec = tween(durationMillis = 380, easing = CurvaClaude),
                initialOffset = { it / 18 },
            ) + scaleIn(tween(durationMillis = 380, easing = CurvaClaude), initialScale = 0.985f)

    TemaVisual.GEMINI ->
        scaleIn(tween(durationMillis = 290, easing = FastOutSlowInEasing), initialScale = 0.96f) +
            fadeIn(tween(durationMillis = 250, easing = FastOutSlowInEasing)) +
            slideIntoContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.Start,
                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
                initialOffset = { it / 14 },
            )
}

/**
 * Transición de salida hacia adelante entre pantallas del `NavHost`, adaptada a la personalidad de [visual].
 */
fun AnimatedContentTransitionScope<*>.salidaPantalla(visual: TemaVisual): ExitTransition = when (visual) {
    TemaVisual.NORMAL ->
        slideOutOfContainer(
            towards = AnimatedContentTransitionScope.SlideDirection.Start,
            animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
            targetOffset = { it / 5 },
        ) + fadeOut(tween(durationMillis = 180))

    TemaVisual.CODEX ->
        fadeOut(tween(durationMillis = 150, easing = LinearEasing)) +
            slideOutHorizontally(
                animationSpec = tween(durationMillis = 150, easing = LinearEasing),
                targetOffsetX = { -(it * 0.01f).toInt().coerceIn(3, 8) },
            )

    TemaVisual.CLAUDE ->
        fadeOut(tween(durationMillis = 260, easing = CurvaClaude)) +
            scaleOut(tween(durationMillis = 280, easing = CurvaClaude), targetScale = 0.985f)

    TemaVisual.GEMINI ->
        scaleOut(tween(durationMillis = 220, easing = FastOutSlowInEasing), targetScale = 1.03f) +
            fadeOut(tween(durationMillis = 200))
}

/**
 * Transición de entrada al volver hacia atrás en el `NavHost`, adaptada a la personalidad de [visual].
 */
fun AnimatedContentTransitionScope<*>.entradaAlVolver(visual: TemaVisual): EnterTransition = when (visual) {
    TemaVisual.NORMAL ->
        slideIntoContainer(
            towards = AnimatedContentTransitionScope.SlideDirection.End,
            animationSpec = spring(
                dampingRatio = 0.86f,
                stiffness = Spring.StiffnessMediumLow,
                visibilityThreshold = IntOffset(1, 1),
            ),
            initialOffset = { it / 5 },
        ) + fadeIn(tween(durationMillis = 220))

    TemaVisual.CODEX ->
        expandVertically(
            animationSpec = tween(durationMillis = 210, easing = LinearEasing),
            expandFrom = Alignment.Bottom,
        ) + fadeIn(tween(durationMillis = 150, easing = LinearEasing)) +
            slideInHorizontally(
                animationSpec = spring(
                    dampingRatio = 0.35f,
                    stiffness = Spring.StiffnessHigh,
                    visibilityThreshold = IntOffset(1, 1),
                ),
                initialOffsetX = { -(it * 0.012f).toInt().coerceIn(4, 10) },
            )

    TemaVisual.CLAUDE ->
        fadeIn(tween(durationMillis = 360, easing = CurvaClaude)) +
            scaleIn(tween(durationMillis = 360, easing = CurvaClaude), initialScale = 0.985f)

    TemaVisual.GEMINI ->
        scaleIn(tween(durationMillis = 280, easing = FastOutSlowInEasing), initialScale = 1.03f) +
            fadeIn(tween(durationMillis = 250, easing = FastOutSlowInEasing))
}

/**
 * Transición de salida al volver hacia atrás en el `NavHost`, adaptada a la personalidad de [visual].
 */
fun AnimatedContentTransitionScope<*>.salidaAlVolver(visual: TemaVisual): ExitTransition = when (visual) {
    TemaVisual.NORMAL ->
        slideOutOfContainer(
            towards = AnimatedContentTransitionScope.SlideDirection.End,
            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
            targetOffset = { it / 3 },
        ) + fadeOut(tween(durationMillis = 180)) +
            scaleOut(tween(durationMillis = 200, easing = FastOutSlowInEasing), targetScale = 0.97f)

    TemaVisual.CODEX ->
        shrinkVertically(
            animationSpec = tween(durationMillis = 170, easing = LinearEasing),
            shrinkTowards = Alignment.Bottom,
        ) + fadeOut(tween(durationMillis = 150, easing = LinearEasing))

    TemaVisual.CLAUDE ->
        fadeOut(tween(durationMillis = 280, easing = CurvaClaude)) +
            slideOutOfContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.Down,
                animationSpec = tween(durationMillis = 320, easing = CurvaClaude),
                targetOffset = { it / 16 },
            ) + scaleOut(tween(durationMillis = 300, easing = CurvaClaude), targetScale = 0.98f)

    TemaVisual.GEMINI ->
        scaleOut(tween(durationMillis = 240, easing = FastOutSlowInEasing), targetScale = 0.96f) +
            fadeOut(tween(durationMillis = 210)) +
            slideOutOfContainer(
                towards = AnimatedContentTransitionScope.SlideDirection.End,
                animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
                targetOffset = { it / 14 },
            )
}

/**
 * Contenedor animado para cambiar entre los pasos del editor (0..5), avanzando o retrocediendo
 * con el estilo de movimiento y destello del modo visual activo.
 */
@Composable
fun CambioDePaso(
    paso: Int,
    modifier: Modifier = Modifier,
    contenido: @Composable (paso: Int) -> Unit,
) {
    val estilo = LocalEstiloVisual.current
    val animaciones = estilo.animaciones
    val enInspeccion = LocalInspectionMode.current
    val acentos = recordarAcentosEfectos()
    val brilloSuperficie = if (estilo.oscuro) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.surface
    }

    var pasoAnterior by remember { mutableIntStateOf(paso) }
    var avanzando by remember { mutableStateOf(true) }
    var visualEfecto by remember { mutableStateOf(estilo.visual) }
    val pulsoTransicion = remember { Animatable(1f) }

    LaunchedEffect(paso, animaciones, enInspeccion) {
        if (paso != pasoAnterior) {
            avanzando = paso > pasoAnterior
            pasoAnterior = paso
            if (animaciones && !enInspeccion) {
                visualEfecto = estilo.visual
                pulsoTransicion.snapTo(0f)
                pulsoTransicion.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = when (estilo.visual) {
                            TemaVisual.NORMAL -> 240
                            TemaVisual.CODEX -> 260
                            TemaVisual.CLAUDE -> 340
                            TemaVisual.GEMINI -> 320
                        },
                        easing = LinearEasing,
                    ),
                )
            } else {
                pulsoTransicion.snapTo(1f)
            }
        }
    }

    Box(
        modifier = modifier.drawWithCache {
            val c0 = acentos[0]
            val c1 = acentos[1 % acentos.size]
            val c2 = acentos[2 % acentos.size]

            val altoRastroCodex = 22.dp.toPx()
            val brushCodex = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    c0.copy(alpha = 0.22f),
                    c1.copy(alpha = 0.42f),
                    Color.Transparent,
                ),
                startY = 0f,
                endY = altoRastroCodex,
            )

            val brushClaude = Brush.radialGradient(
                colors = listOf(
                    c0.copy(alpha = 0.14f),
                    c1.copy(alpha = 0.05f),
                    Color.Transparent,
                ),
                center = Offset.Zero,
                radius = RADIO_BRUSH_TOQUE,
            )

            val anchoHazGemini = max(size.width * 0.34f, 110.dp.toPx())
            val margenDiagGemini = size.height * 0.28f
            val anchoTotalGemini = anchoHazGemini + margenDiagGemini * 2f
            val brushGemini = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    c0.copy(alpha = 0.14f),
                    brilloSuperficie.copy(alpha = 0.26f),
                    c2.copy(alpha = 0.16f),
                    Color.Transparent,
                ),
                start = Offset(margenDiagGemini, 0f),
                end = Offset(margenDiagGemini + anchoHazGemini, size.height * 0.32f),
            )

            onDrawWithContent {
                drawContent()
                val p = pulsoTransicion.value
                if (!animaciones || enInspeccion || p >= 1f || size.width <= 0f || size.height <= 0f) {
                    return@onDrawWithContent
                }

                clipRect {
                    val envolvente = sin(p * PI.toFloat()).coerceIn(0f, 1f)
                    when (visualEfecto) {
                        TemaVisual.NORMAL -> {
                            val xAcople = if (avanzando) {
                                size.width * (1f - 0.18f * p)
                            } else {
                                size.width * (0.18f * p)
                            }
                            drawLine(
                                color = c0.copy(alpha = envolvente * 0.28f),
                                start = Offset(xAcople, size.height * 0.12f),
                                end = Offset(xAcople, size.height * 0.88f),
                                strokeWidth = 2.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                        }

                        TemaVisual.CODEX -> {
                            val fraccionY = if (avanzando) p else 1f - p
                            val yLinea = fraccionY * size.height
                            translate(left = 0f, top = yLinea - altoRastroCodex * 0.5f) {
                                drawRect(
                                    brush = brushCodex,
                                    topLeft = Offset.Zero,
                                    size = Size(size.width, altoRastroCodex),
                                    alpha = envolvente,
                                )
                            }
                            drawLine(
                                color = c1.copy(alpha = 0.72f * envolvente),
                                start = Offset(0f, yLinea),
                                end = Offset(size.width, yLinea),
                                strokeWidth = 1.5.dp.toPx(),
                            )
                        }

                        TemaVisual.CLAUDE -> {
                            val radio = max(size.width, size.height) * 0.72f
                            val escala = (radio / RADIO_BRUSH_TOQUE) * (0.85f + 0.25f * p)
                            translate(left = size.width * 0.5f, top = size.height * 0.45f) {
                                scale(scaleX = escala, scaleY = escala, pivot = Offset.Zero) {
                                    drawCircle(
                                        brush = brushClaude,
                                        radius = RADIO_BRUSH_TOQUE,
                                        center = Offset.Zero,
                                        alpha = envolvente * 0.75f,
                                    )
                                }
                            }
                        }

                        TemaVisual.GEMINI -> {
                            val recorrido = size.width + anchoTotalGemini * 2f
                            val fase = if (avanzando) p else 1f - p
                            val dx = -anchoTotalGemini + fase * recorrido
                            translate(left = dx, top = 0f) {
                                drawRect(
                                    brush = brushGemini,
                                    topLeft = Offset.Zero,
                                    size = Size(anchoTotalGemini, size.height),
                                    alpha = envolvente,
                                )
                            }
                            dibujarEstrellaCruz(
                                centro = Offset(
                                    (dx + anchoTotalGemini * 0.52f).coerceIn(0f, size.width),
                                    size.height * (0.18f + 0.14f * fase),
                                ),
                                brazo = 6.dp.toPx() * envolvente,
                                color = c2.copy(alpha = 0.78f * envolvente),
                                conDiagonales = true,
                            )
                        }
                    }
                }
            }
        },
        propagateMinConstraints = true,
    ) {
        AnimatedContent(
            targetState = paso,
            transitionSpec = {
                transicionPaso(
                    visual = estilo.visual,
                    animaciones = animaciones,
                    avanzando = targetState > initialState,
                )
            },
            label = "CambioDePaso",
        ) { pasoVisible ->
            contenido(pasoVisible)
        }
    }
}

private fun AnimatedContentTransitionScope<Int>.transicionPaso(
    visual: TemaVisual,
    animaciones: Boolean,
    avanzando: Boolean,
): ContentTransform {
    if (!animaciones) {
        return (EnterTransition.None togetherWith ExitTransition.None) using SizeTransform(clip = false)
    }

    val transformacion = when (visual) {
        TemaVisual.NORMAL -> {
            val direccionEntrada = if (avanzando) {
                AnimatedContentTransitionScope.SlideDirection.Start
            } else {
                AnimatedContentTransitionScope.SlideDirection.End
            }
            val direccionSalida = direccionEntrada
            val entrada = slideIntoContainer(
                towards = direccionEntrada,
                animationSpec = spring(
                    dampingRatio = 0.80f,
                    stiffness = Spring.StiffnessMediumLow,
                    visibilityThreshold = IntOffset(1, 1),
                ),
                initialOffset = { it / 3 },
            ) + fadeIn(tween(durationMillis = 180)) +
                scaleIn(tween(durationMillis = 200, easing = FastOutSlowInEasing), initialScale = 0.98f)
            val salida = slideOutOfContainer(
                towards = direccionSalida,
                animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                targetOffset = { it / 5 },
            ) + fadeOut(tween(durationMillis = 150))
            entrada togetherWith salida
        }

        TemaVisual.CODEX -> {
            val signo = if (avanzando) 1 else -1
            val entrada = expandVertically(
                animationSpec = tween(durationMillis = 220, easing = LinearEasing),
                expandFrom = if (avanzando) Alignment.Top else Alignment.Bottom,
            ) + fadeIn(tween(durationMillis = 140, easing = LinearEasing)) +
                slideInHorizontally(
                    animationSpec = spring(
                        dampingRatio = 0.34f,
                        stiffness = Spring.StiffnessHigh,
                        visibilityThreshold = IntOffset(1, 1),
                    ),
                    initialOffsetX = { signo * (it * 0.01f).toInt().coerceIn(4, 9) },
                )
            val salida = fadeOut(tween(durationMillis = 140, easing = LinearEasing)) +
                slideOutHorizontally(
                    animationSpec = tween(durationMillis = 140, easing = LinearEasing),
                    targetOffsetX = { -signo * (it * 0.008f).toInt().coerceIn(3, 7) },
                )
            entrada togetherWith salida
        }

        TemaVisual.CLAUDE -> {
            val signo = if (avanzando) 1 else -1
            val entrada = fadeIn(tween(durationMillis = 340, easing = CurvaClaude)) +
                slideIntoContainer(
                    towards = if (avanzando) {
                        AnimatedContentTransitionScope.SlideDirection.Up
                    } else {
                        AnimatedContentTransitionScope.SlideDirection.Down
                    },
                    animationSpec = tween(durationMillis = 340, easing = CurvaClaude),
                    initialOffset = { signo * (it / 24) },
                ) + scaleIn(tween(durationMillis = 340, easing = CurvaClaude), initialScale = 0.985f)
            val salida = fadeOut(tween(durationMillis = 240, easing = CurvaClaude)) +
                scaleOut(tween(durationMillis = 240, easing = CurvaClaude), targetScale = 0.985f)
            entrada togetherWith salida
        }

        TemaVisual.GEMINI -> {
            val direccion = if (avanzando) {
                AnimatedContentTransitionScope.SlideDirection.Start
            } else {
                AnimatedContentTransitionScope.SlideDirection.End
            }
            val entrada = scaleIn(
                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
                initialScale = 0.96f,
            ) + fadeIn(tween(durationMillis = 240, easing = FastOutSlowInEasing)) +
                slideIntoContainer(
                    towards = direccion,
                    animationSpec = tween(durationMillis = 270, easing = FastOutSlowInEasing),
                    initialOffset = { it / 16 },
                )
            val salida = scaleOut(
                animationSpec = tween(durationMillis = 210, easing = FastOutSlowInEasing),
                targetScale = 1.03f,
            ) + fadeOut(tween(durationMillis = 190))
            entrada togetherWith salida
        }
    }

    return transformacion using SizeTransform(clip = true)
}

/**
 * Entrada de un elemento de lista con el estilo del tema activo:
 * Normal encaja con resorte, Codex revela con barrido de escaneo y leve glitch,
 * Claude se eleva con fundido cálido, y Gemini escala desde 0,96 con un brillo diagonal.
 */
fun Modifier.entradaTema(indice: Int = 0): Modifier = composed {
    val estilo = LocalEstiloVisual.current
    if (!estilo.animaciones || LocalInspectionMode.current) {
        return@composed this
    }

    val visualEntrada = remember { estilo.visual }
    val acentos = recordarAcentosEfectos()
    val brilloSuperficie = if (estilo.oscuro) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.surface
    }

    val progreso = remember { Animatable(0f) }
    val demoraMs = indice.coerceIn(0, MAX_INDICE_ESCALONADO) * DEMORA_ESCALONADA_MS

    LaunchedEffect(Unit) {
        if (demoraMs > 0L) delay(demoraMs)
        when (visualEntrada) {
            TemaVisual.NORMAL -> progreso.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.72f,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
            TemaVisual.CODEX -> progreso.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 260, easing = LinearEasing),
            )
            TemaVisual.CLAUDE -> progreso.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 390, easing = CurvaClaude),
            )
            TemaVisual.GEMINI -> progreso.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
            )
        }
    }

    graphicsLayer {
        val p = progreso.value
        val pSeguro = p.coerceIn(0f, 1f)
        when (visualEntrada) {
            TemaVisual.NORMAL -> {
                alpha = pSeguro
                translationY = (1f - p) * 16.dp.toPx()
                val s = (0.96f + 0.04f * p).coerceAtLeast(0.8f)
                scaleX = s
                scaleY = s
            }

            TemaVisual.CODEX -> {
                alpha = if (pSeguro < 0.08f) pSeguro / 0.08f else 1f
                translationX = if (pSeguro < 0.72f) {
                    val pasoGlitch = (pSeguro * 10f).toInt()
                    val dir = when (pasoGlitch % 4) {
                        0 -> 1f
                        1 -> -1f
                        2 -> 0.5f
                        else -> 0f
                    }
                    dir * (1f - pSeguro / 0.72f) * 1.8.dp.toPx()
                } else {
                    0f
                }
            }

            TemaVisual.CLAUDE -> {
                alpha = pSeguro
                translationY = (1f - pSeguro) * 10.dp.toPx()
                val s = 0.975f + 0.025f * pSeguro
                scaleX = s
                scaleY = s
            }

            TemaVisual.GEMINI -> {
                alpha = (pSeguro / 0.55f).coerceIn(0f, 1f)
                translationY = (1f - pSeguro) * 8.dp.toPx()
                val s = 0.96f + 0.04f * pSeguro
                scaleX = s
                scaleY = s
            }
        }
    }.drawWithCache {
        if (size.width <= 0f || size.height <= 0f) {
            return@drawWithCache onDrawWithContent { drawContent() }
        }

        val c0 = acentos[0]
        val c1 = acentos[1 % acentos.size]
        val c2 = acentos[2 % acentos.size]
        val capaPaint = Paint()
        val rectangulo = Rect(Offset.Zero, size)

        val altoRastroCodex = 16.dp.toPx()
        val brushRastroCodex = Brush.verticalGradient(
            colors = listOf(
                Color.Transparent,
                c0.copy(alpha = 0.24f),
                c1.copy(alpha = 0.44f),
            ),
            startY = 0f,
            endY = altoRastroCodex,
        )

        val brushVeloClaude = Brush.radialGradient(
            colors = listOf(
                c0.copy(alpha = 0.16f),
                c1.copy(alpha = 0.06f),
                Color.Transparent,
            ),
            center = Offset(size.width * 0.5f, size.height * 0.45f),
            radius = max(size.width, size.height) * 0.72f,
        )

        val anchoBandaGemini = max(size.width * 0.42f, 96.dp.toPx())
        val margenDiagGemini = size.height * 0.45f
        val anchoTotalGemini = anchoBandaGemini + margenDiagGemini * 2f
        val brushBrilloGemini = Brush.linearGradient(
            colors = listOf(
                Color.Transparent,
                c0.copy(alpha = 0.14f),
                brilloSuperficie.copy(alpha = 0.28f),
                c2.copy(alpha = 0.14f),
                Color.Transparent,
            ),
            start = Offset(margenDiagGemini, 0f),
            end = Offset(margenDiagGemini + anchoBandaGemini, size.height * 0.35f),
        )

        onDrawWithContent {
            val p = progreso.value
            if (p >= 0.999f || visualEntrada == TemaVisual.NORMAL) {
                drawContent()
                return@onDrawWithContent
            }

            val pSeguro = p.coerceIn(0f, 1f)
            when (visualEntrada) {
                TemaVisual.CODEX -> {
                    val yBarrido = size.height * pSeguro
                    clipRect(left = 0f, top = 0f, right = size.width, bottom = yBarrido) {
                        this@onDrawWithContent.drawContent()
                    }
                    if (pSeguro in 0.02f..0.98f) {
                        val topRastro = yBarrido - altoRastroCodex
                        clipRect(left = 0f, top = 0f, right = size.width, bottom = yBarrido) {
                            translate(left = 0f, top = topRastro) {
                                drawRect(
                                    brush = brushRastroCodex,
                                    topLeft = Offset.Zero,
                                    size = Size(size.width, altoRastroCodex),
                                )
                            }
                        }
                        drawLine(
                            color = c1.copy(alpha = 0.85f * (1f - pSeguro * 0.25f)),
                            start = Offset(0f, yBarrido),
                            end = Offset(size.width, yBarrido),
                            strokeWidth = 1.5.dp.toPx(),
                        )
                    }
                }

                TemaVisual.CLAUDE -> {
                    val envolvente = sin(pSeguro * PI.toFloat()).coerceIn(0f, 1f)
                    drawIntoCanvas { lienzo ->
                        lienzo.saveLayer(rectangulo, capaPaint)
                        this@onDrawWithContent.drawContent()
                        drawRect(
                            brush = brushVeloClaude,
                            alpha = envolvente * 0.75f,
                            blendMode = BlendMode.SrcAtop,
                        )
                        lienzo.restore()
                    }
                }

                TemaVisual.GEMINI -> {
                    val envolvente = sin(pSeguro * PI.toFloat()).coerceIn(0f, 1f)
                    val recorrido = size.width + anchoTotalGemini * 2f
                    val dx = -anchoTotalGemini + pSeguro * recorrido
                    drawIntoCanvas { lienzo ->
                        lienzo.saveLayer(rectangulo, capaPaint)
                        this@onDrawWithContent.drawContent()
                        clipRect {
                            translate(left = dx, top = 0f) {
                                drawRect(
                                    brush = brushBrilloGemini,
                                    topLeft = Offset.Zero,
                                    size = Size(anchoTotalGemini, size.height),
                                    alpha = envolvente,
                                    blendMode = BlendMode.SrcAtop,
                                )
                            }
                        }
                        lienzo.restore()
                    }
                }

                TemaVisual.NORMAL -> drawContent()
            }
        }
    }
}

/**
 * Reacción visual al toque según el modo activo (anillo en Normal, destello verde en Codex,
 * resplandor radial cálido en Claude y estrellitas en cruz en Gemini) usando el último punto
 * presionado de [interaccion] sin consumir eventos ni interferir con `clickable`/`selectable`.
 */
fun Modifier.toqueTema(interaccion: InteractionSource): Modifier = composed {
    val estilo = LocalEstiloVisual.current
    if (!estilo.animaciones) return@composed this

    val acentos = recordarAcentosEfectos()
    val estiloActual by rememberUpdatedState(estilo)
    var puntoToque by remember { mutableStateOf<Offset?>(null) }
    var disparo by remember { mutableIntStateOf(0) }
    val progreso = remember { Animatable(1f) }

    LaunchedEffect(interaccion) {
        interaccion.interactions.collect { evento ->
            if (evento is PressInteraction.Press) {
                puntoToque = evento.pressPosition
                disparo++
            }
        }
    }

    LaunchedEffect(disparo, estilo.animaciones) {
        if (!estilo.animaciones || disparo <= 0) {
            progreso.snapTo(1f)
            return@LaunchedEffect
        }
        val duracionMs = when (estiloActual.visual) {
            TemaVisual.NORMAL -> 280
            TemaVisual.CODEX -> 260
            TemaVisual.CLAUDE -> 340
            TemaVisual.GEMINI -> 340
        }
        progreso.snapTo(0f)
        progreso.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = duracionMs, easing = LinearEasing),
        )
    }

    drawWithCache {
        if (size.width <= 0f || size.height <= 0f) {
            return@drawWithCache onDrawWithContent { drawContent() }
        }

        val c0 = acentos[0]
        val c1 = acentos[1 % acentos.size]
        val radioAlcance = max(size.width, size.height) * 0.56f

        val brushClaude = Brush.radialGradient(
            colors = listOf(
                c0.copy(alpha = 0.34f),
                c1.copy(alpha = 0.14f),
                Color.Transparent,
            ),
            center = Offset.Zero,
            radius = RADIO_BRUSH_TOQUE,
        )

        val brushHaloGemini = Brush.radialGradient(
            colors = listOf(
                c1.copy(alpha = 0.30f),
                c0.copy(alpha = 0.12f),
                Color.Transparent,
            ),
            center = Offset.Zero,
            radius = RADIO_BRUSH_TOQUE,
        )

        val brushCodexBanda = Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                c0.copy(alpha = 0.32f),
                c1.copy(alpha = 0.42f),
                c0.copy(alpha = 0.32f),
                Color.Transparent,
            ),
        )

        onDrawWithContent {
            drawContent()
            val p = progreso.value
            if (disparo <= 0 || p >= 1f) return@onDrawWithContent

            val centro = puntoToque?.takeIf {
                it != Offset.Unspecified && it.x in -1e6f..1e6f && it.y in -1e6f..1e6f
            } ?: size.center

            when (estiloActual.visual) {
                TemaVisual.NORMAL -> dibujarToqueNormal(centro, p, radioAlcance, c0, c1)
                TemaVisual.CODEX -> dibujarToqueCodex(centro, p, brushCodexBanda, c0, c1)
                TemaVisual.CLAUDE -> dibujarToqueClaude(centro, p, radioAlcance, brushClaude, c0)
                TemaVisual.GEMINI -> dibujarToqueGemini(centro, p, brushHaloGemini, acentos)
            }
        }
    }
}

private fun DrawScope.dibujarToqueNormal(
    centro: Offset,
    p: Float,
    radioAlcance: Float,
    c0: Color,
    c1: Color,
) {
    val desacelerado = 1f - (1f - p) * (1f - p)
    val radioExterior = 6.dp.toPx() + desacelerado * radioAlcance
    val alfaExterior = (1f - p) * 0.55f
    val grosorExterior = (2.6.dp.toPx() - p * 1.4.dp.toPx()).coerceAtLeast(1.dp.toPx())

    if (p < 0.4f) {
        val alfaCentro = (1f - p / 0.4f) * 0.18f
        drawCircle(
            color = c0.copy(alpha = alfaCentro),
            radius = radioExterior * 0.52f,
            center = centro,
        )
    }

    drawCircle(
        color = c0.copy(alpha = alfaExterior),
        radius = radioExterior,
        center = centro,
        style = Stroke(width = grosorExterior),
    )

    if (p > 0.14f) {
        val p2 = ((p - 0.14f) / 0.86f).coerceIn(0f, 1f)
        val desac2 = 1f - (1f - p2) * (1f - p2)
        drawCircle(
            color = c1.copy(alpha = (1f - p2) * 0.36f),
            radius = 4.dp.toPx() + desac2 * (radioAlcance * 0.72f),
            center = centro,
            style = Stroke(width = 1.4.dp.toPx()),
        )
    }
}

private fun DrawScope.dibujarToqueCodex(
    centro: Offset,
    p: Float,
    brushBanda: Brush,
    c0: Color,
    c1: Color,
) {
    val desvanecimiento = (1f - p) * (1f - p)
    drawRect(color = c0.copy(alpha = desvanecimiento * 0.14f))

    val altoBanda = 22.dp.toPx() * (1f - p * 0.55f)
    val anchoBanda = size.width * (0.25f + 0.95f * p)
    translate(left = centro.x - anchoBanda / 2f, top = centro.y - altoBanda / 2f) {
        drawRect(
            brush = brushBanda,
            topLeft = Offset.Zero,
            size = Size(anchoBanda, altoBanda),
            alpha = (1f - p) * 0.90f,
        )
    }

    drawLine(
        color = c1.copy(alpha = (1f - p) * 0.65f),
        start = Offset(0f, centro.y),
        end = Offset(size.width, centro.y),
        strokeWidth = 1.2.dp.toPx(),
    )

    val apertura = 7.dp.toPx() + p * 18.dp.toPx()
    val brazo = 6.dp.toPx() * (1f - p * 0.35f)
    val grosor = 1.6.dp.toPx()
    val colorEsquina = c0.copy(alpha = (1f - p) * 0.85f)

    // Cuatro escuadras de mira que se expanden desde el punto tocado
    val izq = centro.x - apertura
    val der = centro.x + apertura
    val arr = centro.y - apertura
    val abj = centro.y + apertura
    drawLine(colorEsquina, Offset(izq, arr), Offset(izq + brazo, arr), grosor, StrokeCap.Round)
    drawLine(colorEsquina, Offset(izq, arr), Offset(izq, arr + brazo), grosor, StrokeCap.Round)
    drawLine(colorEsquina, Offset(der, arr), Offset(der - brazo, arr), grosor, StrokeCap.Round)
    drawLine(colorEsquina, Offset(der, arr), Offset(der, arr + brazo), grosor, StrokeCap.Round)
    drawLine(colorEsquina, Offset(izq, abj), Offset(izq + brazo, abj), grosor, StrokeCap.Round)
    drawLine(colorEsquina, Offset(izq, abj), Offset(izq, abj - brazo), grosor, StrokeCap.Round)
    drawLine(colorEsquina, Offset(der, abj), Offset(der - brazo, abj), grosor, StrokeCap.Round)
    drawLine(colorEsquina, Offset(der, abj), Offset(der, abj - brazo), grosor, StrokeCap.Round)
}

private fun DrawScope.dibujarToqueClaude(
    centro: Offset,
    p: Float,
    radioAlcance: Float,
    brushRadial: Brush,
    c0: Color,
) {
    val envolvente = if (p < 0.22f) {
        p / 0.22f
    } else {
        val t = ((p - 0.22f) / 0.78f).coerceIn(0f, 1f)
        0.5f + 0.5f * cos(t * PI.toFloat())
    }
    val radioActual = radioAlcance * (0.38f + 0.92f * (1f - (1f - p) * (1f - p)))
    val escala = radioActual / RADIO_BRUSH_TOQUE

    translate(left = centro.x, top = centro.y) {
        scale(scaleX = escala, scaleY = escala, pivot = Offset.Zero) {
            drawCircle(
                brush = brushRadial,
                radius = RADIO_BRUSH_TOQUE,
                center = Offset.Zero,
                alpha = envolvente * 0.92f,
            )
        }
    }

    drawCircle(
        color = c0.copy(alpha = (1f - p) * 0.22f),
        radius = radioActual * 0.65f,
        center = centro,
        style = Stroke(width = 1.2.dp.toPx()),
    )
}

private fun DrawScope.dibujarToqueGemini(
    centro: Offset,
    p: Float,
    brushHalo: Brush,
    acentos: List<Color>,
) {
    val envolventeHalo = if (p < 0.20f) p / 0.20f else ((1f - p) / 0.80f).coerceIn(0f, 1f)
    val escalaHalo = (46.dp.toPx() * (0.5f + 0.8f * p)) / RADIO_BRUSH_TOQUE
    translate(left = centro.x, top = centro.y) {
        scale(scaleX = escalaHalo, scaleY = escalaHalo, pivot = Offset.Zero) {
            drawCircle(
                brush = brushHalo,
                radius = RADIO_BRUSH_TOQUE,
                center = Offset.Zero,
                alpha = envolventeHalo,
            )
        }
    }

    val avance = 1f - (1f - p) * (1f - p) * (1f - p)
    val alcanceEstrellas = 46.dp.toPx()
    val alfaEstrellas = when {
        p < 0.14f -> p / 0.14f
        else -> ((1f - p) / 0.86f).coerceIn(0f, 1f)
    }

    drawCircle(
        color = acentos[1 % acentos.size].copy(alpha = (1f - p) * 0.42f),
        radius = 8.dp.toPx() + avance * 28.dp.toPx(),
        center = centro,
        style = Stroke(width = 1.5.dp.toPx()),
    )

    for (i in 0 until CANTIDAD_ESTRELLAS_TOQUE) {
        val angulo = (i.toFloat() / CANTIDAD_ESTRELLAS_TOQUE.toFloat()) * (2f * PI.toFloat()) +
            ((i % 2) - 0.5f) * 0.26f
        val factorDist = 0.62f + 0.38f * ((i * 3) % 4) / 3f
        val dist = 6.dp.toPx() + alcanceEstrellas * factorDist * avance
        val pos = Offset(
            centro.x + cos(angulo) * dist,
            centro.y + sin(angulo) * dist,
        )
        val brazo = (3.4.dp.toPx() + (i % 3) * 1.3.dp.toPx()) * (1.1f - 0.45f * p)
        val color = acentos[i % acentos.size].copy(alpha = alfaEstrellas * 0.95f)
        dibujarEstrellaCruz(
            centro = pos,
            brazo = brazo,
            color = color,
            conDiagonales = i % 2 == 0,
        )
    }
}

/**
 * Marca decorativa de selección (≥ 24 dp) animada con el estilo del tema activo:
 * Normal encaja con rebote, Codex escribe un `✓` con cursor parpadeante, Claude dibuja un trazo de tinta
 * y Gemini ilumina un anillo de degradado con destello en cruz. El estado accesible lo informa la tarjeta.
 */
@Composable
fun MarcaSeleccionTema(
    seleccionada: Boolean,
    modifier: Modifier = Modifier,
) {
    val estilo = LocalEstiloVisual.current
    val enInspeccion = LocalInspectionMode.current
    val acentos = recordarAcentosEfectos()
    val esquema = MaterialTheme.colorScheme

    val progreso = remember { Animatable(if (seleccionada) 1f else 0f) }
    var eraSeleccionada by remember { mutableStateOf(seleccionada) }

    LaunchedEffect(seleccionada, estilo.animaciones, estilo.visual) {
        if (!estilo.animaciones) {
            progreso.snapTo(if (seleccionada) 1f else 0f)
            eraSeleccionada = seleccionada
            return@LaunchedEffect
        }
        if (seleccionada != eraSeleccionada) {
            if (seleccionada) {
                progreso.snapTo(0f)
                progreso.animateTo(
                    targetValue = 1f,
                    animationSpec = when (estilo.visual) {
                        TemaVisual.NORMAL -> spring(
                            dampingRatio = 0.48f,
                            stiffness = Spring.StiffnessMedium,
                        )
                        TemaVisual.CODEX -> tween(durationMillis = 270, easing = LinearEasing)
                        TemaVisual.CLAUDE -> tween(durationMillis = 340, easing = CurvaClaude)
                        TemaVisual.GEMINI -> tween(durationMillis = 330, easing = FastOutSlowInEasing)
                    },
                )
            } else {
                progreso.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
                )
            }
            eraSeleccionada = seleccionada
        }
    }

    val cursorVisible = if (
        estilo.visual == TemaVisual.CODEX &&
        seleccionada &&
        estilo.animaciones &&
        !enInspeccion
    ) {
        val transicion = rememberInfiniteTransition(label = "CursorCodexMarca")
        val fase by transicion.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "ParpadeoCursorCodex",
        )
        fase < 0.58f
    } else {
        seleccionada
    }

    Spacer(
        modifier = modifier
            .size(24.dp)
            .clearAndSetSemantics {}
            .drawWithCache {
                val minDim = size.minDimension
                val centro = size.center
                val grosorBorde = 1.5.dp.toPx()
                val grosorCheck = 2.1.dp.toPx()
                val radioCirculo = (minDim - grosorBorde) / 2f
                val radioEsquinaCodex = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                val coloresCiclo = acentos + acentos.first()
                val brushAnilloGemini = Brush.sweepGradient(colors = coloresCiclo, center = centro)
                val trazoAnilloGemini = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                val rutaCheck = Path()

                onDrawBehind {
                    val p = progreso.value
                    val pSeguro = p.coerceIn(0f, 1f)

                    when (estilo.visual) {
                        TemaVisual.NORMAL -> dibujarMarcaNormal(
                            centro = centro,
                            radio = radioCirculo,
                            grosorBorde = grosorBorde,
                            grosorCheck = grosorCheck,
                            p = p,
                            pSeguro = pSeguro,
                            colorPrimario = esquema.primary,
                            colorSobrePrimario = esquema.onPrimary,
                            colorBordeBase = esquema.outline,
                            acento = acentos[0],
                            rutaCheck = rutaCheck,
                        )

                        TemaVisual.CODEX -> dibujarMarcaCodex(
                            grosorBorde = grosorBorde,
                            grosorCheck = grosorCheck,
                            radioEsquina = radioEsquinaCodex,
                            pSeguro = pSeguro,
                            seleccionada = seleccionada,
                            cursorVisible = cursorVisible,
                            colorPrimario = esquema.primary,
                            colorSobrePrimario = esquema.onPrimary,
                            colorBordeBase = esquema.outline,
                            acento = acentos[0],
                            rutaCheck = rutaCheck,
                        )

                        TemaVisual.CLAUDE -> dibujarMarcaClaude(
                            centro = centro,
                            radio = radioCirculo,
                            grosorBorde = grosorBorde,
                            grosorCheck = grosorCheck,
                            pSeguro = pSeguro,
                            colorPrimario = esquema.primary,
                            colorSobrePrimario = esquema.onPrimary,
                            colorBordeBase = esquema.outline,
                            acento = acentos[0],
                            rutaCheck = rutaCheck,
                        )

                        TemaVisual.GEMINI -> dibujarMarcaGemini(
                            centro = centro,
                            radio = radioCirculo,
                            grosorBorde = grosorBorde,
                            grosorCheck = grosorCheck,
                            pSeguro = pSeguro,
                            brushAnillo = brushAnilloGemini,
                            trazoAnillo = trazoAnilloGemini,
                            colorPrimario = esquema.primary,
                            colorSobrePrimario = esquema.onPrimary,
                            colorBordeBase = esquema.outline,
                            acentoEstrella = acentos.last(),
                            rutaCheck = rutaCheck,
                        )
                    }
                }
            },
    )
}

private fun DrawScope.dibujarMarcaNormal(
    centro: Offset,
    radio: Float,
    grosorBorde: Float,
    grosorCheck: Float,
    p: Float,
    pSeguro: Float,
    colorPrimario: Color,
    colorSobrePrimario: Color,
    colorBordeBase: Color,
    acento: Color,
    rutaCheck: Path,
) {
    if (pSeguro in 0.15f..0.95f) {
        val alfaPulso = sin(pSeguro * PI.toFloat()).coerceIn(0f, 1f) * 0.48f
        drawCircle(
            color = acento.copy(alpha = alfaPulso),
            radius = radio + 3.dp.toPx() * pSeguro,
            center = centro,
            style = Stroke(width = 1.4.dp.toPx()),
        )
    }

    drawCircle(
        color = mezclarColor(colorBordeBase, colorPrimario, pSeguro),
        radius = radio,
        center = centro,
        style = Stroke(width = grosorBorde),
    )

    if (p > 0.01f) {
        val radioRelleno = (radio * (0.45f + 0.55f * p)).coerceAtLeast(0f)
        drawCircle(
            color = colorPrimario.copy(alpha = pSeguro),
            radius = radioRelleno,
            center = centro,
        )
        val escalaCheck = p.coerceAtLeast(0.01f)
        scale(scaleX = escalaCheck, scaleY = escalaCheck, pivot = centro) {
            dibujarTrazoCheckSimple(
                ruta = rutaCheck,
                progreso = (pSeguro / 0.7f).coerceIn(0f, 1f),
                color = colorSobrePrimario.copy(alpha = pSeguro),
                grosor = grosorCheck,
            )
        }
    }
}

private fun DrawScope.dibujarMarcaCodex(
    grosorBorde: Float,
    grosorCheck: Float,
    radioEsquina: CornerRadius,
    pSeguro: Float,
    seleccionada: Boolean,
    cursorVisible: Boolean,
    colorPrimario: Color,
    colorSobrePrimario: Color,
    colorBordeBase: Color,
    acento: Color,
    rutaCheck: Path,
) {
    val margen = grosorBorde / 2f
    val ancho = size.width - grosorBorde
    val alto = size.height - grosorBorde
    val topLeft = Offset(margen, margen)
    val tamano = Size(ancho, alto)

    val pFondo = (pSeguro / 0.35f).coerceIn(0f, 1f)
    if (pFondo > 0.01f) {
        drawRoundRect(
            color = colorPrimario.copy(alpha = pFondo),
            topLeft = topLeft,
            size = tamano,
            cornerRadius = radioEsquina,
        )
    }

    val colorBorde = if (pSeguro in 0.05f..0.75f) acento else mezclarColor(colorBordeBase, colorPrimario, pSeguro)
    drawRoundRect(
        color = colorBorde,
        topLeft = topLeft,
        size = tamano,
        cornerRadius = radioEsquina,
        style = Stroke(width = grosorBorde),
    )

    if (pSeguro > 0.08f) {
        val pTipeo = ((pSeguro - 0.10f) / 0.72f).coerceIn(0f, 1f)
        val p0 = Offset(size.width * 0.21f, size.height * 0.54f)
        val p1 = Offset(size.width * 0.36f, size.height * 0.69f)
        val p2 = Offset(size.width * 0.63f, size.height * 0.33f)

        val puntoPunta = dibujarSegmentosCheck(
            ruta = rutaCheck,
            p0 = p0,
            p1 = p1,
            p2 = p2,
            progreso = pTipeo,
            color = colorSobrePrimario.copy(alpha = pSeguro),
            grosor = grosorCheck,
        )

        val anchoCursor = 2.dp.toPx()
        val altoCursor = 9.5.dp.toPx()
        val xCursor = if (pTipeo < 0.99f) {
            (puntoPunta.x + 1.5.dp.toPx()).coerceAtMost(size.width * 0.72f)
        } else {
            size.width * 0.71f
        }
        val yCursor = size.height * 0.50f - altoCursor / 2f
        val alfaCursor = when {
            pTipeo < 0.99f -> 0.95f
            seleccionada && cursorVisible -> 0.95f
            seleccionada -> 0.16f
            else -> pSeguro * 0.5f
        }
        drawRect(
            color = colorSobrePrimario.copy(alpha = alfaCursor),
            topLeft = Offset(xCursor, yCursor),
            size = Size(anchoCursor, altoCursor),
        )
    }
}

private fun DrawScope.dibujarMarcaClaude(
    centro: Offset,
    radio: Float,
    grosorBorde: Float,
    grosorCheck: Float,
    pSeguro: Float,
    colorPrimario: Color,
    colorSobrePrimario: Color,
    colorBordeBase: Color,
    acento: Color,
    rutaCheck: Path,
) {
    drawCircle(
        color = mezclarColor(colorBordeBase, colorPrimario, pSeguro),
        radius = radio,
        center = centro,
        style = Stroke(width = grosorBorde),
    )

    if (pSeguro > 0.01f) {
        val pFondo = (pSeguro / 0.45f).coerceIn(0f, 1f)
        drawCircle(
            color = colorPrimario.copy(alpha = pFondo),
            radius = radio,
            center = centro,
        )
        if (pSeguro < 0.65f) {
            val alfaAura = sin((pSeguro / 0.65f) * PI.toFloat()).coerceIn(0f, 1f) * 0.28f
            drawCircle(
                color = acento.copy(alpha = alfaAura),
                radius = radio * 1.15f,
                center = centro,
            )
        }

        val pTrazo = ((pSeguro - 0.14f) / 0.86f).coerceIn(0f, 1f)
        if (pTrazo > 0.01f) {
            val a = Offset(size.width * 0.27f, size.height * 0.52f)
            val c1 = Offset(size.width * 0.35f, size.height * 0.62f)
            val v = Offset(size.width * 0.44f, size.height * 0.69f)
            val c2 = Offset(size.width * 0.57f, size.height * 0.50f)
            val b = Offset(size.width * 0.74f, size.height * 0.32f)

            rutaCheck.reset()
            rutaCheck.moveTo(a.x, a.y)
            val puntoPluma: Offset = if (pTrazo <= 0.38f) {
                val u = (pTrazo / 0.38f).coerceIn(0f, 1f)
                agregarSubCuadratica(rutaCheck, a, c1, v, u)
            } else {
                agregarSubCuadratica(rutaCheck, a, c1, v, 1f)
                val u = ((pTrazo - 0.38f) / 0.62f).coerceIn(0f, 1f)
                agregarSubCuadratica(rutaCheck, v, c2, b, u)
            }

            drawPath(
                path = rutaCheck,
                color = colorSobrePrimario,
                style = Stroke(
                    width = grosorCheck,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )

            if (pTrazo in 0.04f..0.95f) {
                drawCircle(
                    color = colorSobrePrimario.copy(alpha = 0.55f),
                    radius = grosorCheck * 0.72f,
                    center = puntoPluma,
                )
            }
        }
    }
}

private fun DrawScope.dibujarMarcaGemini(
    centro: Offset,
    radio: Float,
    grosorBorde: Float,
    grosorCheck: Float,
    pSeguro: Float,
    brushAnillo: Brush,
    trazoAnillo: Stroke,
    colorPrimario: Color,
    colorSobrePrimario: Color,
    colorBordeBase: Color,
    acentoEstrella: Color,
    rutaCheck: Path,
) {
    if (pSeguro < 0.99f) {
        drawCircle(
            color = colorBordeBase.copy(alpha = 1f - pSeguro * 0.7f),
            radius = radio,
            center = centro,
            style = Stroke(width = grosorBorde),
        )
    }

    if (pSeguro > 0.01f) {
        val radioCentro = (radio - 1.8.dp.toPx()).coerceAtLeast(1f)
        val pCentro = (pSeguro / 0.60f).coerceIn(0f, 1f)
        drawCircle(
            color = colorPrimario.copy(alpha = pCentro),
            radius = radioCentro * (0.65f + 0.35f * pCentro),
            center = centro,
        )

        val pAnillo = (pSeguro / 0.80f).coerceIn(0f, 1f)
        val tamanoAnillo = Size(radio * 2f, radio * 2f)
        val topLeftAnillo = Offset(centro.x - radio, centro.y - radio)
        drawArc(
            brush = brushAnillo,
            startAngle = -90f + (1f - pAnillo) * 55f,
            sweepAngle = 360f * pAnillo,
            useCenter = false,
            topLeft = topLeftAnillo,
            size = tamanoAnillo,
            alpha = pAnillo,
            style = trazoAnillo,
        )

        val escalaCheck = 0.70f + 0.30f * pSeguro
        scale(scaleX = escalaCheck, scaleY = escalaCheck, pivot = centro) {
            dibujarTrazoCheckSimple(
                ruta = rutaCheck,
                progreso = ((pSeguro - 0.12f) / 0.68f).coerceIn(0f, 1f),
                color = colorSobrePrimario.copy(alpha = pCentro),
                grosor = grosorCheck,
            )
        }

        val esquinaEstrella = Offset(size.width * 0.85f, size.height * 0.15f)
        if (pSeguro < 0.98f) {
            val destello = sin(pSeguro * PI.toFloat()).coerceIn(0f, 1f)
            dibujarEstrellaCruz(
                centro = esquinaEstrella,
                brazo = 4.2.dp.toPx() * destello,
                color = acentoEstrella.copy(alpha = destello),
                conDiagonales = true,
            )
        } else {
            dibujarEstrellaCruz(
                centro = esquinaEstrella,
                brazo = 2.4.dp.toPx(),
                color = acentoEstrella.copy(alpha = 0.92f),
            )
        }
    }
}

private fun DrawScope.dibujarTrazoCheckSimple(
    ruta: Path,
    progreso: Float,
    color: Color,
    grosor: Float,
) {
    if (progreso <= 0.01f) return
    val p0 = Offset(size.width * 0.27f, size.height * 0.53f)
    val p1 = Offset(size.width * 0.43f, size.height * 0.68f)
    val p2 = Offset(size.width * 0.74f, size.height * 0.34f)
    dibujarSegmentosCheck(ruta, p0, p1, p2, progreso, color, grosor)
}

private fun DrawScope.dibujarSegmentosCheck(
    ruta: Path,
    p0: Offset,
    p1: Offset,
    p2: Offset,
    progreso: Float,
    color: Color,
    grosor: Float,
): Offset {
    if (progreso <= 0.01f) return p0
    val puntoCorte = 0.36f
    ruta.reset()
    ruta.moveTo(p0.x, p0.y)
    val punta = if (progreso <= puntoCorte) {
        val u = (progreso / puntoCorte).coerceIn(0f, 1f)
        val actual = mezclarOffset(p0, p1, u)
        ruta.lineTo(actual.x, actual.y)
        actual
    } else {
        ruta.lineTo(p1.x, p1.y)
        val u = ((progreso - puntoCorte) / (1f - puntoCorte)).coerceIn(0f, 1f)
        val actual = mezclarOffset(p1, p2, u)
        ruta.lineTo(actual.x, actual.y)
        actual
    }
    drawPath(
        path = ruta,
        color = color,
        style = Stroke(
            width = grosor,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        ),
    )
    return punta
}

private fun agregarSubCuadratica(
    ruta: Path,
    a: Offset,
    c: Offset,
    b: Offset,
    u: Float,
): Offset {
    val uSeguro = u.coerceIn(0f, 1f)
    val ac = mezclarOffset(a, c, uSeguro)
    val cb = mezclarOffset(c, b, uSeguro)
    val punto = mezclarOffset(ac, cb, uSeguro)
    val ctrl1 = mezclarOffset(a, ac, 2f / 3f)
    val ctrl2 = mezclarOffset(punto, ac, 2f / 3f)
    ruta.cubicTo(ctrl1.x, ctrl1.y, ctrl2.x, ctrl2.y, punto.x, punto.y)
    return punto
}

private fun mezclarOffset(a: Offset, b: Offset, t: Float): Offset =
    Offset(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)

private fun mezclarColor(a: Color, b: Color, t: Float): Color {
    val f = t.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * f,
        green = a.green + (b.green - a.green) * f,
        blue = a.blue + (b.blue - a.blue) * f,
        alpha = a.alpha + (b.alpha - a.alpha) * f,
    )
}

@Preview(showBackground = true, widthDp = 380)
@Composable
private fun VistaPreviaTransicionesTema() {
    Column(
        modifier = Modifier.padding(Espacio.md),
        verticalArrangement = Arrangement.spacedBy(Espacio.md),
    ) {
        TemaVisual.entries.forEachIndexed { indice, modo ->
            TemaConfigurador(
                oscuro = modo == TemaVisual.CODEX || modo == TemaVisual.GEMINI,
                colorDinamico = false,
                visual = modo,
            ) {
                var paso by remember { mutableIntStateOf(0) }
                var seleccionada by remember { mutableStateOf(true) }
                val interaccion = remember { MutableInteractionSource() }

                Surface(
                    shape = Formas.tarjetaDestacada,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .entradaTema(indice),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(Formas.tarjetaDestacada)
                            .clickable(
                                interactionSource = interaccion,
                                indication = null,
                                onClick = { seleccionada = !seleccionada },
                            )
                            .toqueTema(interaccion)
                            .padding(Espacio.md),
                        verticalArrangement = Arrangement.spacedBy(Espacio.sm),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = modo.etiqueta,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(Espacio.sm),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                MarcaSeleccionTema(seleccionada = false)
                                MarcaSeleccionTema(seleccionada = seleccionada)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                CambioDePaso(paso = paso) { pasoActual ->
                                    Text(
                                        text = "Paso ${pasoActual + 1} de 6 · animación propia",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            TextButton(onClick = { paso = (paso + 1) % 6 }) {
                                Text("Siguiente")
                            }
                        }
                    }
                }
            }
        }
    }
}
