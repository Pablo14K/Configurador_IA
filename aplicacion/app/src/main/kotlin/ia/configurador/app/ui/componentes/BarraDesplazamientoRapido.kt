package ia.configurador.app.ui.componentes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import ia.configurador.app.datos.TemaVisual
import ia.configurador.app.ui.efectos.FondoVivo
import ia.configurador.app.ui.tema.LocalEstiloVisual
import ia.configurador.app.ui.tema.TemaConfigurador
import kotlin.math.roundToInt
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val DESVANECIMIENTO_INACTIVIDAD_MS = 1500L
private const val DURACION_APARICION_MS = 150
private const val DURACION_DESVANECIMIENTO_MS = 300
private const val DURACION_GROSOR_MS = 140
private const val FRACCION_INICIO = 0.005f
private const val FRACCION_FIN = 0.995f

private val PULGAR_ALTO_MINIMO = 40.dp
private val ANCHO_PULGAR_REPOSO = 5.dp
private val ANCHO_PULGAR_CODEX = 6.dp
private val ANCHO_PULGAR_ACTIVO = 9.dp
private val ANCHO_PULGAR_ACTIVO_CODEX = 10.dp
private val ANCHO_PISTA = 2.dp
private val MARGEN_VERTICAL_PISTA = 8.dp
private val MARGEN_BORDE_DERECHO = 6.dp
private val TOLERANCIA_AGARRE_PULGAR = 12.dp
// Zona táctil del pulgar: angosta y pegada al borde para no tapar botones cercanos (como la X de un buscador).
private val ANCHO_AGARRE = 24.dp
private val ALTO_MINIMO_AGARRE = 48.dp
private val SEPARACION_BURBUJA = 10.dp
private val ANCHO_MAX_BURBUJA = 220.dp

private data class MetricasPulgar(
    val progreso: Float,
    val altoPulgarPx: Float,
)

/**
 * Barra lateral vertical de desplazamiento rápido para contenedores con `Modifier.verticalScroll`.
 * Aparece al desplazar; mientras se ve, se arrastra desde el pulgar (tocar la pista o el borde no hace nada), y se adapta
 * al modo visual activo.
 */
@Composable
fun BarraDesplazamientoRapido(
    estado: ScrollState,
    modifier: Modifier = Modifier,
) {
    val puedeDesplazar by remember(estado) {
        derivedStateOf {
            estado.maxValue in 1 until Int.MAX_VALUE &&
                (estado.canScrollForward || estado.canScrollBackward)
        }
    }
    val desplazamientoEnCurso by remember(estado) {
        derivedStateOf { estado.isScrollInProgress }
    }
    val animaciones by rememberUpdatedState(LocalEstiloVisual.current.animaciones)

    BarraDesplazamientoRapidoInterna(
        puedeDesplazar = puedeDesplazar,
        desplazamientoEnCurso = desplazamientoEnCurso,
        claveEstado = estado,
        leerMovimiento = { estado.value },
        calcularMetricas = { altoPistaPx, altoMinPx ->
            calcularMetricasScroll(estado, altoPistaPx, altoMinPx)
        },
        alSaltarAFraccion = { fraccion ->
            val maximo = estado.maxValue
            if (maximo in 1 until Int.MAX_VALUE) {
                estado.scrollTo((fraccion * maximo).roundToInt().coerceIn(0, maximo))
            }
        },
        alIrAlPrincipio = {
            if (animaciones) estado.animateScrollTo(0) else estado.scrollTo(0)
        },
        alIrAlFinal = {
            val maximo = estado.maxValue
            if (maximo in 1 until Int.MAX_VALUE) {
                if (animaciones) estado.animateScrollTo(maximo) else estado.scrollTo(maximo)
            }
        },
        etiquetaEnFraccion = null,
        modifier = modifier,
    )
}

/**
 * Barra lateral vertical de desplazamiento rápido para listas `LazyColumn` con [LazyListState].
 * Si se provee [etiqueta], muestra una burbuja junto al pulgar mientras se arrastra (por ejemplo, la categoría).
 */
