package ia.configurador.app.ui.componentes

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ia.configurador.app.ui.tema.TemaConfigurador
import ia.configurador.motor.reglas.Aviso
import ia.configurador.motor.reglas.CategoriaAviso
import ia.configurador.motor.reglas.Gravedad
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.automirrored.outlined.CompareArrows
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Widgets

/**
 * Banner que expone un choque entre dos opciones activas y permite elegir con cuál quedarse.
 */
@Composable
fun BannerConflicto(
    opcionA: String,
    opcionB: String,
    mensaje: String,
    onQuedarseConA: () -> Unit,
    onQuedarseConB: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = Formas.tarjeta,
        color = MaterialTheme.colorScheme.errorContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Espacio.md),
            verticalArrangement = Arrangement.spacedBy(Espacio.sm),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Espacio.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.WarningAmber,
                    contentDescription = "Conflicto entre opciones",
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = "Dos opciones chocan",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
            }

            Text(
                text = mensaje,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Espacio.sm),
                verticalArrangement = Arrangement.spacedBy(Espacio.xs),
            ) {
                OutlinedButton(
                    onClick = onQuedarseConA,
                    border = BorderStroke(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.5f),
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    ),
                    modifier = Modifier.heightIn(min = Espacio.toqueMinimo),
                ) {
                    Text(text = "Quedarme con «$opcionA»")
                }

                OutlinedButton(
                    onClick = onQuedarseConB,
                    border = BorderStroke(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.5f),
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    ),
                    modifier = Modifier.heightIn(min = Espacio.toqueMinimo),
                ) {
                    Text(text = "Quedarme con «$opcionB»")
                }
            }
        }
    }
}

/**
 * Banner de sugerencia que propone activar una opción o herramienta complementaria.
 */
@Composable
fun BannerSugerencia(
    titulo: String,
    mensaje: String,
    onActivar: () -> Unit,
    onDescartar: () -> Unit,
    modifier: Modifier = Modifier,
    textoActivar: String = "Activar",
    textoDescartar: String = "Descartar",
) {
    Surface(
        shape = Formas.tarjeta,
        color = MaterialTheme.colorScheme.tertiaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Espacio.md),
            verticalArrangement = Arrangement.spacedBy(Espacio.sm),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Espacio.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lightbulb,
                    contentDescription = "Sugerencia",
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = titulo,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                )
            }

            Text(
                text = mensaje,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Espacio.sm, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = onDescartar,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    ),
                    modifier = Modifier.heightIn(min = Espacio.toqueMinimo),
                ) {
                    Text(textoDescartar)
                }
                Button(
                    onClick = onActivar,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.tertiary,
                        contentColor = MaterialTheme.colorScheme.onTertiary,
                    ),
                    modifier = Modifier.heightIn(min = Espacio.toqueMinimo),
                ) {
                    Text(textoActivar)
                }
            }
        }
    }
}

/**
 * Banner informativo general para notas, advertencias de tamaño o avisos del catálogo.
 */
@Composable
fun BannerAviso(
    mensaje: String,
    modifier: Modifier = Modifier,
    titulo: String? = null,
    textoAccion: String? = null,
    onAccion: (() -> Unit)? = null,
) {
    Surface(
        shape = Formas.tarjeta,
        color = MaterialTheme.colorScheme.secondaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Espacio.md),
            verticalArrangement = Arrangement.spacedBy(Espacio.xs),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(Espacio.sm),
                verticalAlignment = Alignment.Top,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = "Aviso informativo",
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(20.dp),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(Espacio.xs),
                ) {
                    if (!titulo.isNullOrBlank()) {
                        Text(
                            text = titulo,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                    Text(
                        text = mensaje,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }

            if (!textoAccion.isNullOrBlank() && onAccion != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(
                        onClick = onAccion,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        ),
                        modifier = Modifier.heightIn(min = Espacio.toqueMinimo),
                    ) {
                        Text(textoAccion)
                    }
                }
            }
        }
    }
}

/**
 * Chip compacto para la barra superior con el recuento de conflictos y avisos activos.
 */
@Composable
fun ChipContadorAvisos(
    cantidadConflictos: Int = 0,
    cantidadAvisos: Int = 0,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    gravedad: Gravedad? = null,
) {
    val total = (cantidadConflictos + cantidadAvisos).coerceAtLeast(0)
    val hayConflictos = cantidadConflictos > 0

    val nivel = gravedad ?: when {
        hayConflictos -> Gravedad.ERROR
        total > 0 -> Gravedad.INFORMACION
        else -> null
    }
    val (colorFondo, colorContenido) = coloresAviso(nivel)
    val icono = when (nivel) {
        Gravedad.ERROR, Gravedad.ADVERTENCIA -> Icons.Outlined.WarningAmber
        Gravedad.INFORMACION -> Icons.Outlined.Info
        null -> Icons.Filled.CheckCircle
    }

    val descripcionAccesible = when {
        total == 0 -> "Sin avisos ni conflictos. Toca para ver el detalle"
        hayConflictos && cantidadAvisos > 0 ->
            "$cantidadConflictos conflictos y $cantidadAvisos avisos. Toca para resolver"
        hayConflictos -> "$cantidadConflictos conflictos. Toca para resolver"
        else -> "$cantidadAvisos avisos. Toca para ver"
    }

    Box(
        modifier = modifier
            .heightIn(min = Espacio.toqueMinimo)
            .widthIn(min = Espacio.toqueMinimo)
            .clip(Formas.pildora)
            .clickable(
                role = Role.Button,
                onClickLabel = "Abrir panel de avisos",
                onClick = onClick,
            )
            .semantics(mergeDescendants = true) {
                contentDescription = descripcionAccesible
            },
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = Formas.pildora,
            color = colorFondo,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = Espacio.sm, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(Espacio.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = icono,
                    contentDescription = null,
                    tint = colorContenido,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = total.toString(),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = colorContenido,
                )
            }
        }
    }
}

