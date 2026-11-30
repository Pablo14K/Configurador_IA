package ia.configurador.app.ui.efectos

import android.graphics.Bitmap
import android.graphics.Paint as AndroidPaint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import ia.configurador.app.datos.TemaVisual
import ia.configurador.app.ui.componentes.Espacio
import ia.configurador.app.ui.componentes.Formas
import ia.configurador.app.ui.tema.EstiloVisual
import ia.configurador.app.ui.tema.LocalEstiloVisual
import ia.configurador.app.ui.tema.TemaConfigurador
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

private const val MAX_NODOS_NORMAL = 26
private const val COLUMNAS_CODEX = 16
private const val GLIFOS_POR_COLUMNA = 3
private const val MAX_GLIFOS_CODEX = COLUMNAS_CODEX * GLIFOS_POR_COLUMNA // 48 <= 60
private const val MAX_BRASAS_CLAUDE = 42
private const val MAX_ESTRELLAS_GEMINI = 36
private const val CANTIDAD_AURORAS = 4
private const val RADIO_BRUSH_BASE = 250f
private const val TAMANO_GRANO_PX = 96

private val GLIFOS_CODEX = arrayOf("{", "}", "[", "]", "<", ">", "/", "=", ";", "0", "1", "λ")

/**
 * Capa de fondo animada a pantalla completa para dibujar detrás del contenido,
 * adaptada al modo visual activo y pausada automáticamente cuando la pantalla no está visible.
 */
