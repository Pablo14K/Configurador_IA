package ia.configurador.app.ui.componentes

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ia.configurador.app.ui.efectos.rebote
import ia.configurador.app.ui.tema.LocalEstiloVisual
import ia.configurador.app.ui.tema.TemaConfigurador
import kotlin.math.PI
import kotlin.math.cos

/** Representa un paso visible dentro de la barra del asistente. */
data class PasoAsistente(
    val titulo: String,
    val completado: Boolean = false,
    val habilitado: Boolean = true,
)

/** Lista estándar con los 6 pasos del asistente guiado. */
fun pasosAsistentePredeterminados(completados: Set<Int> = emptySet()): List<PasoAsistente> =
    listOf("IA", "Objetivo", "Módulos", "Herramientas", "Vista previa", "Exportar")
        .mapIndexed { indice, titulo ->
            PasoAsistente(
                titulo = titulo,
                completado = indice in completados,
            )
        }

/**
 * Barra de progreso del asistente de 6 pasos con estética de «línea de montaje».
 * En pantallas angostas (como 360 dp) muestra las estaciones en fila y el título del paso actual debajo.
 */
@Composable
fun BarraPasos(
    pasos: List<PasoAsistente>,
    pasoActual: Int,
    onSeleccionarPaso: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (pasos.isEmpty()) return

    val pasoActualSeguro = pasoActual.coerceIn(0, pasos.lastIndex)
    val animaciones = LocalEstiloVisual.current.animaciones
    val enInspeccion = LocalInspectionMode.current
    val acentos = acentosBarraPasos()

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
        label = "ProgresoLineaMontaje",
    )

    val fasePulso = if (animaciones && !enInspeccion) {
        val transicion = rememberInfiniteTransition(label = "LineaMontaje")
        transicion.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "PulsoPasoActual",
        )
    } else {
        remember { mutableFloatStateOf(0.35f) }
    }

    val colorPista = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.90f)
    val colorBordePista = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Espacio.md, vertical = Espacio.sm),
    ) {
        val esAngosto = maxWidth < 540.dp

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Espacio.xs),
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                // Riel continuo de línea de montaje alineado al centro de cada estación
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = Espacio.xs)
                        .height(Espacio.toqueMinimo),
                ) {
                    if (pasos.size > 1) {
                        val xInicio = size.width * (0.5f / pasos.size.toFloat())
                        val xFin = size.width * ((pasos.size - 0.5f) / pasos.size.toFloat())
                        val yCentro = size.height / 2f
                        val anchoPista = (xFin - xInicio).coerceAtLeast(1f)

                        drawLine(
                            color = colorBordePista,
                            start = Offset(xInicio, yCentro),
                            end = Offset(xFin, yCentro),
                            strokeWidth = 6.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                        drawLine(
                            color = colorPista,
                            start = Offset(xInicio, yCentro),
                            end = Offset(xFin, yCentro),
                            strokeWidth = 4.dp.toPx(),
                            cap = StrokeCap.Round,
                        )

                        val p = progresoAnimado.coerceIn(0f, 1f)
                        if (p > 0.002f) {
                            val xProgreso = xInicio + anchoPista * p
                            val degradado = Brush.horizontalGradient(
                                colors = acentos,
                                startX = xInicio,
                                endX = xFin,
                            )
                            drawLine(
                                brush = degradado,
                                start = Offset(xInicio, yCentro),
                                end = Offset(xProgreso, yCentro),
                                strokeWidth = 5.dp.toPx(),
                                cap = StrokeCap.Round,
                            )

                            if (animaciones && !enInspeccion) {
                                val fase = fasePulso.value
                                val xDestello = xInicio + (xProgreso - xInicio) * fase
                                drawCircle(
                                    color = acentos.last().copy(alpha = (1f - fase) * 0.75f),
                                    radius = 3.5.dp.toPx(),
                                    center = Offset(xDestello, yCentro),
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                ) {
                    pasos.forEachIndexed { indice, paso ->
                        CeldaPaso(
                            numero = indice + 1,
                            paso = paso,
                            esActual = indice == pasoActualSeguro,
                            mostrarTituloDebajo = !esAngosto,
                            animaciones = animaciones,
                            leerFasePulso = { fasePulso.value },
                            acentos = acentos,
                            onClick = { onSeleccionarPaso(indice) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            if (esAngosto) {
                val pasoActivo = pasos[pasoActualSeguro]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Espacio.xs),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AnimatedContent(
                        targetState = pasoActivo.titulo,
                        transitionSpec = {
                            if (animaciones) fadeIn(tween(160)) togetherWith fadeOut(tween(120))
                            else EnterTransition.None togetherWith ExitTransition.None
                        },
                        label = "TituloPasoActivo",
                        modifier = Modifier.weight(1f),
                    ) { titulo ->
                        Text(
                            text = titulo,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(modifier = Modifier.size(Espacio.sm))
                    Surface(
                        shape = Formas.pildora,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, acentos[0].copy(alpha = 0.30f)),
                    ) {
                        Text(
                            text = "Paso ${pasoActualSeguro + 1} de ${pasos.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = Espacio.sm, vertical = 2.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CeldaPaso(
    numero: Int,
    paso: PasoAsistente,
    esActual: Boolean,
    mostrarTituloDebajo: Boolean,
    animaciones: Boolean,
    leerFasePulso: () -> Float,
    acentos: List<Color>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaccion = remember { MutableInteractionSource() }
    val especificColor = if (animaciones) tween<Color>(durationMillis = 200) else snap()
    val colorFondo by animateColorAsState(
        targetValue = when {
            esActual -> MaterialTheme.colorScheme.primary
            paso.completado -> MaterialTheme.colorScheme.primaryContainer
            else -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f)
        },
        animationSpec = especificColor,
        label = "ColorFondoPaso",
    )
    val colorContenido by animateColorAsState(
        targetValue = when {
            esActual -> MaterialTheme.colorScheme.onPrimary
            paso.completado -> MaterialTheme.colorScheme.onPrimaryContainer
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = especificColor,
        label = "ColorContenidoPaso",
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
        label = "TamanoNodoPaso",
    )

    val descripcionEstado = when {
        esActual && paso.completado -> "paso actual, completado"
        esActual -> "paso actual"
        paso.completado -> "completado"
        else -> "pendiente"
    }

    Column(
        modifier = modifier
            .rebote(interaccion)
            .clip(Formas.chip)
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
            .padding(vertical = Espacio.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Espacio.toqueMinimo)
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
                    paso.completado -> BorderStroke(1.5.dp, acentos[0].copy(alpha = 0.65f))
                    else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                },
                modifier = Modifier.size(tamanoNodo),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    AnimatedContent(
                        targetState = paso.completado && !esActual,
                        transitionSpec = {
                            if (animaciones) {
                                (fadeIn(tween(150)) + scaleIn(tween(150), initialScale = 0.7f)) togetherWith
                                    (fadeOut(tween(120)) + scaleOut(tween(120), targetScale = 0.7f))
                            } else {
                                EnterTransition.None togetherWith ExitTransition.None
                            }
                        },
                        label = "ContenidoNodoPaso",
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

        if (mostrarTituloDebajo) {
            Text(
                text = paso.titulo,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (esActual) FontWeight.SemiBold else FontWeight.Normal,
                color = if (esActual) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = Espacio.xs),
            )
        }
    }
}

@Composable
private fun acentosBarraPasos(): List<Color> {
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
private fun VistaPreviaBarraPasos() {
    TemaConfigurador(colorDinamico = false) {
        var pasoActual by remember { mutableIntStateOf(2) }
        Surface(color = MaterialTheme.colorScheme.background) {
            BarraPasos(
                pasos = pasosAsistentePredeterminados(completados = setOf(0, 1)),
                pasoActual = pasoActual,
                onSeleccionarPaso = { pasoActual = it },
            )
        }
    }
}