@Composable
private fun coloresAviso(gravedad: Gravedad?) = with(MaterialTheme.colorScheme) {
    when (gravedad) {
        Gravedad.ERROR -> errorContainer to onErrorContainer
        Gravedad.ADVERTENCIA -> tertiaryContainer to onTertiaryContainer
        Gravedad.INFORMACION -> secondaryContainer to onSecondaryContainer
        null -> surfaceContainerHigh to onSurfaceVariant
    }
}

@Composable
internal fun TarjetaAviso(
    aviso: Aviso,
    acciones: List<Pair<String, () -> Unit>> = emptyList(),
) {
    val (fondo, contenido) = coloresAviso(aviso.gravedad)
    val icono = when (aviso.categoria) {
        CategoriaAviso.SEGURIDAD -> Icons.Outlined.Lock
        CategoriaAviso.CONFLICTO -> Icons.Outlined.WarningAmber
        CategoriaAviso.FALTANTE -> Icons.AutoMirrored.Outlined.HelpOutline
        CategoriaAviso.SUGERENCIA -> Icons.Outlined.Lightbulb
        CategoriaAviso.LIMITE -> Icons.Outlined.Speed
        CategoriaAviso.VARIABLE -> Icons.Outlined.Tune
        CategoriaAviso.INSTALADOR -> Icons.Outlined.Build
        CategoriaAviso.CATALOGO -> Icons.Outlined.Widgets
        CategoriaAviso.ARCHIVO -> Icons.Outlined.Description
        CategoriaAviso.COMBINACION -> Icons.AutoMirrored.Outlined.CompareArrows
    }
    Surface(Modifier.fillMaxWidth(), shape = Formas.tarjeta, color = fondo, contentColor = contenido) {
        Column(Modifier.padding(Espacio.md), verticalArrangement = Arrangement.spacedBy(Espacio.xs)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Espacio.sm), verticalAlignment = Alignment.CenterVertically) {
                Icon(icono, contentDescription = null, modifier = Modifier.size(20.dp))
                Text(aviso.titulo, style = MaterialTheme.typography.titleSmall)
            }
            Text(aviso.quePaso, style = MaterialTheme.typography.bodyMedium)
            Text("Por qué: ${aviso.porque}", style = MaterialTheme.typography.bodyMedium)
            Text("Cómo arreglarlo: ${aviso.comoSeArregla}", style = MaterialTheme.typography.bodyMedium)
            if (acciones.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(Espacio.sm)) {
                    acciones.forEach { (etiqueta, ejecutar) ->
                        TextButton(onClick = ejecutar, colors = ButtonDefaults.textButtonColors(contentColor = contenido)) {
                            Text(etiqueta)
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun VistaPreviaAvisos() {
    TemaConfigurador(colorDinamico = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Espacio.md),
                verticalArrangement = Arrangement.spacedBy(Espacio.md),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Espacio.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ChipContadorAvisos(
                        cantidadConflictos = 1,
                        cantidadAvisos = 2,
                        onClick = {},
                    )
                    ChipContadorAvisos(
                        cantidadConflictos = 0,
                        cantidadAvisos = 2,
                        onClick = {},
                    )
                    ChipContadorAvisos(
                        cantidadConflictos = 0,
                        cantidadAvisos = 0,
                        onClick = {},
                    )
                }

                BannerConflicto(
                    opcionA = "Trabajo en silencio",
                    opcionB = "Narrar cada paso",
                    mensaje = "Tienes activado el modo silencioso junto con la narración continua.",
                    onQuedarseConA = {},
                    onQuedarseConB = {},
                )

                BannerSugerencia(
                    titulo = "Falta configurar Codex",
                    mensaje = "Elegiste delegar código a Codex, pero todavía no lo sumaste en Herramientas.",
                    onActivar = {},
                    onDescartar = {},
                )

                BannerAviso(
                    titulo = "Tamaño estimado alto",
                    mensaje = "Tu archivo principal supera los 6.000 tokens y la IA lo relee en cada turno.",
                    textoAccion = "Revisar",
                    onAccion = {},
                )
            }
        }
    }
}