@Composable
fun BarraDesplazamientoRapido(
    estado: LazyListState,
    modifier: Modifier = Modifier,
    etiqueta: ((indice: Int) -> String?)? = null,
) {
    val puedeDesplazar by remember(estado) {
        derivedStateOf { estado.canScrollForward || estado.canScrollBackward }
    }
    val desplazamientoEnCurso by remember(estado) {
        derivedStateOf { estado.isScrollInProgress }
    }
    val animaciones by rememberUpdatedState(LocalEstiloVisual.current.animaciones)

    BarraDesplazamientoRapidoInterna(
        puedeDesplazar = puedeDesplazar,
        desplazamientoEnCurso = desplazamientoEnCurso,
        claveEstado = estado,
        leerMovimiento = { estado.firstVisibleItemIndex to estado.firstVisibleItemScrollOffset },
        calcularMetricas = { altoPistaPx, altoMinPx ->
            calcularMetricasLazy(estado, altoPistaPx, altoMinPx)
        },
        alSaltarAFraccion = { fraccion ->
            saltarListaAFraccion(estado, fraccion)
        },
        alIrAlPrincipio = {
            if (animaciones) estado.animateScrollToItem(0) else estado.scrollToItem(0)
        },
        alIrAlFinal = {
            val ultimo = (estado.layoutInfo.totalItemsCount - 1).coerceAtLeast(0)
            if (animaciones) estado.animateScrollToItem(ultimo) else estado.scrollToItem(ultimo)
        },
        etiquetaEnFraccion = if (etiqueta == null) {
            null
        } else {
            { fraccion ->
                val total = estado.layoutInfo.totalItemsCount
                if (total <= 0) {
                    null
                } else {
                    val indice = (fraccion * (total - 1)).roundToInt().coerceIn(0, total - 1)
                    etiqueta(indice)
                }
            }
        },
        modifier = modifier,
    )
}

