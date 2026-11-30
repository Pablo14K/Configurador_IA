package ia.configurador.app.ui.efectos

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.TextStyle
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
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay

private const val MAX_ELEMENTOS_ESCALONADOS = 8
private const val DEMORA_ESCALONADA_MS = 40L
private const val CANTIDAD_CELEBRACION = 44
private const val DURACION_CELEBRACION_NS = 1_200_000_000L

/**
 * Escala suavemente a 0,97 con resorte mientras [interaccion] está presionada.
 * Si las animaciones están desactivadas, mantiene el elemento quieto.
 */
fun Modifier.rebote(interaccion: InteractionSource): Modifier = composed {
    if (!LocalEstiloVisual.current.animaciones) return@composed this

    val presionado by interaccion.collectIsPressedAsState()
    val escala = animateFloatAsState(
        targetValue = if (presionado) 0.97f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "ReboteEscala",
    )

    graphicsLayer {
        val factor = escala.value
        scaleX = factor
        scaleY = factor
    }
}

/**
 * Entrada escalonada la primera vez que se compone: fundido y subida desde 12 dp,
 * con demora `indice × 40 ms` hasta un máximo de 8 elementos.
 */
fun Modifier.aparecer(indice: Int = 0): Modifier = composed {
    if (!LocalEstiloVisual.current.animaciones || LocalInspectionMode.current) {
        return@composed this
    }

    val progreso = remember { Animatable(0f) }
    val demoraMs = indice.coerceIn(0, MAX_ELEMENTOS_ESCALONADOS) * DEMORA_ESCALONADA_MS

    LaunchedEffect(Unit) {
        if (demoraMs > 0L) delay(demoraMs)
        progreso.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        )
    }

    graphicsLayer {
        val p = progreso.value
        alpha = p
        translationY = (1f - p) * 12.dp.toPx()
    }
}

/**
 * Dibuja un borde con el degradado de acentos del tema girando despacio alrededor de [forma].
 */
fun Modifier.bordeVivo(
    forma: Shape,
    ancho: Dp = 2.dp,
    activo: Boolean = true,
): Modifier = composed {
    if (!activo) return@composed this

    val animaciones = LocalEstiloVisual.current.animaciones
    val acentos = recordarAcentosEfectos()
    val coloresCiclo = remember(acentos) { acentos + acentos.first() }
    val colorMascara = acentos.first().copy(alpha = 1f)

    val anguloEstado = if (animaciones) {
        val transicion = rememberInfiniteTransition(label = "BordeVivo")
        transicion.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 4500, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "AnguloBordeVivo",
        )
    } else {
        remember { mutableFloatStateOf(35f) }
    }

    drawWithCache {
        val anchoPx = ancho.toPx()
        if (size.width <= 0f || size.height <= 0f || anchoPx <= 0f) {
            return@drawWithCache onDrawWithContent { drawContent() }
        }

        val contorno = forma.createOutline(size, layoutDirection, this)
        val pincelSweep = Brush.sweepGradient(colors = coloresCiclo)
        val centro = size.center
        val radioCubierta = hypot(size.width, size.height) * 0.6f
        val rectangulo = Rect(Offset.Zero, size)
        val capaPaint = Paint()
        val trazoDoble = Stroke(width = anchoPx * 2f)

        val rutaAnillo: Path? = when (contorno) {
            is Outline.Rectangle -> {
                val ext = Path().apply { addRect(contorno.rect) }
                if (size.width <= anchoPx * 2f || size.height <= anchoPx * 2f) {
                    ext
                } else {
                    val r = contorno.rect
                    val inte = Path().apply {
                        addRect(
                            Rect(
                                r.left + anchoPx,
                                r.top + anchoPx,
                                r.right - anchoPx,
                                r.bottom - anchoPx,
                            ),
                        )
                    }
                    Path().apply { op(ext, inte, PathOperation.Difference) }
                }
            }

            is Outline.Rounded -> {
                val rr = contorno.roundRect
                val ext = Path().apply { addRoundRect(rr) }
                if (size.width <= anchoPx * 2f || size.height <= anchoPx * 2f) {
                    ext
                } else {
                    val inte = Path().apply {
                        addRoundRect(
                            RoundRect(
                                left = rr.left + anchoPx,
                                top = rr.top + anchoPx,
                                right = rr.right - anchoPx,
                                bottom = rr.bottom - anchoPx,
                                topLeftCornerRadius = CornerRadius(
                                    (rr.topLeftCornerRadius.x - anchoPx).coerceAtLeast(0f),
                                    (rr.topLeftCornerRadius.y - anchoPx).coerceAtLeast(0f),
                                ),
                                topRightCornerRadius = CornerRadius(
                                    (rr.topRightCornerRadius.x - anchoPx).coerceAtLeast(0f),
                                    (rr.topRightCornerRadius.y - anchoPx).coerceAtLeast(0f),
                                ),
                                bottomRightCornerRadius = CornerRadius(
                                    (rr.bottomRightCornerRadius.x - anchoPx).coerceAtLeast(0f),
                                    (rr.bottomRightCornerRadius.y - anchoPx).coerceAtLeast(0f),
                                ),
                                bottomLeftCornerRadius = CornerRadius(
                                    (rr.bottomLeftCornerRadius.x - anchoPx).coerceAtLeast(0f),
                                    (rr.bottomLeftCornerRadius.y - anchoPx).coerceAtLeast(0f),
                                ),
                            ),
                        )
                    }
                    Path().apply { op(ext, inte, PathOperation.Difference) }
                }
            }

            is Outline.Generic -> null
        }

        onDrawWithContent {
            drawContent()
            val angulo = anguloEstado.value
            if (rutaAnillo != null) {
                clipPath(rutaAnillo) {
                    rotate(degrees = angulo, pivot = centro) {
                        drawCircle(
                            brush = pincelSweep,
                            radius = radioCubierta,
                            center = centro,
                        )
                    }
                }
            } else if (contorno is Outline.Generic) {
                clipPath(contorno.path) {
                    drawIntoCanvas { lienzo ->
                        lienzo.saveLayer(rectangulo, capaPaint)
                        drawPath(
                            path = contorno.path,
                            color = colorMascara,
                            style = trazoDoble,
                        )
                        rotate(degrees = angulo, pivot = centro) {
                            drawCircle(
                                brush = pincelSweep,
                                radius = radioCubierta,
                                center = centro,
                                blendMode = BlendMode.SrcIn,
                            )
                        }
                        lienzo.restore()
                    }
                }
            }
        }
    }
}

