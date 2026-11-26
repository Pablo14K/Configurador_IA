package ia.configurador.app.ui.componentes

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ia.configurador.app.ui.tema.TemaConfigurador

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
 * Barra de progreso del asistente de 6 pasos.
 * En pantallas angostas (como 360 dp) muestra los números/íconos en fila y el título del paso actual debajo.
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
            ) {
                pasos.forEachIndexed { indice, paso ->
                    val esActual = indice == pasoActualSeguro
                    val conectorIzquierdoActivo = indice > 0 &&
                        (pasos[indice - 1].completado || indice <= pasoActualSeguro)
                    val conectorDerechoActivo = indice < pasos.lastIndex &&
                        (paso.completado || indice < pasoActualSeguro)

                    CeldaPaso(
                        numero = indice + 1,
                        paso = paso,
                        esActual = esActual,
                        mostrarTituloDebajo = !esAngosto,
                        mostrarConectorIzquierdo = indice > 0,
                        mostrarConectorDerecho = indice < pasos.lastIndex,
                        conectorIzquierdoActivo = conectorIzquierdoActivo,
                        conectorDerechoActivo = conectorDerechoActivo,
                        onClick = { onSeleccionarPaso(indice) },
                        modifier = Modifier.weight(1f),
                    )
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
                    Text(
                        text = pasoActivo.titulo,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.size(Espacio.sm))
                    Text(
                        text = "Paso ${pasoActualSeguro + 1} de ${pasos.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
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
    mostrarConectorIzquierdo: Boolean,
    mostrarConectorDerecho: Boolean,
    conectorIzquierdoActivo: Boolean,
    conectorDerechoActivo: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorFondo by animateColorAsState(
        targetValue = when {
            esActual -> MaterialTheme.colorScheme.primary
            paso.completado -> MaterialTheme.colorScheme.primaryContainer
            else -> MaterialTheme.colorScheme.surfaceContainerHigh
        },
        animationSpec = tween(durationMillis = 200),
        label = "ColorFondoPaso",
    )
    val colorContenido by animateColorAsState(
        targetValue = when {
            esActual -> MaterialTheme.colorScheme.onPrimary
            paso.completado -> MaterialTheme.colorScheme.onPrimaryContainer
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(durationMillis = 200),
        label = "ColorContenidoPaso",
    )
    val colorConectorIzquierdo by animateColorAsState(
        targetValue = when {
            !mostrarConectorIzquierdo -> Color.Transparent
            conectorIzquierdoActivo -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.outlineVariant
        },
        animationSpec = tween(durationMillis = 200),
        label = "ColorConectorIzquierdo",
    )
    val colorConectorDerecho by animateColorAsState(
        targetValue = when {
            !mostrarConectorDerecho -> Color.Transparent
            conectorDerechoActivo -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.outlineVariant
        },
        animationSpec = tween(durationMillis = 200),
        label = "ColorConectorDerecho",
    )

    val descripcionEstado = when {
        esActual && paso.completado -> "paso actual, completado"
        esActual -> "paso actual"
        paso.completado -> "completado"
        else -> "pendiente"
    }

    Column(
        modifier = modifier
            .clip(Formas.chip)
            .clickable(
                enabled = paso.habilitado,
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Espacio.toqueMinimo),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(2.dp)
                    .background(colorConectorIzquierdo),
            )
            Surface(
                shape = CircleShape,
                color = colorFondo,
                border = if (!esActual && !paso.completado) {
                    BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                } else {
                    null
                },
                modifier = Modifier.size(if (esActual) 34.dp else 30.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (paso.completado && !esActual) {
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
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(2.dp)
                    .background(colorConectorDerecho),
            )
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
