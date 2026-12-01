package ia.configurador.app.ui.efectos

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ia.configurador.app.datos.TemaVisual
import ia.configurador.app.ui.componentes.Espacio
import ia.configurador.app.ui.componentes.Formas
import ia.configurador.app.ui.tema.EstiloVisual
import ia.configurador.app.ui.tema.LocalEstiloVisual
import ia.configurador.app.ui.tema.TemaConfigurador
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/**
 * Indicador de carga indeterminada adaptado al modo visual activo.
 * Cuando las animaciones están desactivadas se muestra como un estado fijo legible.
 */
@Composable
fun IndicadorCarga(
    modifier: Modifier = Modifier,
    tamano: Dp = 48.dp,
) {
    val estilo = LocalEstiloVisual.current
    val acentos = recordarAcentosEfectos()
    val duracionMs = when (estilo.visual) {
        TemaVisual.NORMAL -> 1800
        TemaVisual.CODEX -> 1600
        TemaVisual.CLAUDE -> 2400
        TemaVisual.GEMINI -> 1600
    }
    val faseEstado = if (estilo.animaciones) {
        val transicion = rememberInfiniteTransition(label = "IndicadorCarga")
        transicion.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = duracionMs, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "FaseIndicadorCarga",
        )
    } else {
        null
    }

    Spacer(
        modifier = modifier
            .size(tamano)
            .semantics {
                contentDescription = "Cargando"
                progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
            }
            .drawWithCache {
                val minDim = size.minDimension
                val centro = size.center
                val c0 = acentos[0]
                val c1 = acentos[1 % acentos.size]
                val cUltimo = acentos.last()

                val grosorCodex = Stroke(
                    width = (minDim * 0.085f).coerceAtLeast(2f),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                )
                val rutaChevron = Path().apply {
                    moveTo(size.width * 0.14f, size.height * 0.34f)
                    lineTo(size.width * 0.30f, size.height * 0.50f)
                    lineTo(size.width * 0.14f, size.height * 0.66f)
                }

                val radioOrbitaClaude = minDim * 0.38f
                val trazoOrbitaClaude = Stroke(width = (minDim * 0.03f).coerceAtLeast(1f))
                val brushHaloClaude = Brush.radialGradient(
                    colors = listOf(
                        c0.copy(alpha = 0.30f),
                        c1.copy(alpha = 0.12f),
                        Color.Transparent,
                    ),
                    center = Offset.Zero,
                    radius = minDim * 0.44f,
                )

                val radioAnilloGemini = minDim * 0.36f
                val grosorGemini = (minDim * 0.095f).coerceAtLeast(2.5f)
                val trazoGemini = Stroke(width = grosorGemini, cap = StrokeCap.Round)
                val brushAnilloGemini = Brush.sweepGradient(
                    colors = listOf(Color.Transparent, c0.copy(alpha = 0.25f), c1, cUltimo),
                )
                val esquinaAnilloGemini = Offset(
                    centro.x - radioAnilloGemini,
                    centro.y - radioAnilloGemini,
                )
                val tamanoAnilloGemini = Size(radioAnilloGemini * 2f, radioAnilloGemini * 2f)
                val anguloEstrellaRad = Math.toRadians(320.0).toFloat()
                val centroEstrellaGemini = Offset(
                    centro.x + cos(anguloEstrellaRad) * radioAnilloGemini,
                    centro.y + sin(anguloEstrellaRad) * radioAnilloGemini,
                )

                onDrawBehind {
                    val fase = faseEstado?.value ?: 0f
                    when (estilo.visual) {
                        TemaVisual.NORMAL -> {
                            val lado = minDim * 0.24f
                            val radioEsquina = CornerRadius(lado * 0.30f)
                            val apertura = if (estilo.animaciones) {
                                0.5f - 0.5f * cos(fase * 4f * PI.toFloat())
                            } else {
                                0f
                            }
                            val radioOrbita = minDim * (0.17f + 0.13f * apertura)
                            val giroBase = if (estilo.animaciones) fase * 360f else -30f

                            for (i in 0 until 3) {
                                val angulo = Math.toRadians((giroBase + i * 120f).toDouble()).toFloat()
                                val centroPieza = Offset(
                                    centro.x + cos(angulo) * radioOrbita,
                                    centro.y + sin(angulo) * radioOrbita,
                                )
                                val color = acentos[i % acentos.size]
                                rotate(degrees = giroBase + i * 120f + 45f, pivot = centroPieza) {
                                    drawRoundRect(
                                        color = color,
                                        topLeft = Offset(
                                            centroPieza.x - lado / 2f,
                                            centroPieza.y - lado / 2f,
                                        ),
                                        size = Size(lado, lado),
                                        cornerRadius = radioEsquina,
                                    )
                                }
                            }
                        }

                        TemaVisual.CODEX -> {
                            drawPath(path = rutaChevron, color = c0, style = grosorCodex)
                            drawLine(
                                color = c0,
                                start = Offset(size.width * 0.34f, size.height * 0.66f),
                                end = Offset(size.width * 0.48f, size.height * 0.66f),
                                strokeWidth = grosorCodex.width,
                                cap = StrokeCap.Round,
                            )
                            val puntosVisibles = if (estilo.animaciones) {
                                (fase * 4f).toInt().coerceIn(0, 3)
                            } else {
                                3
                            }
                            val radioPunto = (minDim * 0.045f).coerceAtLeast(1.5f)
                            for (p in 0 until puntosVisibles) {
                                drawCircle(
                                    color = c1,
                                    radius = radioPunto,
                                    center = Offset(
                                        size.width * (0.56f + p * 0.10f),
                                        size.height * 0.63f,
                                    ),
                                )
                            }
                            val parpadeo = if (estilo.animaciones) {
                                if ((fase * 8f) % 1f < 0.62f) 0.92f else 0.28f
                            } else {
                                0.85f
                            }
                            val xCursor = size.width * (0.54f + puntosVisibles * 0.10f)
                            drawRect(
                                color = cUltimo.copy(alpha = parpadeo),
                                topLeft = Offset(xCursor, size.height * 0.36f),
                                size = Size(size.width * 0.085f, size.height * 0.31f),
                            )
                        }

                        TemaVisual.CLAUDE -> {
                            val aliento = if (estilo.animaciones) {
                                0.5f - 0.5f * cos(fase * 2f * PI.toFloat())
                            } else {
                                0.35f
                            }
                            val escalaHalo = 0.86f + 0.22f * aliento
                            translate(left = centro.x, top = centro.y) {
                                scale(scaleX = escalaHalo, scaleY = escalaHalo, pivot = Offset.Zero) {
                                    drawCircle(
                                        brush = brushHaloClaude,
                                        radius = minDim * 0.44f,
                                        center = Offset.Zero,
                                    )
                                }
                            }
                            drawCircle(
                                color = c1.copy(alpha = 0.26f),
                                radius = radioOrbitaClaude,
                                center = centro,
                                style = trazoOrbitaClaude,
                            )
                            drawCircle(
                                color = c0,
                                radius = minDim * (0.17f + 0.045f * aliento),
                                center = centro,
                            )
                            val anguloPunto = if (estilo.animaciones) {
                                Math.toRadians((fase * 360f - 90f).toDouble()).toFloat()
                            } else {
                                Math.toRadians(-45.0).toFloat()
                            }
                            val centroSatelite = Offset(
                                centro.x + cos(anguloPunto) * radioOrbitaClaude,
                                centro.y + sin(anguloPunto) * radioOrbitaClaude,
                            )
                            drawCircle(
                                color = cUltimo.copy(alpha = 0.30f),
                                radius = minDim * 0.105f,
                                center = centroSatelite,
                            )
                            drawCircle(
                                color = cUltimo,
                                radius = minDim * 0.062f,
                                center = centroSatelite,
                            )
                        }

                        TemaVisual.GEMINI -> {
                            val anguloGiro = if (estilo.animaciones) fase * 360f else 0f
                            rotate(degrees = anguloGiro, pivot = centro) {
                                drawArc(
                                    brush = brushAnilloGemini,
                                    startAngle = 25f,
                                    sweepAngle = 295f,
                                    useCenter = false,
                                    topLeft = esquinaAnilloGemini,
                                    size = tamanoAnilloGemini,
                                    style = trazoGemini,
                                )
                                dibujarEstrellaCruz(
                                    centro = centroEstrellaGemini,
                                    brazo = minDim * 0.115f,
                                    color = cUltimo,
                                    grosor = (grosorGemini * 0.48f).coerceAtLeast(1.4f),
                                )
                            }
                        }
                    }
                }
            },
    )
}

