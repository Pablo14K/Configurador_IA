package ia.configurador.app.ui.componentes

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRailDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import ia.configurador.app.datos.TemaVisual
import ia.configurador.app.ui.SeccionPrincipal
import ia.configurador.app.ui.efectos.FondoVivo
import ia.configurador.app.ui.efectos.TextoVivo
import ia.configurador.app.ui.efectos.rebote
import ia.configurador.app.ui.tema.LocalEstiloVisual
import ia.configurador.app.ui.tema.TemaConfigurador
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor

private val ANCHO_MEDIANO = 600.dp
private val ANCHO_EXPANDIDO = 840.dp
private val ANCHO_RIEL = 96.dp
private val PADDING_VERTICAL_ELEMENTO_RIEL = 3.dp
private val ALTO_CAJA_ICONO_RIEL = 30.dp

/** Clasificación del ancho disponible de la ventana: compacto (< 600 dp), mediano (< 840 dp) o expandido (≥ 840 dp). */
enum class TamanoVentana {
    COMPACTO,
    MEDIANO,
    EXPANDIDO,
}

/**
 * Calcula y recuerda el [TamanoVentana] actual a partir del ancho de la ventana (o de la configuración si aún no hay medidas).
 */
@Composable
fun rememberTamanoVentana(): TamanoVentana {
    val configuracion = LocalConfiguration.current
    val densidad = LocalDensity.current
    val ventana = LocalWindowInfo.current
    val anchoPx = ventana.containerSize.width
    val anchoDp = if (anchoPx > 0) {
        with(densidad) { anchoPx.toDp() }
    } else {
        configuracion.screenWidthDp.dp
    }
    return remember(anchoDp) { clasificarTamanoVentana(anchoDp) }
}

private fun clasificarTamanoVentana(ancho: Dp): TamanoVentana = when {
    ancho < ANCHO_MEDIANO -> TamanoVentana.COMPACTO
    ancho < ANCHO_EXPANDIDO -> TamanoVentana.MEDIANO
    else -> TamanoVentana.EXPANDIDO
}

/**
 * Ocupa el ancho disponible hasta [maximo] y centra el bloque horizontalmente en pantallas anchas.
 */
fun Modifier.anchoLegible(maximo: Dp = 840.dp): Modifier =
    this
        .fillMaxWidth()
        .wrapContentWidth(align = Alignment.CenterHorizontally)
        .widthIn(max = maximo)
        .fillMaxWidth()

/**
 * Riel de navegación lateral para pantallas medianas y grandes con el mismo lenguaje vivo que `BarraPrincipalViva`:
 * indicador deslizante vertical con resorte, rebote del ícono elegido, degradados del modo y fondo translúcido.
 */