@Composable
private fun BarraDesplazamientoRapidoInterna(
    puedeDesplazar: Boolean,
    desplazamientoEnCurso: Boolean,
    claveEstado: Any,
    leerMovimiento: () -> Any,
    calcularMetricas: (altoPistaPx: Float, altoMinPulgarPx: Float) -> MetricasPulgar,
    alSaltarAFraccion: suspend (fraccion: Float) -> Unit,
    alIrAlPrincipio: suspend () -> Unit,
    alIrAlFinal: suspend () -> Unit,
    etiquetaEnFraccion: ((fraccion: Float) -> String?)?,
    modifier: Modifier = Modifier,
) {
    val estilo = LocalEstiloVisual.current
    val animaciones = estilo.animaciones
    val enInspeccion = LocalInspectionMode.current
    val acentos = acentosBarraDesplazamiento(estilo.acentos)
    val alcance = rememberCoroutineScope()

    var visible by remember(claveEstado) { mutableStateOf(enInspeccion) }
    var arrastrando by remember(claveEstado) { mutableStateOf(false) }
    var fraccionArrastre by remember(claveEstado) { mutableFloatStateOf(0f) }
    var pulsoActividad by remember(claveEstado) { mutableIntStateOf(0) }
    var ultimaEtiqueta by remember(claveEstado) { mutableStateOf<String?>(null) }

    val canalArrastre = remember(claveEstado) { Channel<Float>(Channel.CONFLATED) }
    val saltarActual by rememberUpdatedState(alSaltarAFraccion)
    val metricasActuales by rememberUpdatedState(calcularMetricas)
    val leerMovimientoActual by rememberUpdatedState(leerMovimiento)
    val irAlPrincipioActual by rememberUpdatedState(alIrAlPrincipio)
    val irAlFinalActual by rememberUpdatedState(alIrAlFinal)

    LaunchedEffect(claveEstado, canalArrastre) {
        for (fraccion in canalArrastre) {
            saltarActual(fraccion)
        }
    }

    LaunchedEffect(claveEstado, puedeDesplazar) {
        if (!puedeDesplazar) return@LaunchedEffect
        var primeraEmision = true
        snapshotFlow { leerMovimientoActual() }.collect {
            if (primeraEmision) {
                primeraEmision = false
            } else {
                visible = true
                pulsoActividad++
            }
        }
    }

    LaunchedEffect(puedeDesplazar, desplazamientoEnCurso, arrastrando, pulsoActividad, enInspeccion) {
        if (!puedeDesplazar) {
            visible = false
            arrastrando = false
            return@LaunchedEffect
        }
        if (enInspeccion || desplazamientoEnCurso || arrastrando) {
            visible = true
            return@LaunchedEffect
        }
        if (visible) {
            delay(DESVANECIMIENTO_INACTIVIDAD_MS)
            visible = false
        }
    }

    val alfaBarra by animateFloatAsState(
        targetValue = if (visible && puedeDesplazar) 1f else 0f,
        animationSpec = if (animaciones) {
            tween(durationMillis = if (visible) DURACION_APARICION_MS else DURACION_DESVANECIMIENTO_MS)
        } else {
            snap()
        },
        label = "AlfaBarraDesplazamientoRapido",
    )

    val anchoObjetivo = when {
        arrastrando && estilo.visual == TemaVisual.CODEX -> ANCHO_PULGAR_ACTIVO_CODEX
        arrastrando -> ANCHO_PULGAR_ACTIVO
        estilo.visual == TemaVisual.CODEX -> ANCHO_PULGAR_CODEX
        else -> ANCHO_PULGAR_REPOSO
    }
    val anchoPulgar by animateDpAsState(
        targetValue = anchoObjetivo,
        animationSpec = if (animaciones) tween(durationMillis = DURACION_GROSOR_MS) else snap(),
        label = "AnchoPulgarBarraDesplazamiento",
    )

    val etiquetaActual = if (puedeDesplazar && arrastrando) {
        etiquetaEnFraccion?.invoke(fraccionArrastre)
    } else {
        null
    }
    if (!etiquetaActual.isNullOrBlank()) {
        ultimaEtiqueta = etiquetaActual
    }
    val mostrarBurbuja = puedeDesplazar && arrastrando && !etiquetaActual.isNullOrBlank()

    val colorPista = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (arrastrando) 0.42f else 0.18f)

    val modificadorSemantica = if (puedeDesplazar) {
        Modifier.semantics {
            contentDescription = "Barra de desplazamiento rápido"
            customActions = listOf(
                CustomAccessibilityAction("Ir al principio") {
                    visible = true
                    pulsoActividad++
                    alcance.launch { irAlPrincipioActual() }
                    true
                },
                CustomAccessibilityAction("Ir al final") {
                    visible = true
                    pulsoActividad++
                    alcance.launch { irAlFinalActual() }
                    true
                },
            )
        }
    } else {
        Modifier
    }

    // Pedido del usuario (01/12/2026): la barra se agarraba sola al tocar cerca del borde (por ejemplo, la X del buscador).
    // Ahora la zona táctil es sólo el pulgar, angosta y pegada al borde, y existe únicamente mientras la barra se ve; el
    // resto del borde deja pasar los toques al contenido.
    val medidas = remember(claveEstado) { MedidasAgarre() }
    var yAgarreCongelado by remember(claveEstado) { mutableStateOf<Int?>(null) }
    val agarrable = puedeDesplazar && (visible || arrastrando)

    Layout(
        modifier = modifier
            .fillMaxHeight()
            .widthIn(min = Espacio.toqueMinimo)
            .then(modificadorSemantica),
        content = {
            Box(
                modifier = Modifier
                    .layoutId(ID_PISTA)
                    .fillMaxSize()
                    .graphicsLayer { alpha = alfaBarra }
                    .drawBehind {
                        if (!puedeDesplazar || alfaBarra <= 0.005f) return@drawBehind
                        val margenVertPx = MARGEN_VERTICAL_PISTA.toPx()
                        val altoPistaPx = (size.height - margenVertPx * 2f).coerceAtLeast(1f)
                        val altoMinPulgarPx = PULGAR_ALTO_MINIMO.toPx()
                        val metricas = metricasActuales(altoPistaPx, altoMinPulgarPx)
                        if (metricas.altoPulgarPx <= 0f) return@drawBehind

                        val progresoVisual = if (arrastrando) fraccionArrastre else metricas.progreso
                        val recorrido = (altoPistaPx - metricas.altoPulgarPx).coerceAtLeast(0f)
                        val topPulgar = margenVertPx + progresoVisual * recorrido

                        dibujarPistaYPulgar(
                            visual = estilo.visual,
                            acentos = acentos,
                            colorPista = colorPista,
                            margenVertPx = margenVertPx,
                            altoPistaPx = altoPistaPx,
                            anchoPulgarPx = anchoPulgar.toPx(),
                            topPulgarPx = topPulgar,
                            altoPulgarPx = metricas.altoPulgarPx,
                            arrastrando = arrastrando,
                        )
                    },
            )


            if (agarrable) {
                Box(
                    modifier = Modifier
                        .layoutId(ID_AGARRE)
                        .pointerInput(claveEstado) {
                            val margenVertPx = MARGEN_VERTICAL_PISTA.toPx()
                            val altoMinPulgarPx = PULGAR_ALTO_MINIMO.toPx()

                            awaitEachGesture {
                                val toqueInicial = awaitFirstDown(requireUnconsumed = true)
                                // La zona queda quieta mientras dura el arrastre: así las posiciones del toque, relativas
                                // a ella, se pasan a la pista sumando dónde estaba al empezar.
                                val yBase = medidas.yAgarre
                                yAgarreCongelado = yBase
                                val altoPistaPx = (medidas.altoTotal - margenVertPx * 2f).coerceAtLeast(1f)
                                val metricasIniciales = metricasActuales(altoPistaPx, altoMinPulgarPx)
                                val altoPulgar = metricasIniciales.altoPulgarPx
                                val recorrido = (altoPistaPx - altoPulgar).coerceAtLeast(0f)
                                val yPulgarInicial = margenVertPx + metricasIniciales.progreso * recorrido
                                val desfaseAgarre = (yBase + toqueInicial.position.y - yPulgarInicial)
                                    .coerceIn(0f, altoPulgar)

                                arrastrando = true
                                visible = true
                                pulsoActividad++
                                fraccionArrastre = metricasIniciales.progreso
                                toqueInicial.consume()

                                fun calcularFraccion(yEnZona: Float): Float {
                                    val yEnPista = yBase + yEnZona
                                    return if (recorrido > 0f) {
                                        ((yEnPista - margenVertPx - desfaseAgarre) / recorrido).coerceIn(0f, 1f)
                                    } else {
                                        ((yEnPista - margenVertPx) / altoPistaPx).coerceIn(0f, 1f)
                                    }
                                }

                                try {
                                    while (true) {
                                        val evento = awaitPointerEvent()
                                        val cambio = evento.changes.firstOrNull { it.id == toqueInicial.id } ?: break
                                        if (!cambio.pressed) {
                                            cambio.consume()
                                            break
                                        }
                                        val nuevaFraccion = calcularFraccion(cambio.position.y)
                                        fraccionArrastre = nuevaFraccion
                                        canalArrastre.trySend(nuevaFraccion)
                                        cambio.consume()
                                    }
                                } finally {
                                    arrastrando = false
                                    yAgarreCongelado = null
                                    pulsoActividad++
                                }
                            }
                        },
                )
            }

            AnimatedVisibility(
                visible = mostrarBurbuja && alfaBarra > 0.01f,
                modifier = Modifier.layoutId(ID_BURBUJA),
                enter = if (animaciones) {
                    fadeIn(tween(120)) + scaleIn(tween(120), initialScale = 0.90f)
                } else {
                    EnterTransition.None
                },
                exit = if (animaciones) {
                    fadeOut(tween(160)) + scaleOut(tween(160), targetScale = 0.92f)
                } else {
                    ExitTransition.None
                },
            ) {
                ultimaEtiqueta?.let { texto ->
                    BurbujaEtiqueta(
                        texto = texto,
                        acentos = acentos,
                        visual = estilo.visual,
                    )
                }
            }
        },
    ) { medibles, restricciones ->
        val anchoPistaPx = Espacio.toqueMinimo.roundToPx()
            .coerceIn(restricciones.minWidth, restricciones.maxWidth)
        val altoTotalPx = if (restricciones.hasBoundedHeight) {
            restricciones.maxHeight
        } else {
            restricciones.minHeight.coerceAtLeast(160.dp.roundToPx())
        }
        medidas.altoTotal = altoTotalPx
        val pistaPlaceable = medibles.first { it.layoutId == ID_PISTA }
            .measure(Constraints.fixed(anchoPistaPx, altoTotalPx))

        val margenVertPx = MARGEN_VERTICAL_PISTA.toPx()
        val altoPistaPx = (altoTotalPx - margenVertPx * 2f).coerceAtLeast(1f)
        val metricas = metricasActuales(altoPistaPx, PULGAR_ALTO_MINIMO.toPx())
        val progresoVisual = if (arrastrando) fraccionArrastre else metricas.progreso
        val recorrido = (altoPistaPx - metricas.altoPulgarPx).coerceAtLeast(0f)
        val centroPulgarY = margenVertPx + progresoVisual * recorrido + metricas.altoPulgarPx * 0.5f

        val anchoAgarrePx = ANCHO_AGARRE.roundToPx().coerceAtMost(anchoPistaPx)
        val altoAgarrePx = (metricas.altoPulgarPx + TOLERANCIA_AGARRE_PULGAR.toPx() * 2f).roundToInt()
            .coerceAtLeast(ALTO_MINIMO_AGARRE.roundToPx())
            .coerceAtMost(altoTotalPx)
        val agarrePlaceable = medibles.firstOrNull { it.layoutId == ID_AGARRE }
            ?.measure(Constraints.fixed(anchoAgarrePx, altoAgarrePx))
        val burbujaPlaceable = medibles.firstOrNull { it.layoutId == ID_BURBUJA }?.measure(
            Constraints(
                minWidth = 0,
                maxWidth = ANCHO_MAX_BURBUJA.roundToPx(),
                minHeight = 0,
                maxHeight = altoTotalPx,
            ),
        )

        layout(anchoPistaPx, altoTotalPx) {
            pistaPlaceable.placeRelative(0, 0)
            if (agarrePlaceable != null) {
                val yAgarre = yAgarreCongelado ?: (centroPulgarY - altoAgarrePx * 0.5f).roundToInt()
                    .coerceIn(0, (altoTotalPx - altoAgarrePx).coerceAtLeast(0))
                medidas.yAgarre = yAgarre
                // Pegada al borde derecho, sobre el pulgar dibujado.
                agarrePlaceable.placeRelative(anchoPistaPx - anchoAgarrePx, yAgarre)
            }
            if (burbujaPlaceable != null) {
                val xBurbuja = -burbujaPlaceable.width - SEPARACION_BURBUJA.roundToPx()
                val yMin = margenVertPx.roundToInt()
                val yMax = (altoTotalPx - margenVertPx.roundToInt() - burbujaPlaceable.height).coerceAtLeast(yMin)
                val yBurbuja = (centroPulgarY - burbujaPlaceable.height * 0.5f)
                    .roundToInt()
                    .coerceIn(yMin, yMax)
                burbujaPlaceable.placeRelative(xBurbuja, yBurbuja)
            }
        }
    }
}

