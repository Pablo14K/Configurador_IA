package ia.configurador.app.ui.tema

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ia.configurador.app.datos.TemaVisual
import ia.configurador.app.ui.componentes.Espacio
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private const val DURACION_CICLO_MS = 12_000
private val DOS_PI = (2.0 * PI).toFloat()
private val PI_FLOAT = PI.toFloat()

private data class NodoNormal(
    val cx: Float,
    val cy: Float,
    val ampX: Float,
    val ampY: Float,
    val frecuencia: Float,
    val fase: Float,
    val indiceAcento: Int,
)

private data class GotaCodex(
    val xFrac: Float,
    val yBase: Float,
    val velocidad: Float,
    val indiceGlifo: Int,
    val indiceAcento: Int,
)

private data class BrasaClaude(
    val xBase: Float,
    val yBase: Float,
    val velocidad: Float,
    val amplitudX: Float,
    val fase: Float,
    val radioDp: Float,
    val indiceAcento: Int,
)

private data class EstrellaGemini(
    val xFrac: Float,
    val yFrac: Float,
    val frecuencia: Float,
    val fase: Float,
    val radioDp: Float,
    val indiceAcento: Int,
)

private val NODOS_NORMAL = listOf(
    NodoNormal(0.18f, 0.30f, 0.05f, 0.08f, 1f, 0.0f, 0),
    NodoNormal(0.40f, 0.24f, 0.06f, 0.07f, 1f, 1.3f, 1),
    NodoNormal(0.64f, 0.34f, 0.05f, 0.09f, 2f, 2.1f, 0),
    NodoNormal(0.84f, 0.26f, 0.04f, 0.07f, 1f, 3.4f, 2),
    NodoNormal(0.28f, 0.70f, 0.06f, 0.07f, 2f, 4.2f, 1),
    NodoNormal(0.54f, 0.66f, 0.06f, 0.08f, 1f, 5.1f, 2),
    NodoNormal(0.78f, 0.72f, 0.05f, 0.06f, 1f, 0.7f, 0),
)

private val CARACTERES_CODEX = listOf("0", "1", ">", "_", "{", "}", "/", ";")

private val GOTAS_CODEX = listOf(
    GotaCodex(0.14f, 0.14f, 1f, 0, 0),
    GotaCodex(0.30f, 0.56f, 2f, 4, 1),
    GotaCodex(0.46f, 0.26f, 1f, 1, 2),
    GotaCodex(0.62f, 0.68f, 1f, 6, 0),
    GotaCodex(0.76f, 0.18f, 2f, 5, 1),
    GotaCodex(0.89f, 0.44f, 1f, 7, 2),
)

private val BRASAS_CLAUDE = listOf(
    BrasaClaude(0.15f, 0.22f, 1f, 0.03f, 0.2f, 2.2f, 0),
    BrasaClaude(0.26f, 0.68f, 2f, 0.04f, 1.1f, 1.8f, 1),
    BrasaClaude(0.38f, 0.42f, 1f, 0.03f, 2.3f, 2.5f, 0),
    BrasaClaude(0.49f, 0.80f, 2f, 0.05f, 3.0f, 1.7f, 2),
    BrasaClaude(0.58f, 0.28f, 1f, 0.04f, 4.1f, 2.3f, 1),
    BrasaClaude(0.68f, 0.60f, 1f, 0.03f, 5.0f, 2.0f, 0),
    BrasaClaude(0.78f, 0.36f, 2f, 0.04f, 0.9f, 1.9f, 2),
    BrasaClaude(0.87f, 0.74f, 1f, 0.03f, 2.7f, 2.1f, 1),
    BrasaClaude(0.33f, 0.14f, 1f, 0.02f, 4.6f, 1.6f, 1),
    BrasaClaude(0.63f, 0.16f, 2f, 0.03f, 1.8f, 1.7f, 0),
)