/**
 * Barra de progreso lineal con el degradado de los acentos del tema y un brillo que la recorre.
 * Pasar `progreso = null` la muestra en modo indeterminado.
 */
@Composable
fun BarraCargaViva(
    progreso: Float?,
    modifier: Modifier = Modifier,
) {
    val estilo = LocalEstiloVisual.current
    val acentos = recordarAcentosEfectos()
    val colorPista = MaterialTheme.colorScheme.surfaceContainerHighest
    val colorBrillo = if (estilo.oscuro) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.surface
    }
    val esIndeterminada = progreso == null
    val progresoSeguro = (progreso ?: 0f).coerceIn(0f, 1f)

    val progresoAnimado = if (!esIndeterminada && estilo.animaciones) {
        animateFloatAsState(
            targetValue = progresoSeguro,
            animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
            label = "ProgresoBarraViva",
        )
    } else {
        null
    }

    val faseBrillo = if (estilo.animaciones) {
        val transicion = rememberInfiniteTransition(label = "BarraCargaViva")
        transicion.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "FaseBrilloBarra",
        )
    } else {
        null
    }

    Spacer(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(min = 160.dp)
            .height(8.dp)
            .semantics {
                progressBarRangeInfo = if (esIndeterminada) {
                    ProgressBarRangeInfo.Indeterminate
                } else {
                    ProgressBarRangeInfo(current = progresoSeguro, range = 0f..1f)
                }
            }
            .drawWithCache {
                val radio = CornerRadius(size.height / 2f, size.height / 2f)
                val rutaPista = Path().apply {
                    addRoundRect(
                        RoundRect(
                            left = 0f,
                            top = 0f,
                            right = size.width,
                            bottom = size.height,
                            topLeftCornerRadius = radio,
                            topRightCornerRadius = radio,
                            bottomRightCornerRadius = radio,
                            bottomLeftCornerRadius = radio,
                        ),
                    )
                }
                val pincelRelleno = Brush.horizontalGradient(colors = acentos)
                val anchoBrillo = max(size.width * 0.28f, size.height * 6f)
                val margenBrillo = size.height * 0.4f
                val pincelBrillo = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        colorBrillo.copy(alpha = 0.45f),
                        Color.Transparent,
                    ),
                    start = Offset(margenBrillo, 0f),
                    end = Offset(margenBrillo + anchoBrillo, size.height * 0.35f),
                )
                val anchoTotalBrillo = anchoBrillo + margenBrillo * 2f

                onDrawBehind {
                    drawPath(path = rutaPista, color = colorPista)

                    val fase = faseBrillo?.value ?: 0f
                    val inicioX: Float
                    val finX: Float
                    if (!esIndeterminada) {
                        val valor = progresoAnimado?.value ?: progresoSeguro
                        inicioX = 0f
                        finX = size.width * valor.coerceIn(0f, 1f)
                    } else if (estilo.animaciones) {
                        val centroSeg = (-0.22f + fase * 1.44f) * size.width
                        val anchoSeg = (0.28f + 0.14f * sin(fase * PI.toFloat())) * size.width
                        inicioX = (centroSeg - anchoSeg / 2f).coerceAtLeast(0f)
                        finX = (centroSeg + anchoSeg / 2f).coerceAtMost(size.width)
                    } else {
                        inicioX = size.width * 0.18f
                        finX = size.width * 0.58f
                    }

                    if (finX > inicioX) {
                        clipPath(rutaPista) {
                            clipRect(left = inicioX, top = 0f, right = finX, bottom = size.height) {
                                drawRect(brush = pincelRelleno)
                                if (estilo.animaciones) {
                                    val anchoActivo = finX - inicioX
                                    val dx = inicioX - anchoTotalBrillo +
                                        fase * (anchoActivo + anchoTotalBrillo * 2f)
                                    translate(left = dx) {
                                        drawRect(
                                            brush = pincelBrillo,
                                            topLeft = Offset.Zero,
                                            size = Size(anchoTotalBrillo, size.height),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
    )
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun VistaPreviaCarga() {
    TemaConfigurador(colorDinamico = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Espacio.md),
                verticalArrangement = Arrangement.spacedBy(Espacio.sm),
            ) {
                TemaVisual.entries.forEach { modo ->
                    CompositionLocalProvider(LocalEstiloVisual provides EstiloVisual(visual = modo)) {
                        Surface(
                            shape = Formas.tarjeta,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(Espacio.md),
                                horizontalArrangement = Arrangement.spacedBy(Espacio.md),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                IndicadorCarga(tamano = 44.dp)
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(Espacio.sm),
                                ) {
                                    Text(
                                        text = modo.etiqueta,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    BarraCargaViva(progreso = 0.65f)
                                    BarraCargaViva(progreso = null)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
