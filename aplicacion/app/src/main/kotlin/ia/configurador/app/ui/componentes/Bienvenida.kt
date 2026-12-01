package ia.configurador.app.ui.componentes

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ia.configurador.app.datos.TemaVisual
import ia.configurador.app.ui.efectos.FondoVivo
import ia.configurador.app.ui.efectos.PulsoVivo
import ia.configurador.app.ui.efectos.TextoVivo
import ia.configurador.app.ui.efectos.bordeVivo
import ia.configurador.app.ui.efectos.entradaTema
import ia.configurador.app.ui.efectos.rebote
import ia.configurador.app.ui.tema.LocalEstiloVisual
import ia.configurador.app.ui.tema.SelectorTemaVisual
import ia.configurador.app.ui.tema.TemaConfigurador
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.launch

private const val TOTAL_PAGINAS = 4
private const val DURACION_ILUSTRACION_MS = 4800

private data class PasoResumen(
    val titulo: String,
    val descripcion: String,
    val icono: ImageVector,
)

private data class PuntoPrivacidad(
    val titulo: String,
    val prefijo: String,
    val resaltado: String? = null,
    val sufijo: String = "",
    val icono: ImageVector,
)

private val PASOS_RESUMEN = listOf(
    PasoResumen(
        titulo = "IA",
        descripcion = "Elige tu agente y su formato.",
        icono = Icons.Outlined.SmartToy,
    ),
    PasoResumen(
        titulo = "Objetivo",
        descripcion = "Marca tu meta principal.",
        icono = Icons.Outlined.TrackChanges,
    ),
    PasoResumen(
        titulo = "Módulos",
        descripcion = "Combina reglas de trabajo.",
        icono = Icons.Outlined.Tune,
    ),
    PasoResumen(
        titulo = "Herramientas",
        descripcion = "Suma Codex, Gemini u otras CLI.",
        icono = Icons.Outlined.Extension,
    ),
    PasoResumen(
        titulo = "Vista previa",
        descripcion = "Revisa cada archivo antes.",
        icono = Icons.Outlined.Visibility,
    ),
    PasoResumen(
        titulo = "Exportar",
        descripcion = "Guarda o comparte tu .zip.",
        icono = Icons.Outlined.Download,
    ),
)

private val PUNTOS_PRIVACIDAD = listOf(
    PuntoPrivacidad(
        titulo = "Solo en tu teléfono",
        prefijo = "Lo que escribes queda guardado en el teléfono.",
        icono = Icons.Outlined.Smartphone,
    ),
    PuntoPrivacidad(
        titulo = "Internet solo cuando tú lo pides",
        prefijo = "La app sólo se conecta a Internet ",
        resaltado = "cuando tú lo pides",
        sufijo = ", para descargar skills o buscar un catálogo nuevo.",
        icono = Icons.Outlined.Wifi,
    ),
    PuntoPrivacidad(
        titulo = "Sin credenciales en el .zip",
        prefijo = "El .zip que exportas no lleva claves ni credenciales.",
        icono = Icons.Outlined.Lock,
    ),
    PuntoPrivacidad(
        titulo = "Límites claros de seguridad",
        prefijo = "Las reglas ordenan la forma de trabajo y ",
        resaltado = "no tocan la seguridad de la IA",
        sufijo = ".",
        icono = Icons.Outlined.VerifiedUser,
    ),
)

/**
 * Pantalla de bienvenida mostrada al abrir la app por primera vez (o desde Ajustes).
 * Se dibuja sobre [FondoVivo] con fondo transparente y permite probar el tema visual en vivo.
 */