private val ESTRELLAS_GEMINI = listOf(
    EstrellaGemini(0.14f, 0.24f, 2f, 0.3f, 1.8f, 0),
    EstrellaGemini(0.28f, 0.66f, 3f, 1.4f, 1.5f, 1),
    EstrellaGemini(0.38f, 0.20f, 4f, 2.2f, 2.1f, 2),
    EstrellaGemini(0.48f, 0.50f, 2f, 3.5f, 1.6f, 0),
    EstrellaGemini(0.60f, 0.28f, 3f, 4.4f, 1.9f, 1),
    EstrellaGemini(0.68f, 0.74f, 4f, 0.8f, 1.5f, 2),
    EstrellaGemini(0.78f, 0.36f, 2f, 2.9f, 2.0f, 0),
    EstrellaGemini(0.88f, 0.62f, 3f, 5.1f, 1.7f, 1),
    EstrellaGemini(0.22f, 0.44f, 4f, 1.9f, 1.4f, 2),
    EstrellaGemini(0.82f, 0.18f, 2f, 3.8f, 1.5f, 0),
)

private fun descripcionDe(visual: TemaVisual): String = when (visual) {
    TemaVisual.NORMAL -> "Índigo sereno, con los colores de tu teléfono"
    TemaVisual.CODEX -> "Terminal: verde menta sobre grafito"
    TemaVisual.CLAUDE -> "Cálido: terracota sobre marfil"
    TemaVisual.GEMINI -> "Cósmico: azul, violeta y rosa"
}

/**
 * Grilla de 2 columnas para elegir el tema visual ([TemaVisual]) de la aplicación. Cada tarjeta muestra una miniatura
 * animada (o quieta si [LocalEstiloVisual] tiene las animaciones desactivadas) en la paleta propia de ese modo.
 */
