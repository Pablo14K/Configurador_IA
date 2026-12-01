package ia.configurador.app.ui

import ia.configurador.app.ui.componentes.HojaLeerQr
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material.icons.outlined.QrCode2
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ia.configurador.app.datos.TemaVisual
import ia.configurador.app.estado.BibliotecaViewModel
import ia.configurador.app.estado.EstadoBiblioteca
import ia.configurador.app.ui.componentes.Espacio
import ia.configurador.app.ui.componentes.Formas
import ia.configurador.app.ui.componentes.anchoLegible
import ia.configurador.app.ui.efectos.PulsoVivo
import ia.configurador.app.ui.efectos.TextoVivo
import ia.configurador.app.ui.efectos.aparecer
import ia.configurador.app.ui.efectos.rebote
import ia.configurador.app.ui.tema.LocalEstiloVisual
import ia.configurador.app.ui.tema.TemaConfigurador
import ia.configurador.motor.importacion.ResultadoImportacion
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val DURACION_ILUSTRACION_MS = 4800

@Composable
fun PantallaInicio(viewModel: BibliotecaViewModel, acciones: AccionesBiblioteca, onPlantillas: () -> Unit) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val resolver = LocalContext.current.contentResolver
    val selector = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importar(resolver, uri)
    }
    LaunchedEffect(estado.importado) {
        estado.importado?.let {
            viewModel.consumirImportado()
            acciones.abrir(it)
        }
    }
    var leyendoQr by rememberSaveable { mutableStateOf(false) }
    val carpetaFotos = File(LocalContext.current.cacheDir, "qr")
    val lector = rememberLectorQr(
        alLeer = { uri ->
            viewModel.importarDesdeQr(resolver, uri) { carpetaFotos.listFiles().orEmpty().forEach { it.delete() } }
        },
        alFallar = viewModel::informarErrorQr,
    )
    // Leído el QR, la hoja se cierra y queda el diálogo con lo que cambiará al importar.
    LaunchedEffect(estado.problemasImportacion) {
        if (estado.problemasImportacion.isNotEmpty()) leyendoQr = false
    }
    ContenidoInicio(
        estado, acciones, onPlantillas,
        onImportar = { selector.launch(arrayOf("*/*")) },
        onCerrarProblemas = viewModel::cerrarProblemasImportacion,
        onImportarCompatible = viewModel::importarCompatible,
        titulosSeccion = viewModel.catalogo.secciones.associate { it.id to it.titulo },
        onImportarQr = { viewModel.cerrarErrorQr(); leyendoQr = true },
    )
    if (leyendoQr) {
        HojaLeerQr(
            leyendo = estado.importando,
            error = estado.errorQr,
            alTomarFoto = { viewModel.cerrarErrorQr(); lector.tomarFoto() },
            alElegirImagen = { viewModel.cerrarErrorQr(); lector.elegirImagen() },
            alCerrar = { leyendoQr = false; viewModel.cerrarErrorQr() },
        )
    }
}

