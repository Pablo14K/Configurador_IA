package ia.configurador.app.ui.componentes

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import ia.configurador.app.datos.TemaVisual
import ia.configurador.app.ui.efectos.IndicadorCarga
import ia.configurador.app.ui.efectos.PulsoVivo
import ia.configurador.app.ui.efectos.TextoVivo
import ia.configurador.app.ui.efectos.bordeVivo
import ia.configurador.app.ui.efectos.entradaTema
import ia.configurador.app.ui.efectos.rebote
import ia.configurador.app.ui.efectos.toqueTema
import ia.configurador.app.ui.tema.TemaConfigurador

/**
 * Muestra el código QR de una configuración para que otro teléfono lo lea, o la alternativa de
 * compartirla como archivo `.configia.json` si el perfil excede la capacidad de un QR.
 */
@Composable
fun DialogoCompartirQr(
    nombre: String,
    imagen: ImageBitmap?,
    demasiadoGrande: Boolean,
    alCompartirArchivo: () -> Unit,
    alCerrar: () -> Unit,
) {
    Dialog(
        onDismissRequest = alCerrar,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Espacio.md)
                .widthIn(max = 420.dp),
            contentAlignment = Alignment.Center,
        ) {
            TarjetaCompartirQr(
                nombre = nombre,
                imagen = imagen,
                demasiadoGrande = demasiadoGrande,
                alCompartirArchivo = alCompartirArchivo,
                alCerrar = alCerrar,
            )
        }
    }
}

@Composable
private fun TarjetaCompartirQr(
    nombre: String,
    imagen: ImageBitmap?,
    demasiadoGrande: Boolean,
    alCompartirArchivo: () -> Unit,
    alCerrar: () -> Unit,
) {
    val nombreVisible = nombre.trim().ifEmpty { "Configuración sin nombre" }
    val interaccionArchivo = remember { MutableInteractionSource() }
    val interaccionCerrar = remember { MutableInteractionSource() }

    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .entradaTema(0),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(Espacio.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Espacio.md),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Espacio.xs),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Espacio.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.QrCode2,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                    TextoVivo(
                        texto = "Compartir por QR",
                        estilo = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.semantics { heading() },
                    )
                }

                Text(
                    text = nombreVisible,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (demasiadoGrande) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(Espacio.md),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(Espacio.sm),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(Formas.campo)
                                .background(MaterialTheme.colorScheme.secondaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Description,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        Text(
                            text = "No entra en un código QR",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = "Esta configuración supera el tamaño máximo que cabe en un QR. Compártela como archivo .configia.json para importarla en el otro teléfono.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                PulsoVivo(modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = alCompartirArchivo,
                        interactionSource = interaccionArchivo,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = Espacio.toqueMinimo)
                            .rebote(interaccionArchivo),
                    ) {
                        Text("Compartir como archivo")
                    }
                }
            } else {
                val formaMarco = MaterialTheme.shapes.large
                if (imagen == null) {
                    Box(
                        modifier = Modifier
                            .size(220.dp)
                            .clip(formaMarco)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(Espacio.sm),
                        ) {
                            IndicadorCarga(tamano = 48.dp)
                            Text(
                                text = "Generando QR…",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else {
                    // El QR siempre se dibuja sobre blanco puro para conservar contraste legible en todos los temas.
                    Box(
                        modifier = Modifier
                            .size(220.dp)
                            .bordeVivo(forma = formaMarco, ancho = 2.5.dp, activo = true)
                            .clip(formaMarco)
                            .background(Color.White)
                            .padding(Espacio.md),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            bitmap = imagen,
                            contentDescription = "Código QR de $nombreVisible",
                            contentScale = ContentScale.Fit,
                            filterQuality = FilterQuality.None,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }

                Text(
                    text = "Abre Configurador IA en el otro teléfono › Importar › Desde un QR",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )

                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.90f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(Espacio.sm),
                        horizontalArrangement = Arrangement.spacedBy(Espacio.sm),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = "Aviso importante",
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(18.dp),
                        )
                        Text(
                            text = "El QR contiene tu configuración: muéstralo sólo a quien quieras. Las skills de terceros no viajan en el QR.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(
                    onClick = alCerrar,
                    interactionSource = interaccionCerrar,
                    modifier = Modifier
                        .heightIn(min = Espacio.toqueMinimo)
                        .widthIn(min = Espacio.toqueMinimo)
                        .rebote(interaccionCerrar),
                ) {
                    Text("Cerrar")
                }
            }
        }
    }
}