/** Dónde quedó la zona de agarre y el alto de la pista en la última colocación (no dispara recomposiciones). */
private class MedidasAgarre {
    var yAgarre = 0
    var altoTotal = 0
}

private const val ID_PISTA = "pista"
private const val ID_AGARRE = "agarre"
private const val ID_BURBUJA = "burbuja"

@Composable
private fun BurbujaEtiqueta(
    texto: String,
    acentos: List<Color>,
    visual: TemaVisual,
) {
    val forma = if (visual == TemaVisual.CODEX) Formas.chip else Formas.pildora
    val borde = BorderStroke(
        width = 1.dp,
        brush = Brush.horizontalGradient(colors = acentos.map { it.copy(alpha = 0.65f) }),
    )
    Surface(
        shape = forma,
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
        border = borde,
        tonalElevation = 2.dp,
    ) {
        Text(
            text = texto,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = Espacio.md, vertical = Espacio.sm),
        )
    }
}

private fun DrawScope.dibujarPistaYPulgar(
    visual: TemaVisual,
    acentos: List<Color>,
    colorPista: Color,
    margenVertPx: Float,
    altoPistaPx: Float,
    anchoPulgarPx: Float,
    topPulgarPx: Float,
    altoPulgarPx: Float,
    arrastrando: Boolean,
) {
    val anchoMaxPulgarPx = ANCHO_PULGAR_ACTIVO_CODEX.toPx()
    val centroX = size.width - MARGEN_BORDE_DERECHO.toPx() - anchoMaxPulgarPx * 0.5f
    val anchoPistaPx = ANCHO_PISTA.toPx()

    drawRoundRect(
        color = colorPista,
        topLeft = Offset(centroX - anchoPistaPx * 0.5f, margenVertPx),
        size = Size(anchoPistaPx, altoPistaPx),
        cornerRadius = CornerRadius(anchoPistaPx * 0.5f, anchoPistaPx * 0.5f),
    )

    val leftPulgar = centroX - anchoPulgarPx * 0.5f
    val topLeftPulgar = Offset(leftPulgar, topPulgarPx)
    val tamanoPulgar = Size(anchoPulgarPx, altoPulgarPx)

    when (visual) {
        TemaVisual.NORMAL -> {
            val radio = CornerRadius(anchoPulgarPx * 0.5f, anchoPulgarPx * 0.5f)
            drawRoundRect(
                color = acentos[0].copy(alpha = if (arrastrando) 0.96f else 0.80f),
                topLeft = topLeftPulgar,
                size = tamanoPulgar,
                cornerRadius = radio,
            )
        }

        TemaVisual.CODEX -> {
            val radioBloque = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            val expansionBrillo = 2.5.dp.toPx()
            val radioBrillo = CornerRadius(3.5.dp.toPx(), 3.5.dp.toPx())
            drawRoundRect(
                color = acentos.last().copy(alpha = if (arrastrando) 0.36f else 0.22f),
                topLeft = Offset(leftPulgar - expansionBrillo, topPulgarPx - expansionBrillo),
                size = Size(anchoPulgarPx + expansionBrillo * 2f, altoPulgarPx + expansionBrillo * 2f),
                cornerRadius = radioBrillo,
            )
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(acentos.last(), acentos[0]),
                    startY = topPulgarPx,
                    endY = topPulgarPx + altoPulgarPx,
                ),
                topLeft = topLeftPulgar,
                size = tamanoPulgar,
                cornerRadius = radioBloque,
                alpha = if (arrastrando) 0.98f else 0.88f,
            )
            drawRoundRect(
                color = acentos.last().copy(alpha = 0.72f),
                topLeft = topLeftPulgar,
                size = tamanoPulgar,
                cornerRadius = radioBloque,
                style = Stroke(width = 1.dp.toPx()),
            )
        }

        TemaVisual.CLAUDE -> {
            val radioSuave = CornerRadius(anchoPulgarPx * 0.5f, anchoPulgarPx * 0.5f)
            drawRoundRect(
                color = acentos[0].copy(alpha = if (arrastrando) 0.90f else 0.74f),
                topLeft = topLeftPulgar,
                size = tamanoPulgar,
                cornerRadius = radioSuave,
            )
            drawRoundRect(
                color = acentos[1 % acentos.size].copy(alpha = if (arrastrando) 0.85f else 0.55f),
                topLeft = topLeftPulgar,
                size = tamanoPulgar,
                cornerRadius = radioSuave,
                style = Stroke(width = 1.2.dp.toPx()),
            )
        }

        TemaVisual.GEMINI -> {
            val radioPildora = CornerRadius(anchoPulgarPx * 0.5f, anchoPulgarPx * 0.5f)
            val expansionHalo = 2.dp.toPx()
            val radioHalo = CornerRadius((anchoPulgarPx + expansionHalo * 2f) * 0.5f, (anchoPulgarPx + expansionHalo * 2f) * 0.5f)
            drawRoundRect(
                color = acentos[1 % acentos.size].copy(alpha = if (arrastrando) 0.26f else 0.12f),
                topLeft = Offset(leftPulgar - expansionHalo, topPulgarPx - expansionHalo),
                size = Size(anchoPulgarPx + expansionHalo * 2f, altoPulgarPx + expansionHalo * 2f),
                cornerRadius = radioHalo,
            )
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = acentos,
                    startY = topPulgarPx,
                    endY = topPulgarPx + altoPulgarPx,
                ),
                topLeft = topLeftPulgar,
                size = tamanoPulgar,
                cornerRadius = radioPildora,
                alpha = if (arrastrando) 0.98f else 0.88f,
            )
        }
    }
}

