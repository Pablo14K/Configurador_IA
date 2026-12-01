package ia.configurador.app.ui.componentes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ia.configurador.app.ui.efectos.entradaTema
import ia.configurador.app.ui.efectos.rebote
import ia.configurador.app.ui.efectos.toqueTema
import ia.configurador.app.ui.tema.LocalEstiloVisual
import ia.configurador.app.ui.tema.TemaConfigurador

/**
 * Tarjeta de elemento guardado en «Mis configuraciones», con resumen de IA, fecha,
 * cantidad de reglas y menú contextual para duplicar, exportar, renombrar o borrar.
 */
@Composable
fun TarjetaPerfil(
    nombre: String,
    iaPrincipal: String,
    fechaModificacion: String,
    cantidadReglas: Int,
    onClick: () -> Unit,
    onDuplicar: () -> Unit,
    onDescargar: () -> Unit,
    onRenombrar: () -> Unit,
    onBorrar: () -> Unit,
    modifier: Modifier = Modifier,
    onCompartirQr: (() -> Unit)? = null,
) {
    var menuAbierto by remember { mutableStateOf(false) }
    val interaccion = remember { MutableInteractionSource() }
    val acentos = acentosTarjetaPerfil()

    val textoReglas = when (cantidadReglas) {
        0 -> "Sin reglas"
        1 -> "1 regla"
        else -> "$cantidadReglas reglas"
    }

    val forma = Formas.tarjetaDestacada

    Surface(
        shape = forma,
        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.90f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.78f)),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 80.dp)
            .entradaTema()
            .rebote(interaccion)
            .clip(forma)
            .clickable(
                interactionSource = interaccion,
                indication = LocalIndication.current,
                role = Role.Button,
                onClickLabel = "Abrir configuración $nombre",
                onClick = onClick,
            )
            .toqueTema(interaccion),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawWithCache {
                    val c0 = acentos[0]
                    val brillo = Brush.radialGradient(
                        colors = listOf(
                            c0.copy(alpha = 0.11f),
                            Color.Transparent,
                        ),
                        center = Offset(32.dp.toPx(), 28.dp.toPx()),
                        radius = 104.dp.toPx(),
                    )
                    val franja = Brush.verticalGradient(
                        colors = acentos.map { it.copy(alpha = 0.85f) },
                    )
                    val anchoFranja = 4.dp.toPx()
                    val margenVertical = 14.dp.toPx()
                    val radioFranja = CornerRadius(anchoFranja / 2f, anchoFranja / 2f)

                    onDrawBehind {
                        drawRect(brush = brillo)
                        val altoFranja = (size.height - margenVertical * 2f).coerceAtLeast(8.dp.toPx())
                        drawRoundRect(
                            brush = franja,
                            topLeft = Offset(0f, (size.height - altoFranja) / 2f),
                            size = Size(anchoFranja, altoFranja),
                            cornerRadius = radioFranja,
                        )
                    }
                }
                .padding(
                    start = Espacio.md,
                    top = Espacio.md,
                    end = Espacio.xs,
                    bottom = Espacio.md,
                ),
            verticalArrangement = Arrangement.spacedBy(Espacio.sm),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Espacio.md),
                verticalAlignment = Alignment.Top,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(Formas.campo)
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f))
                        .border(1.dp, acentos[0].copy(alpha = 0.35f), Formas.campo),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.SmartToy,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(24.dp),
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = nombre,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = iaPrincipal,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Box {
                    IconButton(onClick = { menuAbierto = true }) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = "Más acciones para $nombre",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    DropdownMenu(
                        expanded = menuAbierto,
                        onDismissRequest = { menuAbierto = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("Duplicar") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.ContentCopy,
                                    contentDescription = null,
                                )
                            },
                            onClick = {
                                menuAbierto = false
                                onDuplicar()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Descargar") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Download,
                                    contentDescription = null,
                                )
                            },
                            onClick = {
                                menuAbierto = false
                                onDescargar()
                            },
                        )
                        if (onCompartirQr != null) {
                            DropdownMenuItem(
                                text = { Text("Compartir por QR") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.QrCode2,
                                        contentDescription = null,
                                    )
                                },
                                onClick = {
                                    menuAbierto = false
                                    onCompartirQr()
                                },
                            )
                        }
                        DropdownMenuItem(
                            text = { Text("Renombrar") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = null,
                                )
                            },
                            onClick = {
                                menuAbierto = false
                                onRenombrar()
                            },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Borrar",
                                    color = MaterialTheme.colorScheme.error,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            },
                            onClick = {
                                menuAbierto = false
                                onBorrar()
                            },
                        )
                    }
                }
            }

            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = Espacio.sm),
                horizontalArrangement = Arrangement.spacedBy(Espacio.md),
                verticalArrangement = Arrangement.spacedBy(Espacio.xs),
            ) {
                DatoTarjetaPerfil(
                    icono = Icons.Outlined.Tune,
                    texto = textoReglas,
                )
                DatoTarjetaPerfil(
                    icono = Icons.Outlined.Schedule,
                    texto = "Editado el $fechaModificacion",
                )
            }
        }
    }
}

@Composable
private fun DatoTarjetaPerfil(
    icono: ImageVector,
    texto: String,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(Espacio.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icono,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = texto,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun acentosTarjetaPerfil(): List<Color> {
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
private fun VistaPreviaTarjetaPerfil() {
    TemaConfigurador(colorDinamico = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Espacio.md),
                verticalArrangement = Arrangement.spacedBy(Espacio.sm),
            ) {
                TarjetaPerfil(
                    nombre = "Director + Codex + Gemini",
                    iaPrincipal = "Claude Code",
                    fechaModificacion = "26/11/2026",
                    cantidadReglas = 18,
                    onClick = {},
                    onDuplicar = {},
                    onDescargar = {},
                    onRenombrar = {},
                    onBorrar = {},
                )
                TarjetaPerfil(
                    nombre = "Revisor estricto para producción",
                    iaPrincipal = "Codex CLI",
                    fechaModificacion = "25/11/2026",
                    cantidadReglas = 9,
                    onClick = {},
                    onDuplicar = {},
                    onDescargar = {},
                    onRenombrar = {},
                    onBorrar = {},
                )
            }
        }
    }
}
