package ia.configurador.app.ui.componentes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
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
) {
    var menuAbierto by remember { mutableStateOf(false) }

    val textoReglas = when (cantidadReglas) {
        0 -> "Sin reglas"
        1 -> "1 regla"
        else -> "$cantidadReglas reglas"
    }

    val forma = Formas.tarjetaDestacada

    Surface(
        shape = forma,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 80.dp)
            .clip(forma)
            .clickable(
                role = Role.Button,
                onClickLabel = "Abrir configuración $nombre",
                onClick = onClick,
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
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
                        .background(MaterialTheme.colorScheme.primaryContainer),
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