@Composable
fun ContenidoInicio(
    estado: EstadoBiblioteca,
    acciones: AccionesBiblioteca,
    onPlantillas: () -> Unit,
    onImportar: () -> Unit,
    onCerrarProblemas: () -> Unit = {},
    onImportarCompatible: () -> Unit = {},
    titulosSeccion: Map<String, String> = emptyMap(),
    onImportarQr: () -> Unit = {},
) {
    val interaccionNueva = remember { MutableInteractionSource() }
    val interaccionPlantillas = remember { MutableInteractionSource() }
    val interaccionImportar = remember { MutableInteractionSource() }

    LazyColumn(
        // En tablet u horizontal, el contenido queda centrado con un ancho cómodo de leer.
        modifier = Modifier.fillMaxSize().anchoLegible(),
        contentPadding = PaddingValues(Espacio.md),
        verticalArrangement = Arrangement.spacedBy(Espacio.md),
    ) {
        item {
            EncabezadoInicio()
        }
        item {
            PulsoVivo(modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = acciones.nuevo,
                    interactionSource = interaccionNueva,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Espacio.xxl)
                        .rebote(interaccionNueva),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(Espacio.sm))
                    Text("Nueva configuración")
                }
            }
        }
        item {
            OutlinedButton(
                onClick = onPlantillas,
                interactionSource = interaccionPlantillas,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Espacio.toqueMinimo)
                    .aparecer(1)
                    .rebote(interaccionPlantillas),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Dashboard,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(Espacio.sm))
                Text("Empezar desde una plantilla")
            }
        }
        item {
            TextButton(
                onClick = onImportar,
                enabled = !estado.importando && !estado.exportandoCopia,
                interactionSource = interaccionImportar,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Espacio.toqueMinimo)
                    .aparecer(2)
                    .rebote(interaccionImportar),
            ) {
                Icon(
                    imageVector = Icons.Outlined.UploadFile,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(Espacio.sm))
                Text(if (estado.importando) "Importando…" else "Importar")
            }
        }
        item {
            TextButton(
                onClick = onImportarQr,
                enabled = !estado.importando && !estado.exportandoCopia,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Espacio.toqueMinimo)
                    .aparecer(2),
            ) {
                Icon(
                    imageVector = Icons.Outlined.QrCode2,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(Espacio.sm))
                Text("Importar desde un QR")
            }
        }
        if (estado.perfiles.isNotEmpty()) {
            item {
                Text(
                    text = "Últimas configuraciones",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.aparecer(3),
                )
            }
            itemsIndexed(estado.perfiles.take(3), key = { _, resumen -> resumen.perfil.id }) { indice, resumen ->
                Box(modifier = Modifier.aparecer(indice + 4)) {
                    TarjetaEnBiblioteca(resumen, acciones)
                }
            }
        }
    }
    if (estado.problemasImportacion.isNotEmpty()) {
        val puedeImportar = estado.puedeImportarCompatible
        AlertDialog(
            onDismissRequest = onCerrarProblemas,
            title = { Text(if (puedeImportar) "Revisa qué cambiará al importar" else "No se pudo importar el perfil") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Espacio.sm)) {
                    estado.problemasImportacion.forEach { problema ->
                        Text(if (puedeImportar) "• $problema" else problema)
                    }
                }
            },
            confirmButton = {
                if (puedeImportar) TextButton(onClick = onImportarCompatible) { Text("Importar igual") }
                else TextButton(onClick = onCerrarProblemas) { Text("Cerrar") }
            },
            dismissButton = {
                if (puedeImportar) TextButton(onClick = onCerrarProblemas) { Text("Cancelar") }
            },
        )
    }
    estado.guiaPendiente?.let {
        ResumenGuiaImportada(it, titulosSeccion, estado.importando, onCerrarProblemas, onImportarCompatible)
    }
}

@Composable
private fun EncabezadoInicio() {
    val acentos = acentosInicio()
    val coloresBorde = remember(acentos) { acentos.map { it.copy(alpha = 0.36f) } }

    Surface(
        shape = Formas.tarjetaGrande,
        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.90f),
        border = BorderStroke(1.dp, Brush.linearGradient(coloresBorde)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Espacio.md),
            verticalArrangement = Arrangement.spacedBy(Espacio.sm),
        ) {
            IlustracionEnsamblajeZip(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(118.dp),
            )

            TextoVivo(
                texto = "Configurador IA",
                estilo = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
            )

            Text(
                text = "Crea la guía de trabajo de tu IA y expórtala en un .zip listo para instalar.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Espacio.xs),
                verticalArrangement = Arrangement.spacedBy(Espacio.xs),
            ) {
                EtiquetaPasoHero("1. Elige IA", acentos[0])
                EtiquetaPasoHero("2. Combina reglas", acentos[1 % acentos.size])
                EtiquetaPasoHero("3. Empaqueta .zip", acentos.last())
            }
        }
    }
}

@Composable
private fun EtiquetaPasoHero(texto: String, acento: Color) {
    Surface(
        shape = Formas.pildora,
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, acento.copy(alpha = 0.35f)),
    ) {
        Text(
            text = texto,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = Espacio.sm, vertical = Espacio.xs),
        )
    }
}