private fun calcularMetricasScroll(
    estado: ScrollState,
    altoPistaPx: Float,
    altoMinPulgarPx: Float,
): MetricasPulgar {
    if (altoPistaPx <= 0f) return MetricasPulgar(0f, 0f)
    val maximo = estado.maxValue
    if (maximo <= 0 || maximo == Int.MAX_VALUE) return MetricasPulgar(0f, 0f)

    val viewport = estado.viewportSize.toFloat().let { if (it > 0f) it else altoPistaPx }
    val contenidoTotal = (viewport + maximo.toFloat()).coerceAtLeast(viewport)
    val fraccionAlto = (viewport / contenidoTotal).coerceIn(0f, 1f)
    val altoPulgar = (altoPistaPx * fraccionAlto)
        .coerceIn(altoMinPulgarPx.coerceAtMost(altoPistaPx), altoPistaPx)
    val progreso = (estado.value.toFloat() / maximo.toFloat()).coerceIn(0f, 1f)
    return MetricasPulgar(progreso = progreso, altoPulgarPx = altoPulgar)
}

private fun calcularMetricasLazy(
    estado: LazyListState,
    altoPistaPx: Float,
    altoMinPulgarPx: Float,
): MetricasPulgar {
    if (altoPistaPx <= 0f) return MetricasPulgar(0f, 0f)
    val info = estado.layoutInfo
    val total = info.totalItemsCount
    val visibles = info.visibleItemsInfo
    if (total <= 0 || visibles.isEmpty()) return MetricasPulgar(0f, 0f)

    val altoViewport = (info.viewportEndOffset - info.viewportStartOffset).toFloat().coerceAtLeast(1f)
    val sumaVisibles = visibles.sumOf { it.size + info.mainAxisItemSpacing }.toFloat()
    val tamanoMedio = (sumaVisibles / visibles.size).coerceAtLeast(1f)
    val altoEstimadoTotal = (tamanoMedio * total + info.beforeContentPadding + info.afterContentPadding)
        .coerceAtLeast(altoViewport)

    val fraccionAlto = (altoViewport / altoEstimadoTotal).coerceIn(0f, 1f)
    val altoPulgar = (altoPistaPx * fraccionAlto)
        .coerceIn(altoMinPulgarPx.coerceAtMost(altoPistaPx), altoPistaPx)

    val progreso = when {
        !estado.canScrollBackward -> 0f
        !estado.canScrollForward -> 1f
        else -> {
            val primero = visibles.first()
            val pasoPrimero = (primero.size + info.mainAxisItemSpacing).toFloat().coerceAtLeast(1f)
            val fraccionEnPrimero = (estado.firstVisibleItemScrollOffset.toFloat() / pasoPrimero).coerceIn(0f, 1f)
            val indiceContinuo = estado.firstVisibleItemIndex.toFloat() + fraccionEnPrimero
            val itemsVisibles = (altoViewport / tamanoMedio).coerceIn(0f, total.toFloat())
            val maxIndice = (total.toFloat() - itemsVisibles).coerceAtLeast(0.001f)
            (indiceContinuo / maxIndice).coerceIn(0f, 1f)
        }
    }
    return MetricasPulgar(progreso = progreso, altoPulgarPx = altoPulgar)
}