@Composable
fun SelectorTemaVisual(
    actual: TemaVisual,
    oscuro: Boolean,
    alElegir: (TemaVisual) -> Unit,
    modifier: Modifier = Modifier,
) {
    val filas = remember { TemaVisual.entries.chunked(2) }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(Espacio.sm),
    ) {
        for (fila in filas) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(Espacio.sm),
            ) {
                for (visual in fila) {
                    TarjetaTemaVisual(
                        visual = visual,
                        oscuro = oscuro,
                        elegida = visual == actual,
                        alElegir = { alElegir(visual) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                }
                if (fila.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun TarjetaTemaVisual(
    visual: TemaVisual,
    oscuro: Boolean,
    elegida: Boolean,
    alElegir: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val animacionesActivas = LocalEstiloVisual.current.animaciones
    val estiloModo = remember(visual, oscuro) { estiloDe(visual, oscuro) }
    val esquemaModo = remember(visual, oscuro) { esquemaDe(visual, oscuro) }
    val formasModo = remember(visual) { formasDe(visual) }
    val formaTarjeta = formasModo.large
    val formaMiniatura = formasModo.medium
    val acentoPrincipal = estiloModo.acentos.first()

    val escala = remember { Animatable(1f) }
    var eraElegida by remember { mutableStateOf(elegida) }
    LaunchedEffect(elegida, animacionesActivas) {
        if (elegida && !eraElegida && animacionesActivas) {
            escala.snapTo(1f)
            escala.animateTo(0.95f, animationSpec = tween(durationMillis = 75))
            escala.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
        } else if (!animacionesActivas) {
            escala.snapTo(1f)
        }
        eraElegida = elegida
    }

    val progresoState = if (animacionesActivas) {
        val transicion = rememberInfiniteTransition(label = "miniatura_${visual.name}")
        transicion.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = DURACION_CICLO_MS, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "progreso_${visual.name}",
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

    Surface(
        shape = formaTarjeta,
        color = if (elegida) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = if (elegida) 2.dp else 1.dp,
            color = if (elegida) acentoPrincipal else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = modifier
            .heightIn(min = Espacio.toqueMinimo)
            .graphicsLayer {
                scaleX = escala.value
                scaleY = escala.value
            }
            .clip(formaTarjeta)
            .semantics(mergeDescendants = true) {}
            .selectable(
                selected = elegida,
                role = Role.RadioButton,
                onClick = alElegir,
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(Espacio.sm),
            verticalArrangement = Arrangement.spacedBy(Espacio.sm),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(72.dp)
                    .clip(formaMiniatura)
                    .border(
                        width = 1.dp,
                        color = esquemaModo.outlineVariant.copy(alpha = 0.5f),
                        shape = formaMiniatura,
                    ),
            ) {
                MiniaturaModo(
                    visual = visual,
                    estilo = estiloModo,
                    esquema = esquemaModo,
                    leerProgreso = { progresoState.value },
                    modifier = Modifier.fillMaxSize(),
                )
                if (elegida) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(Espacio.xs)
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(esquemaModo.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = esquemaModo.onPrimary,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Espacio.xs),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = visual.etiqueta,
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = estiloModo.tipografiaTitulos),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = descripcionDe(visual),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun MiniaturaModo(
    visual: TemaVisual,
    estilo: EstiloVisual,
    esquema: ColorScheme,
    leerProgreso: () -> Float,
    modifier: Modifier = Modifier,
) {
    val densidad = LocalDensity.current
    val fondoDegradado = remember(estilo) {
        val alfa0 = if (estilo.oscuro) 0.24f else 0.16f
        val alfa1 = if (estilo.oscuro) 0.18f else 0.12f
        Brush.linearGradient(
            colors = listOf(
                estilo.fondoBase,
                estilo.acentos[0].copy(alpha = alfa0),
                estilo.acentos[1].copy(alpha = alfa1),
            ),
        )
    }

    val radioBrilloClaudePx = remember(densidad) { with(densidad) { 68.dp.toPx() } }
    val brilloClaude = remember(estilo, radioBrilloClaudePx) {
        Brush.radialGradient(
            colors = listOf(
                estilo.acentos[1].copy(alpha = if (estilo.oscuro) 0.34f else 0.22f),
                estilo.acentos[0].copy(alpha = if (estilo.oscuro) 0.14f else 0.08f),
                Color.Transparent,
            ),
            center = Offset.Zero,
            radius = radioBrilloClaudePx,
        )
    }

    val radioAuroraPx = remember(densidad) { with(densidad) { 54.dp.toPx() } }
    val aurorasGemini = remember(estilo, radioAuroraPx) {
        val alfaCentro = if (estilo.oscuro) 0.42f else 0.28f
        val alfaMedio = if (estilo.oscuro) 0.16f else 0.10f
        estilo.acentos.map { color ->
            Brush.radialGradient(
                colors = listOf(
                    color.copy(alpha = alfaCentro),
                    color.copy(alpha = alfaMedio),
                    Color.Transparent,
                ),
                center = Offset.Zero,
                radius = radioAuroraPx,
            )
        }
    }

    val xsNodos = remember { FloatArray(NODOS_NORMAL.size) }
    val ysNodos = remember { FloatArray(NODOS_NORMAL.size) }

    val medidor = rememberTextMeasurer()
    val glifosCodex = remember(medidor) {
        CARACTERES_CODEX.map { caracter ->
            medidor.measure(
                text = caracter,
                style = TextStyle(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                ),
            )
        }
    }
    val promptCodex = remember(medidor) {
        medidor.measure(
            text = ">",
            style = TextStyle(
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
            ),
        )
    }

    Canvas(modifier = modifier.clipToBounds()) {
        drawRect(color = estilo.fondoBase)
        drawRect(brush = fondoDegradado)
        val t = leerProgreso()
        when (visual) {
            TemaVisual.NORMAL -> dibujarNormal(estilo, t, xsNodos, ysNodos)
            TemaVisual.CODEX -> dibujarCodex(estilo, t, glifosCodex, promptCodex)
            TemaVisual.CLAUDE -> dibujarClaude(estilo, t, brilloClaude, radioBrilloClaudePx)
            TemaVisual.GEMINI -> dibujarGemini(estilo, esquema, t, aurorasGemini, radioAuroraPx)
        }
    }
}

private fun DrawScope.dibujarNormal(
    estilo: EstiloVisual,
    t: Float,
    xs: FloatArray,
    ys: FloatArray,
) {
    val grosorLinea = 1.2.dp.toPx()
    val radioNodo = 2.6.dp.toPx()
    val distanciaMax = size.width * 0.44f
    val colorLineaBase = estilo.acentos[0]

    for (i in NODOS_NORMAL.indices) {
        val nodo = NODOS_NORMAL[i]
        val angulo = DOS_PI * (t * nodo.frecuencia + nodo.fase)
        xs[i] = size.width * (nodo.cx + nodo.ampX * cos(angulo))
        ys[i] = size.height * (nodo.cy + nodo.ampY * sin(angulo))
    }

    for (i in NODOS_NORMAL.indices) {
        for (j in i + 1 until NODOS_NORMAL.size) {
            val dx = xs[j] - xs[i]
            val dy = ys[j] - ys[i]
            val distancia = hypot(dx, dy)
            if (distancia < distanciaMax) {
                val factor = 1f - (distancia / distanciaMax)
                val alfa = factor * if (estilo.oscuro) 0.58f else 0.45f
                drawLine(
                    color = colorLineaBase.copy(alpha = alfa),
                    start = Offset(xs[i], ys[i]),
                    end = Offset(xs[j], ys[j]),
                    strokeWidth = grosorLinea,
                    cap = StrokeCap.Round,
                )
            }
        }
    }

    for (i in NODOS_NORMAL.indices) {
        val colorNodo = estilo.acentos[NODOS_NORMAL[i].indiceAcento % estilo.acentos.size]
        val centro = Offset(xs[i], ys[i])
        drawCircle(
            color = colorNodo.copy(alpha = 0.24f),
            radius = radioNodo * 2.2f,
            center = centro,
        )
        drawCircle(
            color = colorNodo,
            radius = radioNodo,
            center = centro,
        )
    }
}

private fun DrawScope.dibujarCodex(
    estilo: EstiloVisual,
    t: Float,
    glifos: List<TextLayoutResult>,
    prompt: TextLayoutResult,
) {
    val separacionEstela = 0.16f
    for (gota in GOTAS_CODEX) {
        val color = estilo.acentos[gota.indiceAcento % estilo.acentos.size]
        val glifoPrincipal = glifos[gota.indiceGlifo % glifos.size]
        val glifoCola = glifos[(gota.indiceGlifo + 3) % glifos.size]
        val yFraccion = (gota.yBase + t * gota.velocidad) % 1f
        val yColaFraccion = (yFraccion - separacionEstela + 1f) % 1f
        val x = (size.width * gota.xFrac) - glifoPrincipal.size.width * 0.5f
        val recorridoAlto = (size.height - glifoPrincipal.size.height).coerceAtLeast(1f)

        val alfaPrincipal = sin(PI_FLOAT * yFraccion).coerceIn(0f, 1f) * 0.92f
        val alfaCola = sin(PI_FLOAT * yColaFraccion).coerceIn(0f, 1f) * 0.42f

        drawText(
            textLayoutResult = glifoCola,
            color = color.copy(alpha = alfaCola),
            topLeft = Offset(x, yColaFraccion * recorridoAlto),
        )
        drawText(
            textLayoutResult = glifoPrincipal,
            color = color.copy(alpha = alfaPrincipal),
            topLeft = Offset(x, yFraccion * recorridoAlto),
        )
    }

    val margen = 8.dp.toPx()
    val cursorAncho = 6.dp.toPx()
    val cursorAlto = 10.dp.toPx()
    val baseY = size.height - cursorAlto - margen
    val promptY = baseY - ((prompt.size.height - cursorAlto) * 0.5f)
    val parpadeo = cos(DOS_PI * 6f * t)
    val alfaCursor = if (parpadeo >= -0.15f) 0.92f else 0.16f

    drawText(
        textLayoutResult = prompt,
        color = estilo.acentos[1],
        topLeft = Offset(margen, promptY),
    )
    drawRect(
        color = estilo.acentos[0].copy(alpha = alfaCursor),
        topLeft = Offset(margen + prompt.size.width + 3.dp.toPx(), baseY),
        size = Size(cursorAncho, cursorAlto),
    )
}

private fun DrawScope.dibujarClaude(
    estilo: EstiloVisual,
    t: Float,
    brilloFondo: Brush,
    radioBrilloPx: Float,
) {
    translate(left = size.width * 0.5f, top = size.height * 0.92f) {
        drawCircle(
            brush = brilloFondo,
            radius = radioBrilloPx,
            center = Offset.Zero,
        )
    }

    for (brasa in BRASAS_CLAUDE) {
        val vida = (brasa.yBase + t * brasa.velocidad) % 1f
        val y = size.height * (1f - vida)
        val x = size.width * (brasa.xBase + brasa.amplitudX * sin(DOS_PI * (t * 2f + brasa.fase)))
        val alfa = sin(PI_FLOAT * vida).coerceIn(0f, 1f)
        val radioBase = brasa.radioDp.dp.toPx()
        val radioActual = radioBase * (1.15f - 0.35f * vida)
        val color = estilo.acentos[brasa.indiceAcento % estilo.acentos.size]
        val centro = Offset(x, y)

        drawCircle(
            color = color.copy(alpha = alfa * 0.24f),
            radius = radioActual * 2.5f,
            center = centro,
        )
        drawCircle(
            color = color.copy(alpha = alfa * 0.9f),
            radius = radioActual,
            center = centro,
        )
    }
}

private fun DrawScope.dibujarGemini(
    estilo: EstiloVisual,
    esquema: ColorScheme,
    t: Float,
    auroras: List<Brush>,
    radioAuroraPx: Float,
) {
    val angulo = DOS_PI * t
    val cx0 = size.width * (0.24f + 0.12f * cos(angulo))
    val cy0 = size.height * (0.42f + 0.16f * sin(angulo))
    val cx1 = size.width * (0.56f + 0.14f * cos(angulo + 2.1f))
    val cy1 = size.height * (0.58f + 0.14f * sin(angulo + 2.1f))
    val cx2 = size.width * (0.80f + 0.10f * cos(angulo + 4.2f))
    val cy2 = size.height * (0.34f + 0.16f * sin(angulo + 4.2f))

    translate(left = cx0, top = cy0) {
        drawCircle(brush = auroras[0], radius = radioAuroraPx, center = Offset.Zero)
    }
    translate(left = cx1, top = cy1) {
        drawCircle(brush = auroras[1 % auroras.size], radius = radioAuroraPx, center = Offset.Zero)
    }
    translate(left = cx2, top = cy2) {
        drawCircle(brush = auroras[2 % auroras.size], radius = radioAuroraPx, center = Offset.Zero)
    }

    for (estrella in ESTRELLAS_GEMINI) {
        val pulso = 0.5f + 0.5f * cos(DOS_PI * estrella.frecuencia * t + estrella.fase)
        val alfa = 0.28f + 0.72f * pulso
        val radio = estrella.radioDp.dp.toPx() * (0.75f + 0.45f * pulso)
        val centro = Offset(size.width * estrella.xFrac, size.height * estrella.yFrac)
        val colorHalo = estilo.acentos[estrella.indiceAcento % estilo.acentos.size]
        val colorNucleo = if (estilo.oscuro) esquema.onBackground else colorHalo

        drawCircle(
            color = colorHalo.copy(alpha = alfa * 0.30f),
            radius = radio * 2.4f,
            center = centro,
        )
        drawCircle(
            color = colorNucleo.copy(alpha = alfa),
            radius = radio,
            center = centro,
        )
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun VistaPreviaSelectorTemaVisual() {
    var elegido by remember { mutableStateOf(TemaVisual.GEMINI) }
    TemaConfigurador(oscuro = true, colorDinamico = false, visual = elegido) {
        Surface(color = MaterialTheme.colorScheme.background) {
            SelectorTemaVisual(
                actual = elegido,
                oscuro = true,
                alElegir = { elegido = it },
                modifier = Modifier.padding(Espacio.md),
            )
        }
    }
}