@Composable
fun Bienvenida(
    temaActual: TemaVisual,
    alElegirTema: (TemaVisual) -> Unit,
    onTerminar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val estadoPager = rememberPagerState(pageCount = { TOTAL_PAGINAS })
    val alcance = rememberCoroutineScope()
    val animaciones = LocalEstiloVisual.current.animaciones
    val esUltimaPagina = estadoPager.currentPage == TOTAL_PAGINAS - 1

    Surface(
        modifier = modifier.fillMaxSize(),
        color = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            BarraSuperiorBienvenida(
                mostrarSaltar = !esUltimaPagina,
                animaciones = animaciones,
                onSaltar = onTerminar,
            )

            HorizontalPager(
                state = estadoPager,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) { pagina ->
                when (pagina) {
                    0 -> PaginaQueEs()
                    1 -> PaginaComoFunciona()
                    2 -> PaginaEligeTuEstilo(
                        temaActual = temaActual,
                        alElegirTema = alElegirTema,
                    )
                    else -> PaginaPrivacidad()
                }
            }

            PieBienvenida(
                paginaActual = estadoPager.currentPage,
                totalPaginas = TOTAL_PAGINAS,
                esUltimaPagina = esUltimaPagina,
                animaciones = animaciones,
                onSiguiente = {
                    if (esUltimaPagina) {
                        onTerminar()
                    } else {
                        val siguiente = (estadoPager.currentPage + 1).coerceAtMost(TOTAL_PAGINAS - 1)
                        alcance.launch {
                            if (animaciones) {
                                estadoPager.animateScrollToPage(
                                    page = siguiente,
                                    animationSpec = tween(durationMillis = 240),
                                )
                            } else {
                                estadoPager.scrollToPage(siguiente)
                            }
                        }
                    }
                },
            )
        }
    }
}

@Composable
private fun BarraSuperiorBienvenida(
    mostrarSaltar: Boolean,
    animaciones: Boolean,
    onSaltar: () -> Unit,
) {
    val interaccionSaltar = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Espacio.md, vertical = Espacio.xs)
            .heightIn(min = Espacio.toqueMinimo),
        contentAlignment = Alignment.CenterEnd,
    ) {
        AnimatedVisibility(
            visible = mostrarSaltar,
            enter = if (animaciones) fadeIn(tween(150)) else EnterTransition.None,
            exit = if (animaciones) fadeOut(tween(150)) else ExitTransition.None,
        ) {
            TextButton(
                onClick = onSaltar,
                interactionSource = interaccionSaltar,
                modifier = Modifier
                    .heightIn(min = Espacio.toqueMinimo)
                    .widthIn(min = Espacio.toqueMinimo)
                    .rebote(interaccionSaltar),
            ) {
                Text("Saltar")
            }
        }
    }
}

@Composable
private fun PieBienvenida(
    paginaActual: Int,
    totalPaginas: Int,
    esUltimaPagina: Boolean,
    animaciones: Boolean,
    onSiguiente: () -> Unit,
) {
    val interaccionPrincipal = remember { MutableInteractionSource() }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Espacio.md, vertical = Espacio.md),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Espacio.md),
    ) {
        IndicadorPaginas(
            paginaActual = paginaActual,
            totalPaginas = totalPaginas,
            animaciones = animaciones,
        )

        PulsoVivo(modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = onSiguiente,
                interactionSource = interaccionPrincipal,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Espacio.toqueMinimo)
                    .rebote(interaccionPrincipal),
            ) {
                AnimatedContent(
                    targetState = esUltimaPagina,
                    transitionSpec = {
                        if (animaciones) {
                            fadeIn(tween(150)) togetherWith fadeOut(tween(120))
                        } else {
                            EnterTransition.None togetherWith ExitTransition.None
                        }
                    },
                    label = "EtiquetaBotonBienvenida",
                ) { ultima ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Espacio.sm),
                    ) {
                        Text(if (ultima) "Empezar" else "Siguiente")
                        if (!ultima) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IndicadorPaginas(
    paginaActual: Int,
    totalPaginas: Int,
    animaciones: Boolean,
    modifier: Modifier = Modifier,
) {
    val acentos = acentosBienvenida()
    val pincelActivo = remember(acentos) { Brush.horizontalGradient(colors = acentos) }

    Row(
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = "Página ${paginaActual + 1} de $totalPaginas"
        },
        horizontalArrangement = Arrangement.spacedBy(Espacio.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(totalPaginas) { indice ->
            val activo = indice == paginaActual
            val ancho by animateDpAsState(
                targetValue = if (activo) 28.dp else 8.dp,
                animationSpec = if (animaciones) {
                    spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    )
                } else {
                    snap()
                },
                label = "AnchoPuntoPagina",
            )
            val colorInactivo = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)
            val baseModifier = Modifier
                .height(8.dp)
                .width(ancho)
                .clip(Formas.pildora)
            Box(
                modifier = if (activo) {
                    baseModifier.background(brush = pincelActivo)
                } else {
                    baseModifier.background(color = colorInactivo)
                },
            )
        }
    }
}

