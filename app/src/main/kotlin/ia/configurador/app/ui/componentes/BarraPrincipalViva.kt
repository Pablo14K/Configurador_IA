package ia.configurador.app.ui.componentes

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarDefaults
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ia.configurador.app.datos.TemaVisual
import ia.configurador.app.ui.SeccionPrincipal
import ia.configurador.app.ui.efectos.rebote
import ia.configurador.app.ui.tema.LocalEstiloVisual
import ia.configurador.app.ui.tema.TemaConfigurador

/**
 * Barra de navegación inferior viva con indicador deslizante con resorte,
 * rebote en el ícono elegido y degradados con los acentos del tema activo.
 */
@Composable
internal fun BarraPrincipalViva(
    elegida: SeccionPrincipal,
    onSeleccionar: (SeccionPrincipal) -> Unit,
) {
    val estilo = LocalEstiloVisual.current
    val animaciones = estilo.animaciones
    val acentos = acentosBarraPrincipal()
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
        label = "IndicadorBarraPrincipalViva",
    )

    val coloresBordeSuperior = remember(acentos) {
        listOf(
            acentos.first().copy(alpha = 0.18f),
            acentos[1 % acentos.size].copy(alpha = 0.42f),
            acentos.last().copy(alpha = 0.18f),
        )
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.92f),
        tonalElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .drawWithContent {
                drawContent()
                drawLine(
                    brush = Brush.horizontalGradient(colors = coloresBordeSuperior),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, 0f),
                    strokeWidth = 1.dp.toPx(),
                )
            },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(NavigationBarDefaults.windowInsets)
                .padding(horizontal = Espacio.xs, vertical = Espacio.xs)
                .selectableGroup()
                .drawBehind {
                    if (secciones.isEmpty()) return@drawBehind
                    val anchoSlot = size.width / secciones.size.toFloat()
                    val centroX = (indiceAnimado + 0.5f) * anchoSlot
                    val anchoPildora = (anchoSlot - 10.dp.toPx()).coerceIn(42.dp.toPx(), 64.dp.toPx())
                    val altoPildora = 32.dp.toPx()
                    val topPildora = 6.dp.toPx()
                    val leftPildora = centroX - anchoPildora / 2f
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

                    val anchoHaz = 22.dp.toPx()
                    val altoHaz = 3.dp.toPx()
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = acentos,
                            startX = centroX - anchoHaz / 2f,
                            endX = centroX + anchoHaz / 2f,
                        ),
                        topLeft = Offset(centroX - anchoHaz / 2f, 0f),
                        size = Size(anchoHaz, altoHaz),
                        cornerRadius = CornerRadius(altoHaz / 2f, altoHaz / 2f),
                    )
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            secciones.forEach { seccion ->
                ElementoBarraViva(
                    seccion = seccion,
                    seleccionada = seccion == elegida,
                    animaciones = animaciones,
                    onClick = { onSeleccionar(seccion) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun ElementoBarraViva(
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
        label = "TinteIconoBarraViva",
    )
    val colorTexto by animateColorAsState(
        targetValue = if (seleccionada) {
            MaterialTheme.colorScheme.onSurface
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = especificColor,
        label = "TextoBarraViva",
    )

    Column(
        modifier = modifier
            .heightIn(min = 60.dp)
            .clip(Formas.tarjeta)
            .rebote(interaccion)
            .selectable(
                selected = seleccionada,
                interactionSource = interaccion,
                indication = LocalIndication.current,
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(horizontal = 2.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.Top),
    ) {
        Box(
            modifier = Modifier.height(32.dp),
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

@Composable
private fun acentosBarraPrincipal(): List<Color> {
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
private fun VistaPreviaBarraPrincipalViva() {
    TemaConfigurador(colorDinamico = false, visual = TemaVisual.GEMINI, oscuro = true) {
        var elegida by remember { mutableStateOf(SeccionPrincipal.INICIO) }
        Surface(color = MaterialTheme.colorScheme.background) {
            BarraPrincipalViva(elegida = elegida, onSeleccionar = { elegida = it })
        }
    }
}