@Composable
private fun IlustracionEnsamblajeZip(modifier: Modifier = Modifier) {
    val estilo = LocalEstiloVisual.current
    val acentos = acentosInicio()
    val esquema = MaterialTheme.colorScheme
    val enInspeccion = LocalInspectionMode.current

    val faseEstado = if (estilo.animaciones && !enInspeccion) {
        val transicion = rememberInfiniteTransition(label = "IlustracionInicio")
        transicion.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = DURACION_ILUSTRACION_MS, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "FaseEnsamblajeZip",
        )
    } else {
        remember { mutableFloatStateOf(0.36f) }
    }

    val medidor = rememberTextMeasurer()
    val familia = if (estilo.visual == TemaVisual.CODEX) FontFamily.Monospace else FontFamily.Default
    val etiquetaZip = remember(medidor, familia) {
        medidor.measure(
            text = "ZIP",
            style = TextStyle(
                fontFamily = familia,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
            ),
        )
    }

    Surface(
        shape = Formas.tarjeta,
        color = esquema.surfaceContainerLowest.copy(alpha = if (estilo.oscuro) 0.56f else 0.72f),
        border = BorderStroke(1.dp, esquema.outlineVariant.copy(alpha = 0.45f)),
        modifier = modifier.semantics {
            contentDescription = "Ilustración: piezas de reglas que encajan y se empaquetan en un archivo zip"
        },
    ) {
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val c0 = acentos[0]
                    val c1 = acentos[1 % acentos.size]
                    val c2 = acentos[2 % acentos.size]

                    val haloFondo = Brush.radialGradient(
                        colors = listOf(
                            c0.copy(alpha = if (estilo.oscuro) 0.22f else 0.14f),
                            c1.copy(alpha = if (estilo.oscuro) 0.12f else 0.08f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.72f, size.height * 0.54f),
                        radius = size.minDimension * 0.92f,
                    )

                    val efectoGuia = PathEffect.dashPathEffect(
                        floatArrayOf(5.dp.toPx(), 5.dp.toPx()),
                        0f,
                    )
                    val trazoGuia = Stroke(
                        width = 1.4.dp.toPx(),
                        cap = StrokeCap.Round,
                        pathEffect = efectoGuia,
                    )
                    val rutaGuia = Path().apply {
                        moveTo(size.width * 0.44f, size.height * 0.52f)
                        cubicTo(
                            size.width * 0.53f,
                            size.height * 0.34f,
                            size.width * 0.59f,
                            size.height * 0.34f,
                            size.width * 0.67f,
                            size.height * 0.50f,
                        )
                    }

                    val radioPieza = if (estilo.visual == TemaVisual.CODEX) 4.dp.toPx() else 8.dp.toPx()
                    val radioCaja = if (estilo.visual == TemaVisual.CODEX) 6.dp.toPx() else 12.dp.toPx()
                    val trazoPieza = Stroke(width = 1.6.dp.toPx())
                    val trazoCaja = Stroke(
                        width = 2.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    )
                    val trazoCremallera = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                    val pincelAcentos = Brush.linearGradient(colors = acentos)

                    onDrawBehind {
                        val t = faseEstado.value
                        drawRect(brush = haloFondo)

                        // Decoración sutil del modo (sin marcas)
                        when (estilo.visual) {
                            TemaVisual.CODEX -> {
                                val margen = 10.dp.toPx()
                                val brazo = 7.dp.toPx()
                                val colorMarca = c0.copy(alpha = 0.45f)
                                drawLine(colorMarca, Offset(margen, margen), Offset(margen + brazo, margen), 1.4.dp.toPx(), StrokeCap.Round)
                                drawLine(colorMarca, Offset(margen, margen), Offset(margen, margen + brazo), 1.4.dp.toPx(), StrokeCap.Round)
                                drawLine(colorMarca, Offset(size.width - margen, size.height - margen), Offset(size.width - margen - brazo, size.height - margen), 1.4.dp.toPx(), StrokeCap.Round)
                                drawLine(colorMarca, Offset(size.width - margen, size.height - margen), Offset(size.width - margen, size.height - margen - brazo), 1.4.dp.toPx(), StrokeCap.Round)
                            }
                            TemaVisual.GEMINI -> {
                                val pulso = 0.5f + 0.5f * sin(t * 2f * PI.toFloat())
                                dibujarEstrellaRecta(
                                    centro = Offset(size.width * 0.55f, size.height * 0.22f),
                                    brazo = (4.5f + 2f * pulso).dp.toPx(),
                                    color = c1.copy(alpha = 0.55f + 0.35f * pulso),
                                )
                                dibujarEstrellaRecta(
                                    centro = Offset(size.width * 0.90f, size.height * 0.26f),
                                    brazo = (3.5f + 1.5f * (1f - pulso)).dp.toPx(),
                                    color = c2.copy(alpha = 0.45f + 0.35f * (1f - pulso)),
                                )
                            }
                            TemaVisual.CLAUDE -> {
                                val pulso = 0.5f + 0.5f * sin(t * 2f * PI.toFloat())
                                drawCircle(
                                    color = c1.copy(alpha = 0.09f + 0.05f * pulso),
                                    radius = size.minDimension * (0.36f + 0.04f * pulso),
                                    center = Offset(size.width * 0.24f, size.height * 0.52f),
                                )
                            }
                            TemaVisual.NORMAL -> Unit
                        }

                        // Trayectoria punteada de ensamblaje hacia el .zip
                        drawPath(
                            path = rutaGuia,
                            color = esquema.outline.copy(alpha = 0.40f),
                            style = trazoGuia,
                        )

                        // Fases: 0..0.38 encaje de piezas, 0.38..0.64 entrada al .zip, 0.64..0.84 cierre/sellado, 0.84..1 reinicio
                        val encaje = suavizar(0.06f, 0.36f, t)
                        val empaque = suavizar(0.38f, 0.64f, t)
                        val cierre = suavizar(0.60f, 0.78f, t)
                        val sello = suavizar(0.74f, 0.86f, t) * (1f - suavizar(0.88f, 0.99f, t))
                        val reaparicion = suavizar(0.86f, 1.0f, t)

                        val alfaPiezas = if (t < 0.64f) {
                            (1f - suavizar(0.54f, 0.64f, t))
                        } else {
                            reaparicion
                        }

                        val centroCaja = Offset(size.width * 0.76f, size.height * 0.56f)
                        val anchoCaja = 56.dp.toPx()
                        val altoCaja = 52.dp.toPx()

                        // Tres piezas modulares que encajan entre sí y entran en el paquete
                        val anchoPieza = mezclar(48.dp.toPx(), 32.dp.toPx(), empaque)
                        val altoPieza = mezclar(18.dp.toPx(), 12.dp.toPx(), empaque)
                        val coloresPieza = listOf(c0, c1, c2)

                        if (alfaPiezas > 0.02f) {
                            for (i in 0 until 3) {
                                val origenX = size.width * (0.14f + i * 0.055f)
                                val origenY = size.height * (0.24f + i * 0.27f)
                                val encajadoX = size.width * 0.36f
                                val encajadoY = size.height * 0.50f + (i - 1) * (altoPieza + 3.dp.toPx())

                                val xBase = mezclar(origenX, encajadoX, encaje)
                                val yBase = mezclar(origenY, encajadoY, encaje)

                                val xFinal = if (t >= 0.86f) origenX else mezclar(xBase, centroCaja.x, empaque)
                                val yFinal = if (t >= 0.86f) origenY else mezclar(yBase, centroCaja.y - 4.dp.toPx(), empaque)

                                val angulo = if (t >= 0.86f) {
                                    (i - 1) * -4f
                                } else {
                                    (1f - encaje) * ((i - 1) * -4f)
                                }
                                val color = coloresPieza[i % coloresPieza.size]
                                val topLeft = Offset(xFinal - anchoPieza / 2f, yFinal - altoPieza / 2f)

                                rotate(degrees = angulo, pivot = Offset(xFinal, yFinal)) {
                                    drawRoundRect(
                                        color = esquema.surfaceContainerHigh.copy(alpha = alfaPiezas * 0.94f),
                                        topLeft = topLeft,
                                        size = Size(anchoPieza, altoPieza),
                                        cornerRadius = CornerRadius(radioPieza, radioPieza),
                                    )
                                    drawRoundRect(
                                        color = color.copy(alpha = alfaPiezas * 0.22f),
                                        topLeft = topLeft,
                                        size = Size(anchoPieza, altoPieza),
                                        cornerRadius = CornerRadius(radioPieza, radioPieza),
                                    )
                                    drawRoundRect(
                                        color = color.copy(alpha = alfaPiezas * 0.90f),
                                        topLeft = topLeft,
                                        size = Size(anchoPieza, altoPieza),
                                        cornerRadius = CornerRadius(radioPieza, radioPieza),
                                        style = trazoPieza,
                                    )
                                    // Muesca de encaje lateral y línea de regla interior
                                    drawCircle(
                                        color = color.copy(alpha = alfaPiezas * 0.95f),
                                        radius = 2.6.dp.toPx(),
                                        center = Offset(topLeft.x + 8.dp.toPx(), yFinal),
                                    )
                                    drawLine(
                                        color = color.copy(alpha = alfaPiezas * 0.72f),
                                        start = Offset(topLeft.x + 14.dp.toPx(), yFinal),
                                        end = Offset(topLeft.x + anchoPieza - 7.dp.toPx(), yFinal),
                                        strokeWidth = 2.dp.toPx(),
                                        cap = StrokeCap.Round,
                                    )
                                }
                            }
                        }

                        // Contenedor .zip
                        val reboteCierre = 1f + 0.06f * sin(sello * PI.toFloat())
                        val anchoActualCaja = anchoCaja * reboteCierre
                        val altoActualCaja = altoCaja * reboteCierre
                        val cajaTopLeft = Offset(
                            centroCaja.x - anchoActualCaja / 2f,
                            centroCaja.y - altoActualCaja / 2f,
                        )

                        // Solapas superiores abiertas mientras recibe piezas; cerradas al sellar
                        val aperturaSolapa = (1f - cierre + reaparicion).coerceIn(0f, 1f)
                        if (aperturaSolapa > 0.05f) {
                            val desplazamientoSolapa = 11.dp.toPx() * aperturaSolapa
                            val altoSolapa = 10.dp.toPx() * aperturaSolapa
                            drawLine(
                                color = c0.copy(alpha = 0.75f * aperturaSolapa),
                                start = Offset(cajaTopLeft.x + 2.dp.toPx(), cajaTopLeft.y),
                                end = Offset(cajaTopLeft.x - desplazamientoSolapa * 0.45f, cajaTopLeft.y - altoSolapa),
                                strokeWidth = trazoCaja.width,
                                cap = StrokeCap.Round,
                            )
                            drawLine(
                                color = c1.copy(alpha = 0.75f * aperturaSolapa),
                                start = Offset(cajaTopLeft.x + anchoActualCaja - 2.dp.toPx(), cajaTopLeft.y),
                                end = Offset(cajaTopLeft.x + anchoActualCaja + desplazamientoSolapa * 0.45f, cajaTopLeft.y - altoSolapa),
                                strokeWidth = trazoCaja.width,
                                cap = StrokeCap.Round,
                            )
                        }

                        drawRoundRect(
                            color = esquema.surfaceContainerHigh.copy(alpha = 0.95f),
                            topLeft = cajaTopLeft,
                            size = Size(anchoActualCaja, altoActualCaja),
                            cornerRadius = CornerRadius(radioCaja, radioCaja),
                        )
                        drawRoundRect(
                            color = c0.copy(alpha = 0.14f + 0.12f * sello),
                            topLeft = cajaTopLeft,
                            size = Size(anchoActualCaja, altoActualCaja),
                            cornerRadius = CornerRadius(radioCaja, radioCaja),
                        )
                        drawRoundRect(
                            brush = pincelAcentos,
                            topLeft = cajaTopLeft,
                            size = Size(anchoActualCaja, altoActualCaja),
                            cornerRadius = CornerRadius(radioCaja, radioCaja),
                            style = trazoCaja,
                        )

                        // Cremallera central
                        val xCremallera = centroCaja.x
                        val ySupCremallera = cajaTopLeft.y + 6.dp.toPx()
                        val yInfCremallera = cajaTopLeft.y + altoActualCaja - 18.dp.toPx()
                        val dientes = 4
                        for (d in 0 until dientes) {
                            val yDiente = mezclar(ySupCremallera, yInfCremallera, d / (dientes - 1f).coerceAtLeast(1f))
                            val lado = if (d % 2 == 0) -3.5.dp.toPx() else 0.5.dp.toPx()
                            drawLine(
                                color = c1.copy(alpha = 0.80f),
                                start = Offset(xCremallera + lado, yDiente),
                                end = Offset(xCremallera + lado + 3.dp.toPx(), yDiente),
                                strokeWidth = trazoCremallera.width,
                                cap = StrokeCap.Round,
                            )
                        }

                        // Etiqueta "ZIP" dentro del paquete
                        val anchoEtiqueta = etiquetaZip.size.width + 10.dp.toPx()
                        val altoEtiqueta = etiquetaZip.size.height + 4.dp.toPx()
                        val posEtiqueta = Offset(
                            centroCaja.x - anchoEtiqueta / 2f,
                            cajaTopLeft.y + altoActualCaja - altoEtiqueta - 5.dp.toPx(),
                        )
                        drawRoundRect(
                            color = esquema.primaryContainer,
                            topLeft = posEtiqueta,
                            size = Size(anchoEtiqueta, altoEtiqueta),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                        )
                        drawText(
                            textLayoutResult = etiquetaZip,
                            color = esquema.onPrimaryContainer,
                            topLeft = Offset(
                                centroCaja.x - etiquetaZip.size.width / 2f,
                                posEtiqueta.y + 2.dp.toPx(),
                            ),
                        )

                        // Destello de sellado al completar el empaque
                        if (sello > 0.04f) {
                            drawCircle(
                                color = c2.copy(alpha = sello * 0.35f),
                                radius = anchoCaja * (0.62f + 0.18f * (1f - sello)),
                                center = centroCaja,
                                style = Stroke(width = 1.6.dp.toPx()),
                            )
                            dibujarEstrellaRecta(
                                centro = Offset(cajaTopLeft.x + anchoActualCaja + 6.dp.toPx(), cajaTopLeft.y + 6.dp.toPx()),
                                brazo = (5f * sello).dp.toPx(),
                                color = c2.copy(alpha = sello),
                            )
                        }
                    }
                },
        )
    }
}