/**
 * Hoja inferior con dos opciones para leer un código QR sin pedir permiso de cámara:
 * abrir la cámara del sistema para tomar una foto o elegir una imagen existente.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HojaLeerQr(
    leyendo: Boolean,
    error: String?,
    alTomarFoto: () -> Unit,
    alElegirImagen: () -> Unit,
    alCerrar: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = alCerrar) {
        ContenidoHojaLeerQr(
            leyendo = leyendo,
            error = error,
            alTomarFoto = alTomarFoto,
            alElegirImagen = alElegirImagen,
            alCerrar = alCerrar,
        )
    }
}

@Composable
private fun ContenidoHojaLeerQr(
    leyendo: Boolean,
    error: String?,
    alTomarFoto: () -> Unit,
    alElegirImagen: () -> Unit,
    alCerrar: () -> Unit,
) {
    val interaccionCerrar = remember { MutableInteractionSource() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = Espacio.md, vertical = Espacio.sm),
        verticalArrangement = Arrangement.spacedBy(Espacio.md),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Espacio.xs),
        ) {
            TextoVivo(
                texto = "Importar desde un QR",
                estilo = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                modifier = Modifier.semantics { heading() },
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(Espacio.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "No hace falta dar permiso de cámara: usa la cámara del teléfono o una imagen guardada.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (leyendo) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .bordeVivo(forma = MaterialTheme.shapes.large, ancho = 1.6.dp, activo = true),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Espacio.md),
                    horizontalArrangement = Arrangement.spacedBy(Espacio.md),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IndicadorCarga(tamano = 40.dp)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Leyendo el código QR…",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Esto tarda apenas un momento.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        if (!error.isNullOrBlank()) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.errorContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Espacio.md),
                    horizontalArrangement = Arrangement.spacedBy(Espacio.sm),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.WarningAmber,
                        contentDescription = "Error al leer el código QR",
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(20.dp),
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(Espacio.xs),
                    ) {
                        Text(
                            text = error,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                        Text(
                            text = "Prueba tomar otra foto de frente con buena luz o elige una captura más nítida del QR.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                    }
                }
            }
        }

        OpcionLecturaQr(
            titulo = "Tomar una foto del QR",
            detalle = "Abre la cámara del sistema sin conceder permisos a esta app.",
            icono = Icons.Outlined.PhotoCamera,
            habilitada = !leyendo,
            indice = 0,
            onClick = alTomarFoto,
        )

        OpcionLecturaQr(
            titulo = "Elegir una imagen",
            detalle = "Selecciona una captura de pantalla o foto guardada.",
            icono = Icons.Outlined.PhotoLibrary,
            habilitada = !leyendo,
            indice = 1,
            onClick = alElegirImagen,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            TextButton(
                onClick = alCerrar,
                interactionSource = interaccionCerrar,
                modifier = Modifier
                    .heightIn(min = Espacio.toqueMinimo)
                    .widthIn(min = Espacio.toqueMinimo)
                    .rebote(interaccionCerrar),
            ) {
                Text("Cerrar")
            }
        }
    }
}

@Composable
private fun OpcionLecturaQr(
    titulo: String,
    detalle: String,
    icono: ImageVector,
    habilitada: Boolean,
    indice: Int,
    onClick: () -> Unit,
) {
    val interaccion = remember { MutableInteractionSource() }
    val forma = MaterialTheme.shapes.large

    Surface(
        shape = forma,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .entradaTema(indice)
            .rebote(interaccion)
            .graphicsLayer { alpha = if (habilitada) 1f else 0.5f }
            .clip(forma)
            .clickable(
                enabled = habilitada,
                interactionSource = interaccion,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
            )
            .toqueTema(interaccion),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Espacio.md),
            horizontalArrangement = Arrangement.spacedBy(Espacio.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(Formas.campo)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icono,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(22.dp),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = titulo,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = detalle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(Modifier.width(Espacio.xs))

            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

private fun crearQrVistaPrevia(): ImageBitmap {
    val lado = 21
    val pixeles = IntArray(lado * lado) { AndroidColor.WHITE }
    fun marcarPatron(ox: Int, oy: Int) {
        for (dy in 0 until 7) {
            for (dx in 0 until 7) {
                val borde = dx == 0 || dx == 6 || dy == 0 || dy == 6
                val centro = dx in 2..4 && dy in 2..4
                if (borde || centro) {
                    pixeles[(oy + dy) * lado + (ox + dx)] = AndroidColor.BLACK
                }
            }
        }
    }
    marcarPatron(0, 0)
    marcarPatron(lado - 7, 0)
    marcarPatron(0, lado - 7)
    for (i in 8 until lado - 8) {
        if (i % 2 == 0) {
            pixeles[6 * lado + i] = AndroidColor.BLACK
            pixeles[i * lado + 6] = AndroidColor.BLACK
        }
    }
    for (y in 9 until lado step 2) {
        for (x in 9 until lado step 2) {
            if ((x + y) % 4 == 0) {
                pixeles[y * lado + x] = AndroidColor.BLACK
            }
        }
    }
    val bitmap = Bitmap.createBitmap(lado, lado, Bitmap.Config.ARGB_8888)
    bitmap.setPixels(pixeles, 0, lado, 0, 0, lado, lado)
    return bitmap.asImageBitmap()
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun VistaPreviaQrPerfilUi() {
    val qrEjemplo = remember { crearQrVistaPrevia() }
    TemaConfigurador(colorDinamico = false, visual = TemaVisual.GEMINI, oscuro = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Espacio.md),
                verticalArrangement = Arrangement.spacedBy(Espacio.lg),
            ) {
                TarjetaCompartirQr(
                    nombre = "Director + Codex + Gemini",
                    imagen = qrEjemplo,
                    demasiadoGrande = false,
                    alCompartirArchivo = {},
                    alCerrar = {},
                )
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    ContenidoHojaLeerQr(
                        leyendo = false,
                        error = "No encontramos un QR válido en esa imagen.",
                        alTomarFoto = {},
                        alElegirImagen = {},
                        alCerrar = {},
                    )
                }
            }
        }
    }
}
