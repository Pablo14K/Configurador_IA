package ia.configurador.app.ui.editor

import android.text.format.Formatter
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ia.configurador.app.datos.TemaVisual
import ia.configurador.app.estado.EstadoEditor
import ia.configurador.app.ui.componentes.BannerAviso
import ia.configurador.app.ui.componentes.Espacio
import ia.configurador.app.ui.componentes.Formas
import ia.configurador.app.ui.efectos.BarraCargaViva
import ia.configurador.app.ui.efectos.Celebracion
import ia.configurador.app.ui.efectos.PulsoVivo
import ia.configurador.app.ui.efectos.TextoVivo
import ia.configurador.app.ui.efectos.bordeVivo
import ia.configurador.app.ui.efectos.rebote
import ia.configurador.app.ui.tema.LocalEstiloVisual
import ia.configurador.motor.modelo.Perfil
import ia.configurador.motor.reglas.Gravedad
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PantallaCierre(
    estado: EstadoEditor,
    perfil: Perfil,
    acciones: AccionesEditor,
    mensajes: SnackbarHostState,
    exportando: Boolean,
    errorEscrituraZip: String?,
    guardandoParaSalir: Boolean,
    volver: () -> Unit,
) {
    val exportacion = estado.exportacion
    val archivos = exportacion?.archivos.orEmpty()
    val reglas = estado.resuelta?.secciones.orEmpty().sumOf { if (it.textoEditado == null) it.reglas.size else 1 }
    val ia = estado.catalogo.ias.find { it.destino == perfil.destinoPrincipal }?.nombre
        ?: estado.catalogo.destinos.find { it.id == perfil.destinoPrincipal }?.nombre ?: "IA no disponible"
    val contexto = LocalContext.current
    val bytes = remember(archivos) { archivos.sumOf { (it.bytes?.size ?: it.contenido.encodeToByteArray().size).toLong() } }
    val disponible = archivos.isNotEmpty() && !estado.calculando && !exportando && !guardandoParaSalir

    var disparoCelebracion by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(estado.calculando, archivos.isNotEmpty()) {
        if (!estado.calculando && archivos.isNotEmpty() && disparoCelebracion == 0) {
            disparoCelebracion = 1
        }
    }

    val interaccionDescargar = remember { MutableInteractionSource() }
    val interaccionMasTarde = remember { MutableInteractionSource() }
    val interaccionCompartir = remember { MutableInteractionSource() }
    val acentos = acentosCierre()

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onBackground,
            snackbarHost = { SnackbarHost(mensajes) },
            topBar = {
                TopAppBar(
                    title = {},
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                    navigationIcon = {
                        IconButton(onClick = volver, enabled = !guardandoParaSalir) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver a Exportar")
                        }
                    },
                )
            },
        ) { relleno ->
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(relleno)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = Espacio.md, vertical = Espacio.sm),
                verticalArrangement = Arrangement.spacedBy(Espacio.md),
            ) {
                AnimacionEmpaquetadoZip(
                    calculando = estado.calculando,
                    listo = archivos.isNotEmpty(),
                    cantidadArchivos = archivos.size,
                    acentos = acentos,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(96.dp),
                )

                TextoVivo(
                    texto = "Tu configuración está lista",
                    estilo = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                )

                Surface(
                    shape = Formas.tarjetaDestacada,
                    color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.90f),
                    border = if (disponible) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .bordeVivo(forma = Formas.tarjetaDestacada, ancho = 1.8.dp, activo = disponible),
                ) {
                    Column(
                        modifier = Modifier.padding(Espacio.md),
                        verticalArrangement = Arrangement.spacedBy(Espacio.sm),
                    ) {
                        Text(
                            text = perfil.nombre,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "IA principal · $ia",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (estado.calculando) {
                            BarraCargaViva(progreso = null, modifier = Modifier.fillMaxWidth())
                        } else {
                            val textoReglas = if (reglas == 1) "1 regla" else "$reglas reglas"
                            val textoArchivos = if (archivos.size == 1) "1 archivo" else "${archivos.size} archivos"
                            Text(
                                text = "$textoReglas · $textoArchivos",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Tamaño estimado antes de comprimir · ${Formatter.formatShortFileSize(contexto, bytes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                estado.errorGuardado?.let {
                    BannerAviso(it, textoAccion = "Reintentar", onAccion = acciones.reintentarGuardado)
                }
                val error = errorEscrituraZip ?: estado.errorCalculo ?: if (archivos.isEmpty() && !estado.calculando) {
                    exportacion?.avisos?.firstOrNull { it.gravedad == Gravedad.ERROR }?.let { "${it.mensaje} ${it.comoSeArregla}" }
                        ?: "Vuelve a Exportar e incluye al menos un archivo."
                } else null
                if (error != null) BannerAviso(error, titulo = "No se pudo preparar la descarga")

                val botonDescargar: @Composable () -> Unit = {
                    Button(
                        onClick = {
                            if (disponible) disparoCelebracion++
                            acciones.guardarZip()
                        },
                        enabled = disponible,
                        interactionSource = interaccionDescargar,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = Espacio.toqueMinimo)
                            .rebote(interaccionDescargar),
                    ) {
                        Text("Descargar .zip")
                    }
                }
                if (disponible) {
                    PulsoVivo(modifier = Modifier.fillMaxWidth()) {
                        botonDescargar()
                    }
                } else {
                    botonDescargar()
                }

                OutlinedButton(
                    onClick = acciones.hacerloMasTarde,
                    enabled = !guardandoParaSalir && !exportando,
                    interactionSource = interaccionMasTarde,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Espacio.toqueMinimo)
                        .rebote(interaccionMasTarde),
                ) {
                    Text("Hacerlo más tarde")
                }

                TextButton(
                    onClick = acciones.compartirZip,
                    enabled = disponible,
                    interactionSource = interaccionCompartir,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .heightIn(min = Espacio.toqueMinimo)
                        .rebote(interaccionCompartir),
                ) {
                    Text("Compartir")
                }
            }
        }

        Celebracion(
            disparo = disparoCelebracion,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
private fun AnimacionEmpaquetadoZip(
    calculando: Boolean,
    listo: Boolean,
    cantidadArchivos: Int,
    acentos: List<Color>,
    modifier: Modifier = Modifier,
) {
    val estilo = LocalEstiloVisual.current
    val esquema = MaterialTheme.colorScheme
    val enInspeccion = LocalInspectionMode.current

    val progresoEmpaque = remember { Animatable(if (!estilo.animaciones || enInspeccion) 1f else 0f) }
    LaunchedEffect(calculando, listo, estilo.animaciones, enInspeccion) {
        when {
            !estilo.animaciones || enInspeccion -> progresoEmpaque.snapTo(if (listo || !calculando) 1f else 0.35f)
            calculando -> progresoEmpaque.animateTo(0.28f, animationSpec = tween(360, easing = FastOutSlowInEasing))
            listo -> {
                progresoEmpaque.snapTo(0f)
                progresoEmpaque.animateTo(1f, animationSpec = tween(1050, easing = FastOutSlowInEasing))
            }
            else -> progresoEmpaque.snapTo(0.25f)
        }
    }

    val alientoEstado = if (estilo.animaciones && !enInspeccion) {
        val transicion = rememberInfiniteTransition(label = "AlientoZip")
        transicion.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "FaseAlientoZip",
        )
    } else {
        remember { mutableFloatStateOf(0.5f) }
    }

    val medidor = rememberTextMeasurer()
    val textoBadge = if (cantidadArchivos > 0) "$cantidadArchivos · ZIP" else "ZIP"
    val familia = if (estilo.visual == TemaVisual.CODEX) FontFamily.Monospace else FontFamily.Default
    val layoutBadge = remember(medidor, textoBadge, familia) {
        medidor.measure(
            text = textoBadge,
            style = TextStyle(
                fontFamily = familia,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
            ),
        )
    }

    val descripcion = if (calculando) {
        "Empaquetando tu configuración"
    } else {
        "Paquete zip listo con $cantidadArchivos archivos"
    }

    Spacer(
        modifier = modifier
            .semantics { contentDescription = descripcion }
            .drawWithCache {
                val c0 = acentos[0]
                val c1 = acentos[1 % acentos.size]
                val c2 = acentos[2 % acentos.size]
                val pincelAcentos = Brush.linearGradient(colors = acentos)
                val radioCaja = if (estilo.visual == TemaVisual.CODEX) 6.dp.toPx() else 14.dp.toPx()
                val radioHoja = if (estilo.visual == TemaVisual.CODEX) 3.dp.toPx() else 6.dp.toPx()
                val trazoCaja = Stroke(
                    width = 2.2.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                )
                val trazoCheck = Stroke(
                    width = 2.2.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                )
                val trazoDiente = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                val halo = Brush.radialGradient(
                    colors = listOf(
                        c0.copy(alpha = if (estilo.oscuro) 0.24f else 0.16f),
                        c1.copy(alpha = if (estilo.oscuro) 0.10f else 0.06f),
                        Color.Transparent,
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.54f),
                    radius = size.height * 0.85f,
                )

                onDrawBehind {
                    val p = progresoEmpaque.value
                    val aliento = 0.5f - 0.5f * cos(alientoEstado.value * 2f * PI.toFloat())
                    val centro = Offset(size.width * 0.5f, size.height * 0.56f + (if (estilo.animaciones) -2.dp.toPx() * aliento else 0f))

                    drawRect(brush = halo)

                    // Hojas de archivos entrando al paquete (p = 0..0.55)
                    val avanceHojas = (p / 0.55f).coerceIn(0f, 1f)
                    val alfaHojas = (1f - ((p - 0.42f) / 0.16f).coerceIn(0f, 1f))
                    val totalHojas = cantidadArchivos.coerceIn(2, 3)

                    if (alfaHojas > 0.02f) {
                        val anchoHoja = 24.dp.toPx()
                        val altoHoja = 28.dp.toPx()
                        for (i in 0 until totalHojas) {
                            val desplazamientoX = (i - (totalHojas - 1) / 2f) * 26.dp.toPx() * (1f - avanceHojas)
                            val yHoja = centro.y - 40.dp.toPx() * (1f - avanceHojas) - altoHoja * 0.35f
                            val xHoja = centro.x + desplazamientoX
                            val colorHoja = acentos[i % acentos.size]
                            val angulo = (i - 1) * 10f * (1f - avanceHojas)

                            rotate(degrees = angulo, pivot = Offset(xHoja, yHoja)) {
                                val topLeftHoja = Offset(xHoja - anchoHoja / 2f, yHoja - altoHoja / 2f)
                                drawRoundRect(
                                    color = esquema.surfaceContainerHigh.copy(alpha = alfaHojas * 0.95f),
                                    topLeft = topLeftHoja,
                                    size = Size(anchoHoja, altoHoja),
                                    cornerRadius = CornerRadius(radioHoja, radioHoja),
                                )
                                drawRoundRect(
                                    color = colorHoja.copy(alpha = alfaHojas),
                                    topLeft = topLeftHoja,
                                    size = Size(anchoHoja, altoHoja),
                                    cornerRadius = CornerRadius(radioHoja, radioHoja),
                                    style = Stroke(width = 1.6.dp.toPx()),
                                )
                                drawLine(
                                    color = colorHoja.copy(alpha = alfaHojas * 0.75f),
                                    start = Offset(topLeftHoja.x + 5.dp.toPx(), topLeftHoja.y + 9.dp.toPx()),
                                    end = Offset(topLeftHoja.x + anchoHoja - 5.dp.toPx(), topLeftHoja.y + 9.dp.toPx()),
                                    strokeWidth = 1.6.dp.toPx(),
                                    cap = StrokeCap.Round,
                                )
                                drawLine(
                                    color = colorHoja.copy(alpha = alfaHojas * 0.50f),
                                    start = Offset(topLeftHoja.x + 5.dp.toPx(), topLeftHoja.y + 15.dp.toPx()),
                                    end = Offset(topLeftHoja.x + anchoHoja - 8.dp.toPx(), topLeftHoja.y + 15.dp.toPx()),
                                    strokeWidth = 1.6.dp.toPx(),
                                    cap = StrokeCap.Round,
                                )
                            }
                        }
                    }

                    // Cuerpo de la caja .zip
                    val cierre = ((p - 0.50f) / 0.30f).coerceIn(0f, 1f)
                    val sello = ((p - 0.78f) / 0.22f).coerceIn(0f, 1f)
                    val pulsoCierre = 1f + 0.05f * sin(sello * PI.toFloat())
                    val anchoCaja = 76.dp.toPx() * pulsoCierre
                    val altoCaja = 54.dp.toPx() * pulsoCierre
                    val topLeftCaja = Offset(centro.x - anchoCaja / 2f, centro.y - altoCaja / 2f)

                    // Solapas superiores abiertas mientras entran las hojas
                    val apertura = 1f - cierre
                    if (apertura > 0.04f) {
                        val dx = 10.dp.toPx() * apertura
                        val dy = 11.dp.toPx() * apertura
                        drawLine(
                            color = c0.copy(alpha = 0.85f * apertura),
                            start = Offset(topLeftCaja.x + 2.dp.toPx(), topLeftCaja.y + 2.dp.toPx()),
                            end = Offset(topLeftCaja.x - dx, topLeftCaja.y - dy),
                            strokeWidth = trazoCaja.width,
                            cap = StrokeCap.Round,
                        )
                        drawLine(
                            color = c1.copy(alpha = 0.85f * apertura),
                            start = Offset(topLeftCaja.x + anchoCaja - 2.dp.toPx(), topLeftCaja.y + 2.dp.toPx()),
                            end = Offset(topLeftCaja.x + anchoCaja + dx, topLeftCaja.y - dy),
                            strokeWidth = trazoCaja.width,
                            cap = StrokeCap.Round,
                        )
                    }

                    drawRoundRect(
                        color = esquema.surfaceContainer.copy(alpha = 0.94f),
                        topLeft = topLeftCaja,
                        size = Size(anchoCaja, altoCaja),
                        cornerRadius = CornerRadius(radioCaja, radioCaja),
                    )
                    drawRoundRect(
                        color = c0.copy(alpha = 0.12f + 0.08f * aliento),
                        topLeft = topLeftCaja,
                        size = Size(anchoCaja, altoCaja),
                        cornerRadius = CornerRadius(radioCaja, radioCaja),
                    )
                    drawRoundRect(
                        brush = pincelAcentos,
                        topLeft = topLeftCaja,
                        size = Size(anchoCaja, altoCaja),
                        cornerRadius = CornerRadius(radioCaja, radioCaja),
                        style = trazoCaja,
                    )

                    // Cremallera central animada
                    val xCentro = centro.x
                    val dientes = 4
                    val yInicioCremallera = topLeftCaja.y + 6.dp.toPx()
                    val yFinCremallera = topLeftCaja.y + altoCaja - 22.dp.toPx()
                    for (d in 0 until dientes) {
                        val fr = d / (dientes - 1f)
                        val yD = yInicioCremallera + (yFinCremallera - yInicioCremallera) * fr
                        val lado = if (d % 2 == 0) -4.dp.toPx() else 0.5.dp.toPx()
                        drawLine(
                            color = c1.copy(alpha = 0.35f + 0.55f * cierre),
                            start = Offset(xCentro + lado, yD),
                            end = Offset(xCentro + lado + 3.5.dp.toPx(), yD),
                            strokeWidth = trazoDiente.width,
                            cap = StrokeCap.Round,
                        )
                    }

                    // Etiqueta inferior del paquete
                    val anchoEtiqueta = layoutBadge.size.width + 12.dp.toPx()
                    val altoEtiqueta = layoutBadge.size.height + 4.dp.toPx()
                    val topLeftEtiqueta = Offset(
                        xCentro - anchoEtiqueta / 2f,
                        topLeftCaja.y + altoCaja - altoEtiqueta - 6.dp.toPx(),
                    )
                    drawRoundRect(
                        color = esquema.primaryContainer,
                        topLeft = topLeftEtiqueta,
                        size = Size(anchoEtiqueta, altoEtiqueta),
                        cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
                    )
                    drawText(
                        textLayoutResult = layoutBadge,
                        color = esquema.onPrimaryContainer,
                        topLeft = Offset(
                            xCentro - layoutBadge.size.width / 2f,
                            topLeftEtiqueta.y + 2.dp.toPx(),
                        ),
                    )

                    // Sello de verificación en esquina superior derecha cuando termina de cerrar
                    if (sello > 0.05f) {
                        val centroSello = Offset(topLeftCaja.x + anchoCaja - 2.dp.toPx(), topLeftCaja.y + 2.dp.toPx())
                        val radioSello = 11.dp.toPx() * sello
                        drawCircle(
                            color = esquema.primary,
                            radius = radioSello,
                            center = centroSello,
                        )
                        drawCircle(
                            color = c2.copy(alpha = 0.6f * sello),
                            radius = radioSello + 2.5.dp.toPx(),
                            center = centroSello,
                            style = Stroke(width = 1.4.dp.toPx()),
                        )
                        if (sello > 0.4f) {
                            val tCheck = ((sello - 0.4f) / 0.6f).coerceIn(0f, 1f)
                            val rutaCheck = Path().apply {
                                val p1 = Offset(centroSello.x - 4.dp.toPx(), centroSello.y + 0.5.dp.toPx())
                                val p2 = Offset(centroSello.x - 1.dp.toPx(), centroSello.y + 3.5.dp.toPx())
                                val p3 = Offset(centroSello.x + 4.5.dp.toPx(), centroSello.y - 3.dp.toPx())
                                moveTo(p1.x, p1.y)
                                val primerTramo = (tCheck * 2f).coerceIn(0f, 1f)
                                lineTo(
                                    p1.x + (p2.x - p1.x) * primerTramo,
                                    p1.y + (p2.y - p1.y) * primerTramo,
                                )
                                if (tCheck > 0.5f) {
                                    val segundoTramo = ((tCheck - 0.5f) * 2f).coerceIn(0f, 1f)
                                    lineTo(
                                        p2.x + (p3.x - p2.x) * segundoTramo,
                                        p2.y + (p3.y - p2.y) * segundoTramo,
                                    )
                                }
                            }
                            drawPath(
                                path = rutaCheck,
                                color = esquema.onPrimary,
                                style = trazoCheck,
                            )
                        }
                    }
                }
            },
    )
}

@Composable
private fun acentosCierre(): List<Color> {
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