@Composable
private fun ContenedorPagina(
    etiqueta: String,
    titulo: String,
    encabezado: @Composable () -> Unit = {},
    contenido: @Composable ColumnScope.() -> Unit,
) {
    val acentos = acentosBienvenida()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Espacio.md, vertical = Espacio.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Espacio.md, Alignment.CenterVertically),
    ) {
        encabezado()

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .entradaTema(0),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Espacio.sm),
        ) {
            Surface(
                shape = Formas.pildora,
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, acentos.first().copy(alpha = 0.35f)),
            ) {
                Text(
                    text = etiqueta,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(
                        horizontal = Espacio.md,
                        vertical = Espacio.xs,
                    ),
                )
            }

            TextoVivo(
                texto = titulo,
                estilo = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                ),
                modifier = Modifier.semantics { heading() },
            )
        }

        contenido()
    }
}

@Composable
private fun PaginaQueEs() {
    ContenedorPagina(
        etiqueta = "Qué es",
        titulo = "Arma cómo trabaja tu IA",
        encabezado = {
            IlustracionPiezasEmpaquetadas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .entradaTema(0),
            )
        },
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.86f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)),
            modifier = Modifier
                .fillMaxWidth()
                .entradaTema(1),
        ) {
            Text(
                text = "Eliges opciones, las combinas y te llevas un .zip listo para Claude Code, Codex, Gemini, Cursor y más.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(Espacio.md),
            )
        }
    }
}

@Composable
private fun PaginaComoFunciona() {
    ContenedorPagina(
        etiqueta = "Cómo funciona",
        titulo = "Seis pasos claros",
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.88f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Espacio.md, vertical = Espacio.sm),
                verticalArrangement = Arrangement.spacedBy(Espacio.xs),
            ) {
                PASOS_RESUMEN.forEachIndexed { indice, paso ->
                    FilaPasoBienvenida(
                        numero = indice + 1,
                        paso = paso,
                        modifier = Modifier.entradaTema(indice + 1),
                    )
                    if (indice < PASOS_RESUMEN.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                    }
                }
            }
        }

        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.90f),
            modifier = Modifier
                .fillMaxWidth()
                .entradaTema(PASOS_RESUMEN.size + 1),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = Espacio.md, vertical = Espacio.sm),
                horizontalArrangement = Arrangement.spacedBy(Espacio.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Tune,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = "Lo técnico queda aparte en «Opciones avanzadas» para cuando lo necesites.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
        }
    }
}

@Composable
private fun FilaPasoBienvenida(
    numero: Int,
    paso: PasoResumen,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = Espacio.xs),
        horizontalArrangement = Arrangement.spacedBy(Espacio.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(Formas.chip)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = paso.icono,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(18.dp),
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "$numero. ${paso.titulo}",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = paso.descripcion,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PaginaEligeTuEstilo(
    temaActual: TemaVisual,
    alElegirTema: (TemaVisual) -> Unit,
) {
    val oscuro = LocalEstiloVisual.current.oscuro
    ContenedorPagina(
        etiqueta = "Apariencia",
        titulo = "Elige tu estilo",
        encabezado = {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .entradaTema(0)
                    .bordeVivo(forma = CircleShape, ancho = 1.8.dp, activo = true)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.90f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Palette,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(24.dp),
                )
            }
        },
    ) {
        SelectorTemaVisual(
            actual = temaActual,
            oscuro = oscuro,
            alElegir = alElegirTema,
            modifier = Modifier
                .fillMaxWidth()
                .entradaTema(1),
        )

        Text(
            text = "Puedes cambiarlo cuando quieras en Ajustes › Apariencia.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .entradaTema(2),
        )
    }
}