@Composable
fun FondoVivo(modifier: Modifier = Modifier) {
    val estilo = LocalEstiloVisual.current
    val acentos = recordarAcentosEfectos()
    val colorBrillo = MaterialTheme.colorScheme.onSurface
    val colorSombra = MaterialTheme.colorScheme.surface
    val propietarioCiclo = LocalLifecycleOwner.current
    val estado = remember { EstadoFondoVivo() }
    val fotograma = remember { mutableLongStateOf(0L) }
    var enPrimerPlano by remember { mutableStateOf(false) }

    LifecycleResumeEffect(estilo.animaciones, lifecycleOwner = propietarioCiclo) {
        enPrimerPlano = estilo.animaciones
        onPauseOrDispose {
            enPrimerPlano = false
        }
    }

    LaunchedEffect(estilo.animaciones, enPrimerPlano, estilo.visual) {
        if (!estilo.animaciones || !enPrimerPlano) return@LaunchedEffect
        var ultimoNs = withInfiniteAnimationFrameNanos { it }
        while (true) {
            val ahoraNs = withInfiniteAnimationFrameNanos { it }
            val dt = ((ahoraNs - ultimoNs).coerceIn(0L, 50_000_000L)) / 1_000_000_000f
            ultimoNs = ahoraNs
            estado.avanzar(dt, estilo.visual)
            fotograma.longValue = ahoraNs
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        // Lectura dentro de DrawScope para invalidar sólo el dibujo y evitar recomposiciones por cuadro.
        fotograma.longValue
        drawRect(color = estilo.fondoBase)
        estado.asegurarRecursos(
            acentos = acentos,
            oscuro = estilo.oscuro,
            densidad = density,
            colorClaroGrano = colorBrillo,
            colorOscuroGrano = colorSombra,
            altoBarridoPx = 72.dp.toPx(),
        )
        when (estilo.visual) {
            TemaVisual.NORMAL -> estado.dibujarNormal(this, acentos, estilo.oscuro)
            TemaVisual.CODEX -> estado.dibujarCodex(this, acentos, estilo.oscuro)
            TemaVisual.CLAUDE -> estado.dibujarClaude(this, acentos, estilo.oscuro)
            TemaVisual.GEMINI -> estado.dibujarGemini(this, acentos, estilo.oscuro)
        }
    }
}

@Composable
internal fun recordarAcentosEfectos(): List<Color> {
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

/**
 * Dibuja una estrella en cruz con trazos rectos perpendiculares y centro suave,
 * evitando formas curvas de marcas comerciales.
 */
internal fun DrawScope.dibujarEstrellaCruz(
    centro: Offset,
    brazo: Float,
    color: Color,
    grosor: Float = (brazo * 0.24f).coerceAtLeast(1.2f),
    conDiagonales: Boolean = false,
) {
    val brazoVertical = brazo * 1.12f
    drawLine(
        color = color,
        start = Offset(centro.x, centro.y - brazoVertical),
        end = Offset(centro.x, centro.y + brazoVertical),
        strokeWidth = grosor,
        cap = StrokeCap.Round,
    )
    drawLine(
        color = color,
        start = Offset(centro.x - brazo, centro.y),
        end = Offset(centro.x + brazo, centro.y),
        strokeWidth = grosor,
        cap = StrokeCap.Round,
    )
    if (conDiagonales) {
        val diag = brazo * 0.44f
        val colorDiag = color.copy(alpha = color.alpha * 0.65f)
        val grosorDiag = (grosor * 0.62f).coerceAtLeast(1f)
        drawLine(
            color = colorDiag,
            start = Offset(centro.x - diag, centro.y - diag),
            end = Offset(centro.x + diag, centro.y + diag),
            strokeWidth = grosorDiag,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = colorDiag,
            start = Offset(centro.x + diag, centro.y - diag),
            end = Offset(centro.x - diag, centro.y + diag),
            strokeWidth = grosorDiag,
            cap = StrokeCap.Round,
        )
    }
    drawCircle(
        color = color,
        radius = (grosor * 0.85f).coerceAtLeast(1.2f),
        center = centro,
    )
}

private class EstadoFondoVivo {
    private var tiempo = 0f

    // --- Normal: Constelación modular ---
    private val normalX = FloatArray(MAX_NODOS_NORMAL)
    private val normalY = FloatArray(MAX_NODOS_NORMAL)
    private val normalVx = FloatArray(MAX_NODOS_NORMAL)
    private val normalVy = FloatArray(MAX_NODOS_NORMAL)
    private val normalRadioDp = FloatArray(MAX_NODOS_NORMAL)
    private val normalPulso = FloatArray(MAX_NODOS_NORMAL) { -1f }
    private val normalColorIdx = IntArray(MAX_NODOS_NORMAL)
    private var normalSiguientePulso = 1.4f
    private var normalNodoPulso = 3

    // --- Codex: Terminal ---
    private val codexX = FloatArray(MAX_GLIFOS_CODEX)
    private val codexY = FloatArray(MAX_GLIFOS_CODEX)
    private val codexVy = FloatArray(MAX_GLIFOS_CODEX)
    private val codexGlifoIdx = IntArray(MAX_GLIFOS_CODEX)
    private val codexTamanoSp = FloatArray(MAX_GLIFOS_CODEX)
    private val codexAlfa = FloatArray(MAX_GLIFOS_CODEX)
    private val codexColorIdx = IntArray(MAX_GLIFOS_CODEX)
    private val paintGlifo = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.MONOSPACE
        textAlign = AndroidPaint.Align.CENTER
    }
    private var codexProgresoBarrido = 0.34f

    // --- Claude: Brasas y papel ---
    private val claudeX = FloatArray(MAX_BRASAS_CLAUDE)
    private val claudeY = FloatArray(MAX_BRASAS_CLAUDE)
    private val claudeVy = FloatArray(MAX_BRASAS_CLAUDE)
    private val claudeAmp = FloatArray(MAX_BRASAS_CLAUDE)
    private val claudeFreq = FloatArray(MAX_BRASAS_CLAUDE)
    private val claudeFase = FloatArray(MAX_BRASAS_CLAUDE)
    private val claudeRadioDp = FloatArray(MAX_BRASAS_CLAUDE)
    private val claudeAlfa = FloatArray(MAX_BRASAS_CLAUDE)
    private val claudeColorIdx = IntArray(MAX_BRASAS_CLAUDE)

    // --- Gemini: Aurora estelar ---
    private val estrellaX = FloatArray(MAX_ESTRELLAS_GEMINI)
    private val estrellaY = FloatArray(MAX_ESTRELLAS_GEMINI)
    private val estrellaBrazoDp = FloatArray(MAX_ESTRELLAS_GEMINI)
    private val estrellaFase = FloatArray(MAX_ESTRELLAS_GEMINI)
    private val estrellaFreq = FloatArray(MAX_ESTRELLAS_GEMINI)
    private val estrellaColorIdx = IntArray(MAX_ESTRELLAS_GEMINI)
    private val auroraBaseX = floatArrayOf(0.24f, 0.76f, 0.34f, 0.72f)
    private val auroraBaseY = floatArrayOf(0.24f, 0.32f, 0.72f, 0.78f)
    private val auroraFase = floatArrayOf(0.4f, 1.9f, 3.3f, 4.8f)

    // --- Recursos reutilizados (cero asignaciones por cuadro) ---
    private var cacheDensidad = -1f
    private var cacheOscuro = false
    private var cacheColor0 = Color.Unspecified
    private var cacheColor1 = Color.Unspecified
    private var cacheColor2 = Color.Unspecified
    private var cacheColor3 = Color.Unspecified
    private var cacheClaroGrano = 0
    private var cacheOscuroGrano = 0
    private var cacheAltoBarrido = -1f

    private var strokePulsoNormal = Stroke(width = 2f)
    private var brushBarridoCodex: Brush? = null
    private var brushGranoClaude: Brush? = null
    private val brushesRadialAcento = arrayOfNulls<Brush>(4)
    private val brushesAurora = arrayOfNulls<Brush>(4)

    init {
        val rng = Random(2026_11_30L)

        for (i in 0 until MAX_NODOS_NORMAL) {
            normalX[i] = rng.nextFloat()
            normalY[i] = rng.nextFloat()
            val ang = rng.nextFloat() * (2f * PI.toFloat())
            val vel = 0.012f + rng.nextFloat() * 0.018f
            normalVx[i] = cos(ang) * vel
            normalVy[i] = sin(ang) * vel
            normalRadioDp[i] = 2.6f + rng.nextFloat() * 2.6f
            normalColorIdx[i] = i
        }
        normalPulso[normalNodoPulso] = 0.30f

        for (col in 0 until COLUMNAS_CODEX) {
            val xCol = (col + 0.5f) / COLUMNAS_CODEX.toFloat()
            val velCol = 0.045f + rng.nextFloat() * 0.055f
            val baseOffset = rng.nextFloat()
            for (fila in 0 until GLIFOS_POR_COLUMNA) {
                val idx = col * GLIFOS_POR_COLUMNA + fila
                codexX[idx] = xCol
                codexY[idx] = (baseOffset + fila.toFloat() / GLIFOS_POR_COLUMNA.toFloat()) % 1.0f
                codexVy[idx] = velCol
                codexGlifoIdx[idx] = rng.nextInt(GLIFOS_CODEX.size)
                codexTamanoSp[idx] = 11f + rng.nextFloat() * 3.5f
                codexAlfa[idx] = 0.08f + rng.nextFloat() * 0.13f
                codexColorIdx[idx] = col + fila
            }
        }

        for (i in 0 until MAX_BRASAS_CLAUDE) {
            claudeX[i] = rng.nextFloat()
            claudeY[i] = rng.nextFloat()
            claudeVy[i] = 0.018f + rng.nextFloat() * 0.032f
            claudeAmp[i] = 0.014f + rng.nextFloat() * 0.024f
            claudeFreq[i] = 0.7f + rng.nextFloat() * 1.1f
            claudeFase[i] = rng.nextFloat() * (2f * PI.toFloat())
            claudeRadioDp[i] = 1.6f + rng.nextFloat() * 2.6f
            claudeAlfa[i] = 0.14f + rng.nextFloat() * 0.16f
            claudeColorIdx[i] = i
        }

        for (i in 0 until MAX_ESTRELLAS_GEMINI) {
            estrellaX[i] = 0.04f + rng.nextFloat() * 0.92f
            estrellaY[i] = 0.04f + rng.nextFloat() * 0.92f
            estrellaBrazoDp[i] = 2.8f + rng.nextFloat() * 5.8f
            estrellaFase[i] = rng.nextFloat() * (2f * PI.toFloat())
            estrellaFreq[i] = 1.1f + rng.nextFloat() * 1.7f
            estrellaColorIdx[i] = i
        }
    }

    fun avanzar(dt: Float, visual: TemaVisual) {
        tiempo += dt
        when (visual) {
            TemaVisual.NORMAL -> avanzarNormal(dt)
            TemaVisual.CODEX -> avanzarCodex(dt)
            TemaVisual.CLAUDE -> avanzarClaude(dt)
            TemaVisual.GEMINI -> Unit
        }
    }

    private fun avanzarNormal(dt: Float) {
        for (i in 0 until MAX_NODOS_NORMAL) {
            var nx = normalX[i] + normalVx[i] * dt
            var ny = normalY[i] + normalVy[i] * dt
            if (nx < -0.06f) nx += 1.12f else if (nx > 1.06f) nx -= 1.12f
            if (ny < -0.06f) ny += 1.12f else if (ny > 1.06f) ny -= 1.12f
            normalX[i] = nx
            normalY[i] = ny

            val p = normalPulso[i]
            if (p >= 0f) {
                val siguiente = p + dt / 1.45f
                normalPulso[i] = if (siguiente >= 1f) -1f else siguiente
            }
        }
        normalSiguientePulso -= dt
        if (normalSiguientePulso <= 0f) {
            normalSiguientePulso = 2.3f
            normalNodoPulso = (normalNodoPulso + 7) % MAX_NODOS_NORMAL
            normalPulso[normalNodoPulso] = 0f
        }
    }

    private fun avanzarCodex(dt: Float) {
        for (i in 0 until MAX_GLIFOS_CODEX) {
            var ny = codexY[i] + codexVy[i] * dt
            if (ny > 1.06f) {
                ny -= 1.12f
                codexGlifoIdx[i] = (codexGlifoIdx[i] + 5) % GLIFOS_CODEX.size
            }
            codexY[i] = ny
        }
        codexProgresoBarrido += dt / 7.5f
        if (codexProgresoBarrido >= 1f) codexProgresoBarrido -= 1f
    }

    private fun avanzarClaude(dt: Float) {
        for (i in 0 until MAX_BRASAS_CLAUDE) {
            var ny = claudeY[i] - claudeVy[i] * dt
            if (ny < -0.05f) ny += 1.10f
            claudeY[i] = ny
        }
    }

    fun asegurarRecursos(
        acentos: List<Color>,
        oscuro: Boolean,
        densidad: Float,
        colorClaroGrano: Color,
        colorOscuroGrano: Color,
        altoBarridoPx: Float,
    ) {
        val c0 = acentos[0]
        val c1 = acentos[1 % acentos.size]
        val c2 = acentos[2 % acentos.size]
        val c3 = acentos[3 % acentos.size]
        val claroArgb = colorClaroGrano.toArgb()
        val oscuroArgb = colorOscuroGrano.toArgb()

        if (cacheDensidad != densidad) {
            cacheDensidad = densidad
            strokePulsoNormal = Stroke(width = (1.4f * densidad).coerceAtLeast(1.2f))
        }

        val cambiaronColores = cacheOscuro != oscuro ||
            cacheColor0 != c0 ||
            cacheColor1 != c1 ||
            cacheColor2 != c2 ||
            cacheColor3 != c3

        if (cambiaronColores || cacheAltoBarrido != altoBarridoPx) {
            cacheAltoBarrido = altoBarridoPx
            val alfaBarrido = if (oscuro) 0.11f else 0.08f
            brushBarridoCodex = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    c0.copy(alpha = alfaBarrido * 0.6f),
                    c1.copy(alpha = alfaBarrido),
                    Color.Transparent,
                ),
                startY = 0f,
                endY = altoBarridoPx.coerceAtLeast(1f),
            )
        }

        if (cambiaronColores) {
            cacheOscuro = oscuro
            cacheColor0 = c0
            cacheColor1 = c1
            cacheColor2 = c2
            cacheColor3 = c3

            val alfaGlow = if (oscuro) 0.17f else 0.13f
            val alfaAurora = if (oscuro) 0.22f else 0.15f
            for (idx in 0 until 4) {
                val color = when (idx) {
                    0 -> c0
                    1 -> c1
                    2 -> c2
                    else -> c3
                }
                brushesRadialAcento[idx] = Brush.radialGradient(
                    colors = listOf(
                        color.copy(alpha = alfaGlow),
                        color.copy(alpha = alfaGlow * 0.35f),
                        Color.Transparent,
                    ),
                    center = Offset.Zero,
                    radius = RADIO_BRUSH_BASE,
                )
                brushesAurora[idx] = Brush.radialGradient(
                    colors = listOf(
                        color.copy(alpha = alfaAurora),
                        color.copy(alpha = alfaAurora * 0.42f),
                        Color.Transparent,
                    ),
                    center = Offset.Zero,
                    radius = RADIO_BRUSH_BASE,
                )
            }
        }

        if (brushGranoClaude == null || cacheClaroGrano != claroArgb || cacheOscuroGrano != oscuroArgb) {
            cacheClaroGrano = claroArgb
            cacheOscuroGrano = oscuroArgb
            val bitmap = Bitmap.createBitmap(TAMANO_GRANO_PX, TAMANO_GRANO_PX, Bitmap.Config.ARGB_8888)
            val pixeles = IntArray(TAMANO_GRANO_PX * TAMANO_GRANO_PX)
            val rngGrano = Random(77_2026L)
            val claroSinAlfa = claroArgb and 0x00FFFFFF
            val oscuroSinAlfa = oscuroArgb and 0x00FFFFFF
            for (i in pixeles.indices) {
                val alfa = rngGrano.nextInt(3, 10)
                val baseRgb = if (rngGrano.nextBoolean()) claroSinAlfa else oscuroSinAlfa
                pixeles[i] = (alfa shl 24) or baseRgb
            }
            bitmap.setPixels(pixeles, 0, TAMANO_GRANO_PX, 0, 0, TAMANO_GRANO_PX, TAMANO_GRANO_PX)
            brushGranoClaude = ShaderBrush(
                ImageShader(bitmap.asImageBitmap(), TileMode.Repeated, TileMode.Repeated),
            )
        }
    }

    fun dibujarNormal(scope: DrawScope, acentos: List<Color>, oscuro: Boolean) = with(scope) {
        val ancho = size.width
        val alto = size.height
        val factorTema = if (oscuro) 1f else 0.85f
        val umbral = min(ancho, alto) * 0.30f
        val umbralCuad = umbral * umbral
        val grosorLinea = 1.dp.toPx()

        for (i in 0 until MAX_NODOS_NORMAL) {
            val xi = normalX[i] * ancho
            val yi = normalY[i] * alto
            val colorLinea = acentos[normalColorIdx[i] % acentos.size]
            for (j in i + 1 until MAX_NODOS_NORMAL) {
                val xj = normalX[j] * ancho
                val yj = normalY[j] * alto
                val dx = xi - xj
                val dy = yi - yj
                val distCuad = dx * dx + dy * dy
                if (distCuad < umbralCuad && distCuad > 0.01f) {
                    val cercania = 1f - sqrt(distCuad) / umbral
                    drawLine(
                        color = colorLinea.copy(alpha = 0.20f * cercania * factorTema),
                        start = Offset(xi, yi),
                        end = Offset(xj, yj),
                        strokeWidth = grosorLinea,
                        cap = StrokeCap.Round,
                    )
                }
            }
        }

        val alcancePulsoPx = 22.dp.toPx()
        for (i in 0 until MAX_NODOS_NORMAL) {
            val cx = normalX[i] * ancho
            val cy = normalY[i] * alto
            val centro = Offset(cx, cy)
            val color = acentos[normalColorIdx[i] % acentos.size]
            val radioPx = normalRadioDp[i].dp.toPx()
            val p = normalPulso[i]
            val impulso = if (p >= 0f) (1f - p) * 0.14f else 0f

            drawCircle(
                color = color.copy(alpha = (0.09f + impulso * 0.5f) * factorTema),
                radius = radioPx * 2.15f,
                center = centro,
            )
            drawCircle(
                color = color.copy(alpha = (0.28f + impulso) * factorTema),
                radius = radioPx,
                center = centro,
            )
            if (p >= 0f) {
                drawCircle(
                    color = color.copy(alpha = (1f - p) * 0.34f * factorTema),
                    radius = radioPx + p * alcancePulsoPx,
                    center = centro,
                    style = strokePulsoNormal,
                )
            }
        }
    }

    fun dibujarCodex(scope: DrawScope, acentos: List<Color>, oscuro: Boolean) = with(scope) {
        val ancho = size.width
        val alto = size.height
        val factorTema = if (oscuro) 1f else 0.88f

        drawIntoCanvas { lienzo ->
            val nativo = lienzo.nativeCanvas
            for (i in 0 until MAX_GLIFOS_CODEX) {
                val color = acentos[codexColorIdx[i] % acentos.size]
                paintGlifo.color = color.copy(alpha = codexAlfa[i] * factorTema).toArgb()
                paintGlifo.textSize = codexTamanoSp[i].sp.toPx()
                nativo.drawText(
                    GLIFOS_CODEX[codexGlifoIdx[i]],
                    codexX[i] * ancho,
                    codexY[i] * alto,
                    paintGlifo,
                )
            }

            // Cursor de bloque con prefijo de terminal sutil
            val colorCursor = acentos[0]
            val pulsoCursor = 0.5f + 0.5f * sin(tiempo * 5.2f)
            val alfaCursor = (0.06f + 0.16f * pulsoCursor) * factorTema
            val xCursor = ancho * 0.10f
            val yCursor = alto * 0.72f
            paintGlifo.color = colorCursor.copy(alpha = 0.18f * factorTema).toArgb()
            paintGlifo.textSize = 13.sp.toPx()
            nativo.drawText(">", xCursor - 10.dp.toPx(), yCursor + 11.dp.toPx(), paintGlifo)

            drawRect(
                color = colorCursor.copy(alpha = alfaCursor),
                topLeft = Offset(xCursor, yCursor),
                size = Size(7.dp.toPx(), 13.dp.toPx()),
            )
        }

        val barrido = brushBarridoCodex
        if (barrido != null) {
            val altoBand = cacheAltoBarrido.coerceAtLeast(1f)
            val yBand = -altoBand + codexProgresoBarrido * (alto + altoBand * 2f)
            translate(left = 0f, top = yBand) {
                drawRect(
                    brush = barrido,
                    topLeft = Offset.Zero,
                    size = Size(ancho, altoBand),
                )
            }
            val yLinea = yBand + altoBand * 0.5f
            if (yLinea in 0f..alto) {
                drawLine(
                    color = acentos[1 % acentos.size].copy(alpha = 0.08f * factorTema),
                    start = Offset(0f, yLinea),
                    end = Offset(ancho, yLinea),
                    strokeWidth = 1.dp.toPx(),
                )
            }
        }
    }

    fun dibujarClaude(scope: DrawScope, acentos: List<Color>, oscuro: Boolean) = with(scope) {
        val ancho = size.width
        val alto = size.height
        val factorTema = if (oscuro) 1f else 0.88f

        brushGranoClaude?.let { grano ->
            drawRect(brush = grano, topLeft = Offset.Zero, size = size)
        }

        val alientoPrincipal = 0.90f + 0.24f * (0.5f + 0.5f * sin(tiempo * 0.95f))
        val radioPrincipal = min(ancho, alto) * 0.58f
        brushesRadialAcento[0]?.let { glow ->
            val cx = ancho * (0.70f + 0.03f * cos(tiempo * 0.45f))
            val cy = alto * (0.30f + 0.03f * sin(tiempo * 0.38f))
            val escala = (radioPrincipal / RADIO_BRUSH_BASE) * alientoPrincipal
            translate(left = cx, top = cy) {
                scale(scaleX = escala, scaleY = escala, pivot = Offset.Zero) {
                    drawCircle(brush = glow, radius = RADIO_BRUSH_BASE, center = Offset.Zero)
                }
            }
        }

        val alientoSecundario = 0.94f + 0.18f * (0.5f - 0.5f * sin(tiempo * 0.85f))
        val radioSecundario = min(ancho, alto) * 0.44f
        brushesRadialAcento[1]?.let { glow ->
            val cx = ancho * (0.26f + 0.025f * sin(tiempo * 0.35f))
            val cy = alto * (0.72f + 0.025f * cos(tiempo * 0.42f))
            val escala = (radioSecundario / RADIO_BRUSH_BASE) * alientoSecundario
            translate(left = cx, top = cy) {
                scale(scaleX = escala, scaleY = escala, pivot = Offset.Zero) {
                    drawCircle(brush = glow, radius = RADIO_BRUSH_BASE, center = Offset.Zero)
                }
            }
        }

        for (i in 0 until MAX_BRASAS_CLAUDE) {
            val ny = claudeY[i]
            val nx = claudeX[i] + sin(tiempo * claudeFreq[i] + claudeFase[i]) * claudeAmp[i]
            val desvanecimiento = sin(ny.coerceIn(0f, 1f) * PI.toFloat()).coerceIn(0f, 1f)
            val alfa = claudeAlfa[i] * desvanecimiento * factorTema
            if (alfa > 0.004f) {
                val centro = Offset(nx * ancho, ny * alto)
                val radio = claudeRadioDp[i].dp.toPx()
                val color = acentos[claudeColorIdx[i] % acentos.size]
                drawCircle(
                    color = color.copy(alpha = alfa * 0.32f),
                    radius = radio * 2.5f,
                    center = centro,
                )
                drawCircle(
                    color = color.copy(alpha = alfa),
                    radius = radio,
                    center = centro,
                )
            }
        }
    }

    fun dibujarGemini(scope: DrawScope, acentos: List<Color>, oscuro: Boolean) = with(scope) {
        val ancho = size.width
        val alto = size.height
        val factorTema = if (oscuro) 1f else 0.85f
        val baseDim = min(ancho, alto)

        for (i in 0 until CANTIDAD_AURORAS) {
            val brush = brushesAurora[i % acentos.size.coerceAtMost(4)] ?: continue
            val fase = auroraFase[i]
            val cx = ancho * (auroraBaseX[i] + 0.14f * sin(tiempo * 0.24f + fase))
            val cy = alto * (auroraBaseY[i] + 0.12f * cos(tiempo * 0.19f + fase * 1.3f))
            val rx = baseDim * (0.55f + 0.10f * sin(tiempo * 0.30f + fase))
            val ry = baseDim * (0.36f + 0.08f * cos(tiempo * 0.26f + fase))
            val angulo = (i * 38f) + sin(tiempo * 0.18f + fase) * 22f

            translate(left = cx, top = cy) {
                rotate(degrees = angulo, pivot = Offset.Zero) {
                    scale(
                        scaleX = rx / RADIO_BRUSH_BASE,
                        scaleY = ry / RADIO_BRUSH_BASE,
                        pivot = Offset.Zero,
                    ) {
                        drawCircle(
                            brush = brush,
                            radius = RADIO_BRUSH_BASE,
                            center = Offset.Zero,
                        )
                    }
                }
            }
        }

        for (i in 0 until MAX_ESTRELLAS_GEMINI) {
            val titileo = 0.5f + 0.5f * sin(tiempo * estrellaFreq[i] + estrellaFase[i])
            val alfa = (0.09f + 0.24f * titileo) * factorTema
            val brazo = estrellaBrazoDp[i].dp.toPx() * (0.82f + 0.26f * titileo)
            val color = acentos[estrellaColorIdx[i] % acentos.size]
            val centro = Offset(estrellaX[i] * ancho, estrellaY[i] * alto)
            dibujarEstrellaCruz(
                centro = centro,
                brazo = brazo,
                color = color.copy(alpha = alfa),
                conDiagonales = i % 4 == 0,
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun VistaPreviaFondoVivo() {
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
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(104.dp)
                                .clip(Formas.tarjeta)
                                .background(LocalEstiloVisual.current.fondoBase),
                        ) {
                            FondoVivo(modifier = Modifier.fillMaxSize())
                            Text(
                                text = modo.etiqueta,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(Espacio.md),
                            )
                        }
                    }
                }
            }
        }
    }
}