private fun DrawScope.dibujarEstrellaRecta(
    centro: Offset,
    brazo: Float,
    color: Color,
) {
    if (brazo <= 0.5f) return
    val grosor = (brazo * 0.28f).coerceAtLeast(1.2f)
    drawLine(
        color = color,
        start = Offset(centro.x, centro.y - brazo),
        end = Offset(centro.x, centro.y + brazo),
        strokeWidth = grosor,
        cap = StrokeCap.Round,
    )
    drawLine(
        color = color,
        start = Offset(centro.x - brazo, centro.y),
        end = Offset(centro.x + brazo, centro.y),
        strokeWidth = grosor,
        cap = StrokeCap.Round,
    )
}

private fun suavizar(inicio: Float, fin: Float, t: Float): Float {
    if (fin <= inicio) return if (t >= fin) 1f else 0f
    val x = ((t - inicio) / (fin - inicio)).coerceIn(0f, 1f)
    return x * x * (3f - 2f * x)
}

private fun mezclar(a: Float, b: Float, f: Float): Float = a + (b - a) * f

@Composable
private fun acentosInicio(): List<Color> {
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
private fun ResumenGuiaImportada(
    resultado: ResultadoImportacion,
    titulos: Map<String, String>,
    importando: Boolean,
    onCancelar: () -> Unit,
    onConfirmar: () -> Unit,
) {
    val resumen = resultado.resumen
    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text("Revisa la guía importada") },
        text = {
            LazyColumn(Modifier.heightIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(Espacio.sm)) {
                item {
                    Text(resultado.perfil.nombre, style = MaterialTheme.typography.titleSmall)
                    Text("Reglas para guardar · ${resumen.reglasPorSeccion.values.sum()}")
                }
                items(resumen.reglasPorSeccion.entries.toList(), key = { it.key }) { (id, cantidad) ->
                    Text("${titulos[id] ?: id} · $cantidad")
                }
                item {
                    Text("Delegación · ${resumen.filasDelegacion} filas", style = MaterialTheme.typography.titleSmall)
                }
                items(resultado.perfil.delegacion) { fila ->
                    Column {
                        Text(fila.situacion, style = MaterialTheme.typography.titleSmall)
                        val detalle = listOf(fila.quien, fila.modelo, fila.razonamiento).filter(String::isNotBlank)
                        if (detalle.isNotEmpty()) Text(detalle.joinToString(" · "))
                        if (fila.nota.isNotBlank()) Text(fila.nota)
                    }
                }
                if (resumen.omisiones.isNotEmpty()) {
                    item { Text("Qué quedó fuera", style = MaterialTheme.typography.titleSmall) }
                    items(resumen.omisiones) { aviso -> Text("${aviso.mensaje} ${aviso.comoSeArregla}") }
                }
            }
        },
        confirmButton = { TextButton(onClick = onConfirmar, enabled = !importando) { Text("Guardar y abrir") } },
        dismissButton = { TextButton(onClick = onCancelar) { Text("Cancelar") } },
    )
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun VistaPreviaInicio() {
    TemaConfigurador(colorDinamico = false, visual = TemaVisual.GEMINI, oscuro = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            ContenidoInicio(
                estado = EstadoBiblioteca(cargando = false),
                acciones = AccionesBiblioteca(),
                onPlantillas = {},
                onImportar = {},
            )
        }
    }
}
