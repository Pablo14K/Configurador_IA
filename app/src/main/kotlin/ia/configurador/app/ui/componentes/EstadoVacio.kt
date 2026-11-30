package ia.configurador.app.ui.componentes

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ia.configurador.app.ui.efectos.aparecer
import ia.configurador.app.ui.efectos.rebote
import ia.configurador.app.ui.tema.LocalEstiloVisual
import ia.configurador.app.ui.tema.TemaConfigurador

/**
 * Bloque centrado para listas o pantallas sin contenido, con ícono flotante,
 * título y mensaje con entrada escalonada, y acción principal opcional.
 */
@Composable
fun EstadoVacio(
    icono: ImageVector,
    titulo: String,
    mensaje: String,
    modifier: Modifier = Modifier,
    textoAccion: String? = null,
    onAccion: (() -> Unit)? = null,
    descripcionIcono: String? = null,
) {
    val animaciones = LocalEstiloVisual.current.animaciones
    val enInspeccion = LocalInspectionMode.current
    val acentos = acentosEstadoVacio()

    val faseFlote = if (animaciones && !enInspeccion) {
        val transicion = rememberInfiniteTransition(label = "EstadoVacioFlote")
        transicion.animateFloat(
            initialValue = -1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "FloteIconoEstadoVacio",
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(Espacio.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Espacio.md, Alignment.CenterVertically),
    ) {
        Box(
            modifier = Modifier
                .size(88.dp)
                .drawBehind {
                    val f = faseFlote.value
                    val aliento = (f + 1f) * 0.5f
                    drawCircle(
                        color = acentos[0].copy(alpha = 0.11f + 0.07f * aliento),
                        radius = (39.dp + 3.dp * aliento).toPx(),
                        center = center,
                    )
                    drawCircle(
                        brush = Brush.linearGradient(colors = acentos.map { it.copy(alpha = 0.36f) }),
                        radius = (39.dp + 1.5.dp * aliento).toPx(),
                        center = center,
                        style = Stroke(width = 1.2.dp.toPx()),
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .graphicsLayer {
                        if (animaciones && !enInspeccion) {
                            translationY = faseFlote.value * 4.dp.toPx()
                        }
                    }
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f))
                    .border(
                        width = 1.5.dp,
                        brush = Brush.linearGradient(colors = acentos.map { it.copy(alpha = 0.55f) }),
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icono,
                    contentDescription = descripcionIcono,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(36.dp),
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Espacio.sm),
        ) {
            Text(
                text = titulo,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.aparecer(0),
            )
            Text(
                text = mensaje,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.aparecer(1),
            )
        }

        if (!textoAccion.isNullOrBlank() && onAccion != null) {
            val interaccion = remember { MutableInteractionSource() }
            Button(
                onClick = onAccion,
                interactionSource = interaccion,
                modifier = Modifier
                    .heightIn(min = Espacio.toqueMinimo)
                    .aparecer(2)
                    .rebote(interaccion),
            ) {
                Text(textoAccion)
            }
        }
    }
}

@Composable
private fun acentosEstadoVacio(): List<Color> {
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
private fun VistaPreviaEstadoVacio() {
    TemaConfigurador(colorDinamico = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            EstadoVacio(
                icono = Icons.Outlined.FolderOpen,
                titulo = "Aún no tienes configuraciones",
                mensaje = "Crea tu primera guía de trabajo en dos minutos o parte desde una plantilla.",
                textoAccion = "Nueva configuración",
                onAccion = {},
            )
        }
    }
}