private suspend fun saltarListaAFraccion(estado: LazyListState, fraccion: Float) {
    val info = estado.layoutInfo
    val total = info.totalItemsCount
    if (total <= 0) return

    if (fraccion <= FRACCION_INICIO) {
        estado.scrollToItem(0, 0)
        return
    }

    val visibles = info.visibleItemsInfo
    val tamanoMedio = if (visibles.isNotEmpty()) {
        (visibles.sumOf { it.size + info.mainAxisItemSpacing }.toFloat() / visibles.size).coerceAtLeast(1f)
    } else {
        1f
    }
    val altoViewport = (info.viewportEndOffset - info.viewportStartOffset).toFloat().coerceAtLeast(1f)

    if (fraccion >= FRACCION_FIN) {
        val desplazamientoFin = (tamanoMedio.roundToInt() * 2).coerceAtLeast(altoViewport.roundToInt())
        estado.scrollToItem(total - 1, desplazamientoFin)
        return
    }

    val itemsVisibles = (altoViewport / tamanoMedio).coerceIn(0f, total.toFloat())
    val maxIndice = (total.toFloat() - itemsVisibles).coerceAtLeast(0f)
    val posicion = fraccion * maxIndice
    val indice = posicion.toInt().coerceIn(0, total - 1)
    val desplazamiento = ((posicion - indice) * tamanoMedio).roundToInt().coerceAtLeast(0)
    estado.scrollToItem(indice, desplazamiento)
}