@Composable
internal fun RielPrincipalVivo(
    elegida: SeccionPrincipal,
    onSeleccionar: (SeccionPrincipal) -> Unit,
    modifier: Modifier = Modifier,
) {
    val estilo = LocalEstiloVisual.current
    val animaciones = estilo.animaciones
    val acentos = acentosAdaptables()
    val secciones = SeccionPrincipal.entries
    val indiceElegido = secciones.indexOf(elegida).coerceAtLeast(0)

    val indiceAnimado by animateFloatAsState(
        targetValue = indiceElegido.toFloat(),
        animationSpec = if (animaciones) {
            spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow,
            )
        } else {
            snap()
        },
        label = "IndicadorRielPrincipalVivo",
    )

    val coloresBorde = remember(acentos) {
        listOf(
            acentos.first().copy(alpha = 0.18f),
            acentos[1 % acentos.size].copy(alpha = 0.42f),
            acentos.last().copy(alpha = 0.18f),
        )
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f),
        tonalElevation = 0.dp,
        modifier = modifier
            .fillMaxHeight()
            .drawWithContent {
                drawContent()
                val grosor = 1.dp.toPx()
                val xBorde = if (layoutDirection == LayoutDirection.Ltr) {
                    size.width - grosor * 0.5f
                } else {
                    grosor * 0.5f
                }
                drawLine(
                    brush = Brush.verticalGradient(colors = coloresBorde),
                    start = Offset(xBorde, 0f),
                    end = Offset(xBorde, size.height),
                    strokeWidth = grosor,
                )
            },
    ) {
        Column(
            modifier = Modifier
                .width(ANCHO_RIEL)
                .windowInsetsPadding(NavigationRailDefaults.windowInsets)
                .verticalScroll(rememberScrollState())
                .padding(vertical = Espacio.xs),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp, vertical = Espacio.xs),
                contentAlignment = Alignment.Center,
            ) {
                TextoVivo(
                    texto = "Configurador IA",
                    estilo = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = estilo.tipografiaTitulos,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    ),
                )
            }

            Spacer(
                modifier = Modifier
                    .padding(horizontal = Espacio.md, vertical = Espacio.xs)
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Brush.horizontalGradient(colors = coloresBorde)),
            )

            Spacer(modifier = Modifier.height(Espacio.xs))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup()
                    .drawBehind {
                        if (secciones.isEmpty()) return@drawBehind
                        val altoSlot = size.height / secciones.size.toFloat()
                        val anchoPildora = 56.dp.toPx().coerceAtMost(size.width - 12.dp.toPx())
                        val altoPildora = ALTO_CAJA_ICONO_RIEL.toPx()
                        val leftPildora = (size.width - anchoPildora) / 2f
                        val topPildora = indiceAnimado * altoSlot + PADDING_VERTICAL_ELEMENTO_RIEL.toPx()
                        val centroYPildora = topPildora + altoPildora / 2f
                        val radioPildora = CornerRadius(altoPildora / 2f, altoPildora / 2f)

                        val margenHalo = 2.dp.toPx()
                        drawRoundRect(
                            color = acentos[0].copy(alpha = if (estilo.oscuro) 0.16f else 0.10f),
                            topLeft = Offset(leftPildora - margenHalo, topPildora - margenHalo),
                            size = Size(anchoPildora + margenHalo * 2f, altoPildora + margenHalo * 2f),
                            cornerRadius = CornerRadius(
                                radioPildora.x + margenHalo,
                                radioPildora.y + margenHalo,
                            ),
                        )
                        drawRoundRect(
                            brush = Brush.horizontalGradient(
                                colors = acentos.map { it.copy(alpha = if (estilo.oscuro) 0.28f else 0.20f) },
                                startX = leftPildora,
                                endX = leftPildora + anchoPildora,
                            ),
                            topLeft = Offset(leftPildora, topPildora),
                            size = Size(anchoPildora, altoPildora),
                            cornerRadius = radioPildora,
                        )
                        drawRoundRect(
                            brush = Brush.horizontalGradient(
                                colors = acentos.map { it.copy(alpha = 0.72f) },
                                startX = leftPildora,
                                endX = leftPildora + anchoPildora,
                            ),
                            topLeft = Offset(leftPildora, topPildora),
                            size = Size(anchoPildora, altoPildora),
                            cornerRadius = radioPildora,
                            style = Stroke(width = 1.2.dp.toPx()),
                        )

                        val anchoHaz = 3.dp.toPx()
                        val altoHaz = 22.dp.toPx()
                        val xHaz = if (layoutDirection == LayoutDirection.Ltr) 0f else size.width - anchoHaz
                        val yHaz = centroYPildora - altoHaz / 2f
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = acentos,
                                startY = yHaz,
                                endY = yHaz + altoHaz,
                            ),
                            topLeft = Offset(xHaz, yHaz),
                            size = Size(anchoHaz, altoHaz),
                            cornerRadius = CornerRadius(anchoHaz / 2f, anchoHaz / 2f),
                        )
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                secciones.forEach { seccion ->
                    ElementoRielVivo(
                        seccion = seccion,
                        seleccionada = seccion == elegida,
                        animaciones = animaciones,
                        onClick = { onSeleccionar(seccion) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ElementoRielVivo(
    seccion: SeccionPrincipal,
    seleccionada: Boolean,
    animaciones: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaccion = remember { MutableInteractionSource() }
    val escalaIcono = remember { Animatable(1f) }
    var eraSeleccionada by remember { mutableStateOf(seleccionada) }

    LaunchedEffect(seleccionada, animaciones) {
        if (seleccionada && !eraSeleccionada && animaciones) {
            escalaIcono.snapTo(0.84f)
            escalaIcono.animateTo(
                targetValue = 1.14f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
            escalaIcono.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
        } else if (!animaciones || !seleccionada) {
            escalaIcono.snapTo(1f)
        }
        eraSeleccionada = seleccionada
    }

    val especificColor = if (animaciones) tween<Color>(durationMillis = 180) else snap()
    val tinteIcono by animateColorAsState(
        targetValue = if (seleccionada) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = especificColor,
        label = "TinteIconoRielVivo",
    )
    val colorTexto by animateColorAsState(
        targetValue = if (seleccionada) {
            MaterialTheme.colorScheme.onSurface
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = especificColor,
        label = "TextoRielVivo",
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Espacio.xs)
            .heightIn(min = Espacio.toqueMinimo)
            .clip(Formas.tarjeta)
            .rebote(interaccion)
            .selectable(
                selected = seleccionada,
                interactionSource = interaccion,
                indication = LocalIndication.current,
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(horizontal = Espacio.xs, vertical = PADDING_VERTICAL_ELEMENTO_RIEL),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.Top),
    ) {
        Box(
            modifier = Modifier.height(ALTO_CAJA_ICONO_RIEL),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = seccion.icono,
                contentDescription = null,
                tint = tinteIcono,
                modifier = Modifier
                    .size(24.dp)
                    .graphicsLayer {
                        val s = escalaIcono.value
                        scaleX = s
                        scaleY = s
                    },
            )
        }
        Text(
            text = seccion.titulo,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (seleccionada) FontWeight.SemiBold else FontWeight.Medium,
            color = colorTexto,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Barra vertical de progreso del asistente para la columna izquierda del editor en pantallas grandes.
 * Comparte datos, estados accesibles y degradados de acentos con [BarraPasos], mostrando la etiqueta al lado del número.
 */
@Composable
fun BarraPasosVertical(
    pasos: List<PasoAsistente>,
    pasoActual: Int,
    onSeleccionarPaso: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (pasos.isEmpty()) return

    val pasoActualSeguro = pasoActual.coerceIn(0, pasos.lastIndex)
    val estilo = LocalEstiloVisual.current
    val animaciones = estilo.animaciones
    val enInspeccion = LocalInspectionMode.current
    val acentos = acentosAdaptables()

    val ultimoCompletado = pasos.indexOfLast { it.completado }
    val indiceAlcanzado = maxOf(
        pasoActualSeguro,
        if (ultimoCompletado >= 0) (ultimoCompletado + 1).coerceAtMost(pasos.lastIndex) else 0,
    )
    val progresoObjetivo = if (pasos.size <= 1) {
        1f
    } else {
        indiceAlcanzado.toFloat() / (pasos.size - 1).toFloat()
    }
    val progresoAnimado by animateFloatAsState(
        targetValue = progresoObjetivo,
        animationSpec = if (animaciones) {
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow,
            )
        } else {
            snap()
        },
        label = "ProgresoLineaMontajeVertical",
    )

    val fasePulso = if (animaciones && !enInspeccion) {
        val transicion = rememberInfiniteTransition(label = "LineaMontajeVertical")
        transicion.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "PulsoPasoActualVertical",
        )
    } else {
        remember { mutableFloatStateOf(0.35f) }
    }

    val colorPista = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.90f)
    val colorBordePista = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val centrosY = remember(pasos.size) { Array(pasos.size) { mutableFloatStateOf(-1f) } }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Espacio.sm, vertical = Espacio.xs),
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            if (pasos.size <= 1) return@Canvas
            val yInicio = centrosY.first().floatValue
            val yFin = centrosY.last().floatValue
            if (yInicio < 0f || yFin <= yInicio) return@Canvas

            val desplazamientoCentro = Espacio.xs.toPx() + Espacio.toqueMinimo.toPx() / 2f
            val xCentro = if (layoutDirection == LayoutDirection.Ltr) {
                desplazamientoCentro
            } else {
                size.width - desplazamientoCentro
            }

            drawLine(
                color = colorBordePista,
                start = Offset(xCentro, yInicio),
                end = Offset(xCentro, yFin),
                strokeWidth = 6.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawLine(
                color = colorPista,
                start = Offset(xCentro, yInicio),
                end = Offset(xCentro, yFin),
                strokeWidth = 4.dp.toPx(),
                cap = StrokeCap.Round,
            )

            val p = progresoAnimado.coerceIn(0f, 1f)
            if (p > 0.002f) {
                val posicion = p * (pasos.size - 1).toFloat()
                val indiceInferior = floor(posicion).toInt().coerceIn(0, pasos.lastIndex)
                val indiceSuperior = (indiceInferior + 1).coerceAtMost(pasos.lastIndex)
                val fraccion = (posicion - indiceInferior).coerceIn(0f, 1f)
                val yInf = centrosY[indiceInferior].floatValue
                val ySup = centrosY[indiceSuperior].floatValue
                val yProgreso = if (yInf >= 0f && ySup >= 0f) {
                    yInf + (ySup - yInf) * fraccion
                } else {
                    yInicio + (yFin - yInicio) * p
                }

                val degradado = Brush.verticalGradient(
                    colors = acentos,
                    startY = yInicio,
                    endY = yFin,
                )
                drawLine(
                    brush = degradado,
                    start = Offset(xCentro, yInicio),
                    end = Offset(xCentro, yProgreso),
                    strokeWidth = 5.dp.toPx(),
                    cap = StrokeCap.Round,
                )

                if (animaciones && !enInspeccion) {
                    val fase = fasePulso.value
                    val yDestello = yInicio + (yProgreso - yInicio) * fase
                    drawCircle(
                        color = acentos.last().copy(alpha = (1f - fase) * 0.75f),
                        radius = 3.5.dp.toPx(),
                        center = Offset(xCentro, yDestello),
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .selectableGroup(),
        ) {
            pasos.forEachIndexed { indice, paso ->
                FilaPasoVertical(
                    numero = indice + 1,
                    paso = paso,
                    esActual = indice == pasoActualSeguro,
                    oscuro = estilo.oscuro,
                    animaciones = animaciones,
                    leerFasePulso = { fasePulso.value },
                    acentos = acentos,
                    onClick = { onSeleccionarPaso(indice) },
                    modifier = Modifier.onPlaced { coordenadas ->
                        if (indice in centrosY.indices) {
                            val centro = coordenadas.positionInParent().y + coordenadas.size.height / 2f
                            if (centrosY[indice].floatValue != centro) {
                                centrosY[indice].floatValue = centro
                            }
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun FilaPasoVertical(
    numero: Int,
    paso: PasoAsistente,
    esActual: Boolean,
    oscuro: Boolean,
    animaciones: Boolean,
    leerFasePulso: () -> Float,
    acentos: List<Color>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaccion = remember { MutableInteractionSource() }
    val especificColor = if (animaciones) tween<Color>(durationMillis = 200) else snap()

    val colorFila by animateColorAsState(
        targetValue = if (esActual) {
            acentos[0].copy(alpha = if (oscuro) 0.14f else 0.08f)
        } else {
            Color.Transparent
        },
        animationSpec = especificColor,
        label = "FondoFilaPasoVertical",
    )
    val colorTitulo by animateColorAsState(
        targetValue = when {
            esActual -> MaterialTheme.colorScheme.primary
            paso.completado -> MaterialTheme.colorScheme.onSurface
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = especificColor,
        label = "ColorTituloPasoVertical",
    )

    val descripcionEstado = when {
        esActual && paso.completado -> "paso actual, completado"
        esActual -> "paso actual"
        paso.completado -> "completado"
        else -> "pendiente"
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .rebote(interaccion)
            .clip(Formas.campo)
            .background(colorFila)
            .clickable(
                enabled = paso.habilitado,
                interactionSource = interaccion,
                indication = LocalIndication.current,
                role = Role.Tab,
                onClickLabel = "Ir al paso ${paso.titulo}",
                onClick = onClick,
            )
            .semantics(mergeDescendants = true) {
                selected = esActual
                contentDescription = "Paso $numero: ${paso.titulo}, $descripcionEstado"
            }
            .padding(horizontal = Espacio.xs, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Espacio.sm),
    ) {
        NodoPasoVertical(
            numero = numero,
            esActual = esActual,
            completado = paso.completado,
            animaciones = animaciones,
            leerFasePulso = leerFasePulso,
            acentos = acentos,
        )

        Text(
            text = paso.titulo,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (esActual) FontWeight.SemiBold else FontWeight.Medium,
            color = if (paso.habilitado) colorTitulo else colorTitulo.copy(alpha = 0.5f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(end = Espacio.xs),
        )
    }
}

@Composable
private fun NodoPasoVertical(
    numero: Int,
    esActual: Boolean,
    completado: Boolean,
    animaciones: Boolean,
    leerFasePulso: () -> Float,
    acentos: List<Color>,
) {
    val especificColor = if (animaciones) tween<Color>(durationMillis = 200) else snap()
    val colorFondo by animateColorAsState(
        targetValue = when {
            esActual -> MaterialTheme.colorScheme.primary
            completado -> MaterialTheme.colorScheme.primaryContainer
            else -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f)
        },
        animationSpec = especificColor,
        label = "ColorFondoPasoVertical",
    )
    val colorContenido by animateColorAsState(
        targetValue = when {
            esActual -> MaterialTheme.colorScheme.onPrimary
            completado -> MaterialTheme.colorScheme.onPrimaryContainer
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = especificColor,
        label = "ColorContenidoPasoVertical",
    )
    val tamanoNodo by animateDpAsState(
        targetValue = if (esActual) 34.dp else 28.dp,
        animationSpec = if (animaciones) {
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium,
            )
        } else {
            snap()
        },
        label = "TamanoNodoPasoVertical",
    )

    Box(
        modifier = Modifier
            .size(Espacio.toqueMinimo)
            .drawBehind {
                if (esActual) {
                    val fase = leerFasePulso()
                    val aliento = if (animaciones) 0.5f - 0.5f * cos(fase * 2f * PI.toFloat()) else 0.45f
                    val radioBase = 17.dp.toPx()

                    if (animaciones) {
                        drawCircle(
                            color = acentos[0].copy(alpha = (1f - fase) * 0.34f),
                            radius = radioBase + fase * 8.dp.toPx(),
                            center = center,
                            style = Stroke(width = 2.dp.toPx()),
                        )
                    }
                    drawCircle(
                        brush = Brush.linearGradient(colors = acentos),
                        radius = radioBase + (2.dp + 1.dp * aliento).toPx(),
                        center = center,
                        alpha = 0.85f,
                        style = Stroke(width = 2.dp.toPx()),
                    )
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = CircleShape,
            color = colorFondo,
            border = when {
                esActual -> null
                completado -> BorderStroke(1.5.dp, acentos[0].copy(alpha = 0.65f))
                else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            },
            modifier = Modifier.size(tamanoNodo),
        ) {
            Box(contentAlignment = Alignment.Center) {
                AnimatedContent(
                    targetState = completado && !esActual,
                    transitionSpec = {
                        if (animaciones) {
                            (fadeIn(tween(150)) + scaleIn(tween(150), initialScale = 0.7f)) togetherWith
                                (fadeOut(tween(120)) + scaleOut(tween(120), targetScale = 0.7f))
                        } else {
                            EnterTransition.None togetherWith ExitTransition.None
                        }
                    },
                    label = "ContenidoNodoPasoVertical",
                ) { mostrarCheck ->
                    if (mostrarCheck) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            tint = colorContenido,
                            modifier = Modifier.size(16.dp),
                        )
                    } else {
                        Text(
                            text = numero.toString(),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (esActual) FontWeight.Bold else FontWeight.Medium,
                            color = colorContenido,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun acentosAdaptables(): List<Color> {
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

@Composable
private fun MuestraDisenoAdaptable(
    visual: TemaVisual,
    oscuro: Boolean,
    anchoColumnaPasos: Dp,
) {
    TemaConfigurador(
        oscuro = oscuro,
        colorDinamico = false,
        visual = visual,
    ) {
        var seccion by remember { mutableStateOf(SeccionPrincipal.INICIO) }
        var pasoActual by remember { mutableIntStateOf(2) }
        val tamanoVentana = rememberTamanoVentana()
        val pasos = remember(pasoActual) { pasosAsistentePredeterminados(completados = (0 until pasoActual).toSet()) }
        val etiquetaVentana = when (tamanoVentana) {
            TamanoVentana.COMPACTO -> "Compacto"
            TamanoVentana.MEDIANO -> "Mediano"
            TamanoVentana.EXPANDIDO -> "Expandido"
        }

        Box(modifier = Modifier.fillMaxSize()) {
            FondoVivo(modifier = Modifier.fillMaxSize())
            Row(modifier = Modifier.fillMaxSize()) {
                RielPrincipalVivo(
                    elegida = seccion,
                    onSeleccionar = { seccion = it },
                )
                BarraPasosVertical(
                    pasos = pasos,
                    pasoActual = pasoActual,
                    onSeleccionarPaso = { pasoActual = it },
                    modifier = Modifier
                        .width(anchoColumnaPasos)
                        .padding(vertical = Espacio.xs),
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(Espacio.md),
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        shape = Formas.tarjetaDestacada,
                        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.anchoLegible(maximo = 560.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(Espacio.lg),
                            verticalArrangement = Arrangement.spacedBy(Espacio.sm),
                        ) {
                            TextoVivo(
                                texto = "${visual.etiqueta} · $etiquetaVentana",
                                estilo = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            )
                            Text(
                                text = "Sección activa: ${seccion.titulo}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Paso ${pasoActual + 1} de ${pasos.size}: ${pasos[pasoActual].titulo}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(name = "Tablet · Normal", showBackground = true, widthDp = 1024, heightDp = 700)
@Composable
private fun VistaPreviaTabletNormal() {
    MuestraDisenoAdaptable(visual = TemaVisual.NORMAL, oscuro = false, anchoColumnaPasos = 256.dp)
}

@Preview(name = "Tablet · Codex", showBackground = true, widthDp = 1024, heightDp = 700)
@Composable
private fun VistaPreviaTabletCodex() {
    MuestraDisenoAdaptable(visual = TemaVisual.CODEX, oscuro = true, anchoColumnaPasos = 256.dp)
}

@Preview(name = "Tablet · Claude", showBackground = true, widthDp = 1024, heightDp = 700)
@Composable
private fun VistaPreviaTabletClaude() {
    MuestraDisenoAdaptable(visual = TemaVisual.CLAUDE, oscuro = false, anchoColumnaPasos = 256.dp)
}

@Preview(name = "Tablet · Gemini", showBackground = true, widthDp = 1024, heightDp = 700)
@Composable
private fun VistaPreviaTabletGemini() {
    MuestraDisenoAdaptable(visual = TemaVisual.GEMINI, oscuro = true, anchoColumnaPasos = 256.dp)
}

@Preview(name = "Horizontal · Normal", showBackground = true, widthDp = 800, heightDp = 360)
@Composable
private fun VistaPreviaHorizontalNormal() {
    MuestraDisenoAdaptable(visual = TemaVisual.NORMAL, oscuro = false, anchoColumnaPasos = 220.dp)
}

@Preview(name = "Horizontal · Codex", showBackground = true, widthDp = 800, heightDp = 360)
@Composable
private fun VistaPreviaHorizontalCodex() {
    MuestraDisenoAdaptable(visual = TemaVisual.CODEX, oscuro = true, anchoColumnaPasos = 220.dp)
}

@Preview(name = "Horizontal · Claude", showBackground = true, widthDp = 800, heightDp = 360)
@Composable
private fun VistaPreviaHorizontalClaude() {
    MuestraDisenoAdaptable(visual = TemaVisual.CLAUDE, oscuro = false, anchoColumnaPasos = 220.dp)
}

@Preview(name = "Horizontal · Gemini", showBackground = true, widthDp = 800, heightDp = 360)
@Composable
private fun VistaPreviaHorizontalGemini() {
    MuestraDisenoAdaptable(visual = TemaVisual.GEMINI, oscuro = true, anchoColumnaPasos = 220.dp)
}

/** Columnas de tarjetas para Guardadas y Plantillas: 1 en teléfono, 2 en mediano, 3 en tablet. */
fun columnasPara(tamano: TamanoVentana): Int = when (tamano) {
    TamanoVentana.COMPACTO -> 1
    TamanoVentana.MEDIANO -> 2
    TamanoVentana.EXPANDIDO -> 3
}