/**
 * Recorre el elemento con una banda de brillo diagonal mientras [activo] es verdadero.
 */
fun Modifier.brilloCarga(activo: Boolean = true): Modifier = composed {
    if (!activo) return@composed this

    val estilo = LocalEstiloVisual.current
    val animaciones = estilo.animaciones
    val colorBrillo = if (estilo.oscuro) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.surface
    }
    val colorAcento = recordarAcentosEfectos().first()

    val faseEstado = if (animaciones) {
        val transicion = rememberInfiniteTransition(label = "BrilloCarga")
        transicion.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1250, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "FaseBrilloCarga",
        )
    } else {
        null
    }

    drawWithCache {
        val anchoBanda = max(size.width * 0.45f, 120f)
        val margenDiag = size.height * 0.5f
        val anchoTotalBanda = anchoBanda + margenDiag * 2f
        val pincel = Brush.linearGradient(
            colors = listOf(
                Color.Transparent,
                colorAcento.copy(alpha = 0.14f),
                colorBrillo.copy(alpha = 0.34f),
                colorAcento.copy(alpha = 0.14f),
                Color.Transparent,
            ),
            start = Offset(margenDiag, 0f),
            end = Offset(margenDiag + anchoBanda, size.height * 0.35f),
        )

        onDrawWithContent {
            drawContent()
            if (!animaciones) {
                drawRect(color = colorBrillo.copy(alpha = 0.08f))
            } else {
                val fase = faseEstado?.value ?: 0f
                val recorrido = size.width + anchoTotalBanda * 2f
                val dx = -anchoTotalBanda + fase * recorrido
                clipRect {
                    translate(left = dx, top = 0f) {
                        drawRect(
                            brush = pincel,
                            topLeft = Offset.Zero,
                            size = Size(anchoTotalBanda, size.height),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Texto con el degradado de los acentos del tema desplazándose suavemente, pensado para títulos.
 */
@Composable
fun TextoVivo(
    texto: String,
    estilo: TextStyle,
    modifier: Modifier = Modifier,
) {
    val animaciones = LocalEstiloVisual.current.animaciones
    val acentos = recordarAcentosEfectos()
    val coloresCiclo = remember(acentos) { acentos + acentos.first() }
    var anchoPx by remember { mutableFloatStateOf(0f) }
    var altoPx by remember { mutableFloatStateOf(0f) }

    val progreso = if (animaciones) {
        val transicion = rememberInfiniteTransition(label = "TextoVivo")
        val valor by transicion.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "DesplazamientoTextoVivo",
        )
        valor
    } else {
        0f
    }

    val anchoEfectivo = if (anchoPx > 1f) anchoPx else 300f
    val pendienteY = altoPx * 0.2f
    val dx = progreso * anchoEfectivo
    val dy = progreso * pendienteY
    val pincel = Brush.linearGradient(
        colors = coloresCiclo,
        start = Offset(dx, dy),
        end = Offset(dx + anchoEfectivo, dy + pendienteY),
        tileMode = TileMode.Repeated,
    )

    Text(
        text = texto,
        style = estilo.merge(TextStyle(brush = pincel)),
        modifier = modifier.onSizeChanged {
            anchoPx = it.width.toFloat()
            altoPx = it.height.toFloat()
        },
    )
}

/**
 * Estallido breve de partículas (~1,2 s) con los acentos del modo cada vez que [disparo] cambia a > 0.
 * No intercepta ni consume eventos táctiles.
 */
@Composable
fun Celebracion(
    disparo: Int,
    modifier: Modifier = Modifier,
) {
    val estilo = LocalEstiloVisual.current
    val acentos = recordarAcentosEfectos()
    val enInspeccion = LocalInspectionMode.current
    val estado = remember { EstadoCelebracion() }
    val progreso = remember(disparo, estilo.animaciones, enInspeccion) {
        estado.preparar(if (disparo > 0) disparo else 1)
        mutableFloatStateOf(
            when {
                !estilo.animaciones || disparo <= 0 -> 1f
                enInspeccion -> 0.36f
                else -> 0f
            },
        )
    }

    LaunchedEffect(disparo, estilo.animaciones, enInspeccion) {
        if (enInspeccion || !estilo.animaciones || disparo <= 0) return@LaunchedEffect
        val inicioNs = withFrameNanos { it }
        while (true) {
            val ahoraNs = withFrameNanos { it }
            val transcurrido = (ahoraNs - inicioNs).coerceAtLeast(0L)
            val p = (transcurrido.toFloat() / DURACION_CELEBRACION_NS.toFloat()).coerceIn(0f, 1f)
            progreso.floatValue = p
            if (p >= 1f) break
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val p = progreso.floatValue
        if (p >= 1f || disparo <= 0) return@Canvas
        estado.dibujar(this, p, acentos, estilo.visual)
    }
}

/**
 * Envuelve un ícono o botón principal con un halo suave que respira detrás del contenido.
 */
@Composable
fun PulsoVivo(
    modifier: Modifier = Modifier,
    contenido: @Composable () -> Unit,
) {
    val animaciones = LocalEstiloVisual.current.animaciones
    val acentos = recordarAcentosEfectos()
    val faseEstado = if (animaciones) {
        val transicion = rememberInfiniteTransition(label = "PulsoVivo")
        transicion.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "FasePulsoVivo",
        )
    } else {
        null
    }

    Box(
        modifier = modifier.drawBehind {
            val fase = faseEstado?.value ?: 0.35f
            val aliento = if (animaciones) 0.5f - 0.5f * cos(fase * 2f * PI.toFloat()) else 0.4f
            val baseRadio = min(size.width, size.height) / 2f

            val expInterior = (3.dp.toPx() + 5.dp.toPx() * aliento)
            val radioInterior = baseRadio + expInterior
            drawRoundRect(
                color = acentos[0].copy(alpha = 0.08f + 0.11f * aliento),
                topLeft = Offset(-expInterior, -expInterior),
                size = Size(size.width + expInterior * 2f, size.height + expInterior * 2f),
                cornerRadius = CornerRadius(radioInterior, radioInterior),
            )

            if (animaciones) {
                val expOnda = fase * 11.dp.toPx()
                val radioOnda = baseRadio + expOnda
                val alfaOnda = (1f - fase) * 0.16f
                drawRoundRect(
                    color = acentos.last().copy(alpha = alfaOnda),
                    topLeft = Offset(-expOnda, -expOnda),
                    size = Size(size.width + expOnda * 2f, size.height + expOnda * 2f),
                    cornerRadius = CornerRadius(radioOnda, radioOnda),
                )
            }
        },
        contentAlignment = Alignment.Center,
    ) {
        contenido()
    }
}

private class EstadoCelebracion {
    private val angulo = FloatArray(CANTIDAD_CELEBRACION)
    private val velocidad = FloatArray(CANTIDAD_CELEBRACION)
    private val tamanoDp = FloatArray(CANTIDAD_CELEBRACION)
    private val rotacionInicial = FloatArray(CANTIDAD_CELEBRACION)
    private val velocidadRot = FloatArray(CANTIDAD_CELEBRACION)
    private val gravedadFactor = FloatArray(CANTIDAD_CELEBRACION)
    private val tipoForma = IntArray(CANTIDAD_CELEBRACION)
    private val indiceColor = IntArray(CANTIDAD_CELEBRACION)

    fun preparar(semilla: Int) {
        val rng = Random(semilla * 9973L + 41L)
        for (i in 0 until CANTIDAD_CELEBRACION) {
            angulo[i] = (i.toFloat() / CANTIDAD_CELEBRACION.toFloat()) * (2f * PI.toFloat()) +
                (rng.nextFloat() - 0.5f) * 0.32f
            velocidad[i] = 0.34f + rng.nextFloat() * 0.66f
            tamanoDp[i] = 3.2f + rng.nextFloat() * 4.2f
            rotacionInicial[i] = rng.nextFloat() * 360f
            velocidadRot[i] = (rng.nextFloat() - 0.5f) * 420f
            gravedadFactor[i] = 0.7f + rng.nextFloat() * 0.6f
            tipoForma[i] = i % 3
            indiceColor[i] = i
        }
    }

    fun dibujar(
        scope: androidx.compose.ui.graphics.drawscope.DrawScope,
        p: Float,
        acentos: List<Color>,
        visual: TemaVisual,
    ) = with(scope) {
        val origen = Offset(size.width * 0.5f, size.height * 0.44f)
        val alcanceBase = min(size.width, size.height) * 0.48f
        val desplazamientoFrenado = 1f - exp(-4.2f * p)
        val caidaBase = 56.dp.toPx() * p * p
        val alfa = when {
            p < 0.08f -> p / 0.08f
            p < 0.58f -> 1f
            else -> ((1f - p) / 0.42f).coerceIn(0f, 1f)
        }
        val escalaTamano = 1f - 0.35f * p

        for (i in 0 until CANTIDAD_CELEBRACION) {
            val dist = alcanceBase * velocidad[i] * desplazamientoFrenado
            val x = origen.x + cos(angulo[i]) * dist
            val y = origen.y + sin(angulo[i]) * dist + caidaBase * gravedadFactor[i]
            val pos = Offset(x, y)
            val color = acentos[indiceColor[i] % acentos.size].copy(alpha = alfa * 0.92f)
            val tam = tamanoDp[i].dp.toPx() * escalaTamano

            when {
                visual == TemaVisual.GEMINI && tipoForma[i] == 2 -> {
                    dibujarEstrellaCruz(centro = pos, brazo = tam * 1.15f, color = color)
                }

                tipoForma[i] == 0 -> {
                    drawCircle(color = color, radius = tam * 0.75f, center = pos)
                }

                else -> {
                    val rot = rotacionInicial[i] + velocidadRot[i] * p
                    val anchoChip = tam * 1.6f
                    val altoChip = tam * 0.78f
                    rotate(degrees = rot, pivot = pos) {
                        drawRoundRect(
                            color = color,
                            topLeft = Offset(pos.x - anchoChip / 2f, pos.y - altoChip / 2f),
                            size = Size(anchoChip, altoChip),
                            cornerRadius = CornerRadius(altoChip / 2f, altoChip / 2f),
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun VistaPreviaMovimiento() {
    TemaConfigurador(colorDinamico = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Espacio.md),
                verticalArrangement = Arrangement.spacedBy(Espacio.sm),
            ) {
                TemaVisual.entries.forEachIndexed { indice, modo ->
                    CompositionLocalProvider(LocalEstiloVisual provides EstiloVisual(visual = modo)) {
                        val interaccion = remember { MutableInteractionSource() }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aparecer(indice)
                                .bordeVivo(forma = Formas.tarjeta, activo = true),
                        ) {
                            Surface(
                                shape = Formas.tarjeta,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(Espacio.md),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(Espacio.xs),
                                        ) {
                                            TextoVivo(
                                                texto = modo.etiqueta,
                                                estilo = MaterialTheme.typography.titleMedium.copy(
                                                    fontWeight = FontWeight.Bold,
                                                ),
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(0.75f)
                                                    .height(10.dp)
                                                    .brilloCarga(activo = true),
                                            )
                                        }
                                        PulsoVivo {
                                            Button(
                                                onClick = {},
                                                interactionSource = interaccion,
                                                modifier = Modifier.rebote(interaccion),
                                            ) {
                                                Text("Exportar")
                                            }
                                        }
                                    }
                                    Celebracion(
                                        disparo = 1,
                                        modifier = Modifier.matchParentSize(),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