@Composable
private fun acentosBarraDesplazamiento(acentos: List<Color>): List<Color> {
    val esquema = MaterialTheme.colorScheme
    return remember(acentos, esquema.primary, esquema.secondary, esquema.tertiary) {
        when {
            acentos.isEmpty() -> listOf(esquema.primary, esquema.secondary, esquema.tertiary)
            acentos.size == 1 -> listOf(acentos[0], esquema.tertiary)
            else -> acentos
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 520)
@Composable
private fun VistaPreviaBarraDesplazamientoRapido() {
    val categorias = listOf("Arquitectura", "Pruebas", "Seguridad", "Documentación")
    TemaConfigurador(colorDinamico = false, visual = TemaVisual.GEMINI, oscuro = true) {
        val estadoLista = rememberLazyListState(initialFirstVisibleItemIndex = 12)
        Surface(color = LocalEstiloVisual.current.fondoBase) {
            Box(modifier = Modifier.fillMaxSize()) {
                FondoVivo(modifier = Modifier.fillMaxSize())
                LazyColumn(
                    state = estadoLista,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(Espacio.md),
                    verticalArrangement = Arrangement.spacedBy(Espacio.sm),
                ) {
                    items(40) { indice ->
                        val categoria = categorias[indice / 10]
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = Formas.tarjeta,
                        ) {
                            Text(
                                text = "Skill #${indice + 1} · $categoria",
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.padding(Espacio.md),
                            )
                        }
                    }
                }
                BarraDesplazamientoRapido(
                    estado = estadoLista,
                    modifier = Modifier.align(Alignment.CenterEnd),
                    etiqueta = { indice -> categorias[(indice / 10).coerceIn(0, categorias.lastIndex)] },
                )
            }
        }
    }
}