@Composable
private fun PaginaPrivacidad() {
    ContenedorPagina(
        etiqueta = "Tu privacidad",
        titulo = "Tu privacidad primero",
        encabezado = {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .entradaTema(0)
                    .bordeVivo(forma = CircleShape, ancho = 1.8.dp, activo = true)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.92f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Shield,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.size(28.dp),
                )
            }
        },
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.88f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Espacio.md, vertical = Espacio.sm),
                verticalArrangement = Arrangement.spacedBy(Espacio.xs),
            ) {
                PUNTOS_PRIVACIDAD.forEachIndexed { indice, punto ->
                    FilaPrivacidad(
                        punto = punto,
                        modifier = Modifier.entradaTema(indice + 1),
                    )
                    if (indice < PUNTOS_PRIVACIDAD.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                    }
                }
            }
        }
    }
}

@Composable
private fun FilaPrivacidad(
    punto: PuntoPrivacidad,
    modifier: Modifier = Modifier,
) {
    val descripcion = buildAnnotatedString {
        append(punto.prefijo)
        if (!punto.resaltado.isNullOrEmpty()) {
            withStyle(
                SpanStyle(
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                ),
            ) {
                append(punto.resaltado)
            }
        }
        append(punto.sufijo)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = Espacio.xs),
        horizontalArrangement = Arrangement.spacedBy(Espacio.md),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(Formas.campo)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = punto.icono,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(18.dp),
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = punto.titulo,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = descripcion,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun IlustracionPiezasEmpaquetadas(modifier: Modifier = Modifier) {
    val estilo = LocalEstiloVisual.current
    val acentos = acentosBienvenida()
    val esquema = MaterialTheme.colorScheme
    val enInspeccion = LocalInspectionMode.current

    val faseEstado = if (estilo.animaciones && !enInspeccion) {
        val transicion = rememberInfiniteTransition(label = "IlustracionBienvenida")
        transicion.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = DURACION_ILUSTRACION_MS, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "FasePiezasBienvenida",
        )
    } else {
        remember { mutableFloatStateOf(0.42f) }
    }

    val medidor = rememberTextMeasurer()
    val familia = if (estilo.visual == TemaVisual.CODEX) FontFamily.Monospace else FontFamily.Default
    val etiquetaZip = remember(medidor, familia) {
        medidor.measure(
            text = "ZIP",
            style = TextStyle(
                fontFamily = familia,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
            ),
        )
    }

    val coloresBorde = remember(acentos) { acentos.map { it.copy(alpha = 0.40f) } }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = esquema.surfaceContainerLowest.copy(alpha = if (estilo.oscuro) 0.62f else 0.78f),
        border = BorderStroke(1.dp, Brush.linearGradient(colors = coloresBorde)),
        modifier = modifier.semantics {
            contentDescription = "Ilustración: piezas de configuración que encajan y se empaquetan en un archivo zip"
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
                        center = Offset(size.width * 0.70f, size.height * 0.54f),
                        radius = size.minDimension * 0.90f,
                    )

                    val trazoGuia = Stroke(
                        width = 1.5.dp.toPx(),
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(
                            floatArrayOf(5.dp.toPx(), 5.dp.toPx()),
                            0f,
                        ),
                    )
                    val rutaGuia = Path().apply {
                        moveTo(size.width * 0.44f, size.height * 0.52f)
                        cubicTo(
                            size.width * 0.53f,
                            size.height * 0.34f,
                            size.width * 0.60f,
                            size.height * 0.34f,
                            size.width * 0.68f,
                            size.height * 0.50f,
                        )
                    }

                    val radioPieza = if (estilo.visual == TemaVisual.CODEX) 4.dp.toPx() else 8.dp.toPx()
                    val radioCaja = if (estilo.visual == TemaVisual.CODEX) 6.dp.toPx() else 14.dp.toPx()
                    val trazoPieza = Stroke(width = 1.6.dp.toPx())
                    val trazoCaja = Stroke(
                        width = 2.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    )
                    val pincelAcentos = Brush.linearGradient(colors = acentos)

                    onDrawBehind {
                        val t = faseEstado.value
                        drawRect(brush = haloFondo)

                        drawPath(
                            path = rutaGuia,
                            color = esquema.outline.copy(alpha = 0.42f),
                            style = trazoGuia,
                        )

                        val encaje = suavizar(0.06f, 0.36f, t)
                        val empaque = suavizar(0.38f, 0.64f, t)
                        val cierre = suavizar(0.60f, 0.78f, t)
                        val sello = suavizar(0.74f, 0.86f, t) * (1f - suavizar(0.88f, 0.99f, t))
                        val reaparicion = suavizar(0.86f, 1.0f, t)

                        val alfaPiezas = if (t < 0.64f) {
                            1f - suavizar(0.54f, 0.64f, t)
                        } else {
                            reaparicion
                        }

                        val centroCaja = Offset(size.width * 0.76f, size.height * 0.56f)
                        val anchoCaja = 60.dp.toPx()
                        val altoCaja = 56.dp.toPx()

                        val anchoPieza = mezclar(50.dp.toPx(), 34.dp.toPx(), empaque)
                        val altoPieza = mezclar(19.dp.toPx(), 13.dp.toPx(), empaque)
                        val coloresPieza = listOf(c0, c1, c2)

                        if (alfaPiezas > 0.02f) {
                            for (i in 0 until 3) {
                                val origenX = size.width * (0.14f + i * 0.05f)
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
                                    drawCircle(
                                        color = color.copy(alpha = alfaPiezas * 0.95f),
                                        radius = 2.8.dp.toPx(),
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

                        val reboteCierre = 1f + 0.06f * sin(sello * PI.toFloat())
                        val anchoActualCaja = anchoCaja * reboteCierre
                        val altoActualCaja = altoCaja * reboteCierre
                        val cajaTopLeft = Offset(
                            centroCaja.x - anchoActualCaja / 2f,
                            centroCaja.y - altoActualCaja / 2f,
                        )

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

                        val xCremallera = centroCaja.x
                        val ySup = cajaTopLeft.y + 6.dp.toPx()
                        val yInf = cajaTopLeft.y + altoActualCaja - 20.dp.toPx()
                        for (d in 0 until 4) {
                            val yDiente = mezclar(ySup, yInf, d / 3f)
                            val lado = if (d % 2 == 0) -3.5.dp.toPx() else 0.5.dp.toPx()
                            drawLine(
                                color = c1.copy(alpha = 0.80f),
                                start = Offset(xCremallera + lado, yDiente),
                                end = Offset(xCremallera + lado + 3.dp.toPx(), yDiente),
                                strokeWidth = 1.6.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                        }

                        val anchoEtiqueta = etiquetaZip.size.width + 10.dp.toPx()
                        val altoEtiqueta = etiquetaZip.size.height + 4.dp.toPx()
                        val posEtiqueta = Offset(
                            centroCaja.x - anchoEtiqueta / 2f,
                            cajaTopLeft.y + altoActualCaja - altoEtiqueta - 6.dp.toPx(),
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

                        if (sello > 0.04f) {
                            drawCircle(
                                color = c2.copy(alpha = sello * 0.36f),
                                radius = anchoCaja * (0.62f + 0.18f * (1f - sello)),
                                center = centroCaja,
                                style = Stroke(width = 1.6.dp.toPx()),
                            )
                            dibujarDestelloRecto(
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

private fun DrawScope.dibujarDestelloRecto(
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
private fun acentosBienvenida(): List<Color> {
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

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun VistaPreviaBienvenida() {
    var tema by remember { mutableStateOf(TemaVisual.GEMINI) }
    TemaConfigurador(colorDinamico = false, visual = tema, oscuro = true) {
        Box(modifier = Modifier.fillMaxSize()) {
            FondoVivo(modifier = Modifier.fillMaxSize())
            Bienvenida(
                temaActual = tema,
                alElegirTema = { tema = it },
                onTerminar = {},
            )
        }
    }
}
