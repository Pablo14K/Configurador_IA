package ia.configurador.app.ui.componentes

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ia.configurador.app.ui.tema.TemaConfigurador
import kotlinx.coroutines.launch

private const val TOTAL_PAGINAS = 3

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
        descripcion = "Elige tu agente principal y su formato.",
        icono = Icons.Outlined.SmartToy,
    ),
    PasoResumen(
        titulo = "Objetivo",
        descripcion = "Marca tu meta: ahorro, precisión o rapidez.",
        icono = Icons.Outlined.TrackChanges,
    ),
    PasoResumen(
        titulo = "Módulos",
        descripcion = "Activa y combina reglas de trabajo.",
        icono = Icons.Outlined.Tune,
    ),
    PasoResumen(
        titulo = "Herramientas",
        descripcion = "Agrega Codex, Gemini u otras CLI.",
        icono = Icons.Outlined.Extension,
    ),
    PasoResumen(
        titulo = "Vista previa",
        descripcion = "Revisa cada archivo antes de salir.",
        icono = Icons.Outlined.Visibility,
    ),
    PasoResumen(
        titulo = "Exportar",
        descripcion = "Guarda o comparte el .zip listo.",
        icono = Icons.Outlined.Download,
    ),
)

private val PUNTOS_PRIVACIDAD = listOf(
    PuntoPrivacidad(
        titulo = "Sin Internet",
        prefijo = "La app no usa Internet ni envía nada fuera.",
        icono = Icons.Outlined.WifiOff,
    ),
    PuntoPrivacidad(
        titulo = "Solo en tu teléfono",
        prefijo = "Lo que escribes queda guardado en tu dispositivo.",
        icono = Icons.Outlined.Smartphone,
    ),
    PuntoPrivacidad(
        titulo = "Sin credenciales en el .zip",
        prefijo = "Ninguna clave viaja en los archivos que exportas.",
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
 * Pantalla de bienvenida mostrada la primera vez que se abre la app.
 * Presenta qué hace Configurador IA, sus seis pasos y sus garantías de privacidad.
 */
@Composable
fun Bienvenida(
    onTerminar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val estadoPager = rememberPagerState(pageCount = { TOTAL_PAGINAS })
    val alcance = rememberCoroutineScope()
    val esUltimaPagina = estadoPager.currentPage == TOTAL_PAGINAS - 1

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            BarraSuperiorBienvenida(
                mostrarSaltar = !esUltimaPagina,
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
                    else -> PaginaPrivacidad()
                }
            }

            PieBienvenida(
                paginaActual = estadoPager.currentPage,
                totalPaginas = TOTAL_PAGINAS,
                esUltimaPagina = esUltimaPagina,
                onSiguiente = {
                    if (esUltimaPagina) {
                        onTerminar()
                    } else {
                        val siguiente = (estadoPager.currentPage + 1).coerceAtMost(TOTAL_PAGINAS - 1)
                        alcance.launch {
                            estadoPager.animateScrollToPage(
                                page = siguiente,
                                animationSpec = tween(durationMillis = 220),
                            )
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
    onSaltar: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Espacio.md, vertical = Espacio.xs)
            .heightIn(min = Espacio.toqueMinimo),
        contentAlignment = Alignment.CenterEnd,
    ) {
        AnimatedVisibility(
            visible = mostrarSaltar,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(150)),
        ) {
            TextButton(
                onClick = onSaltar,
                modifier = Modifier
                    .heightIn(min = Espacio.toqueMinimo)
                    .widthIn(min = Espacio.toqueMinimo),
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
    onSiguiente: () -> Unit,
) {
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
        )

        Button(
            onClick = onSiguiente,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = Espacio.toqueMinimo),
        ) {
            AnimatedContent(
                targetState = esUltimaPagina,
                transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(120)) },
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

@Composable
private fun IndicadorPaginas(
    paginaActual: Int,
    totalPaginas: Int,
    modifier: Modifier = Modifier,
) {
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
                targetValue = if (activo) 24.dp else 8.dp,
                animationSpec = tween(durationMillis = 180),
                label = "AnchoPuntoPagina",
            )
            val color by animateColorAsState(
                targetValue = if (activo) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                },
                animationSpec = tween(durationMillis = 180),
                label = "ColorPuntoPagina",
            )
            Box(
                modifier = Modifier
                    .height(8.dp)
                    .width(ancho)
                    .clip(Formas.pildora)
                    .background(color),
            )
        }
    }
}

@Composable
private fun ContenedorPagina(
    etiqueta: String,
    titulo: String,
    ilustracion: @Composable () -> Unit,
    contenido: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Espacio.md, vertical = Espacio.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Espacio.md, Alignment.CenterVertically),
    ) {
        ilustracion()

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Espacio.sm),
        ) {
            Surface(
                shape = Formas.pildora,
                color = MaterialTheme.colorScheme.secondaryContainer,
            ) {
                Text(
                    text = etiqueta,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(
                        horizontal = Espacio.md,
                        vertical = Espacio.xs,
                    ),
                )
            }

            Text(
                text = titulo,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
        }

        contenido()
    }
}

@Composable
private fun IlustracionBienvenida(
    iconoPrincipal: ImageVector,
    iconoSuperiorIzq: ImageVector,
    iconoInferiorDer: ImageVector,
    descripcion: String,
    colorFondoPrincipal: Color = MaterialTheme.colorScheme.primaryContainer,
    colorIconoPrincipal: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    compacta: Boolean = false,
) {
    val anchoTotal = if (compacta) 156.dp else 180.dp
    val altoTotal = if (compacta) 84.dp else 112.dp
    val anchoFondo = if (compacta) 136.dp else 156.dp
    val altoFondo = if (compacta) 58.dp else 76.dp
    val tamanoCentro = if (compacta) 58.dp else 76.dp
    val tamanoIconoCentro = if (compacta) 28.dp else 38.dp
    val tamanoSatelite = if (compacta) 34.dp else 42.dp
    val tamanoIconoSatelite = if (compacta) 18.dp else 20.dp
    val desplazamientoX = if (compacta) 10.dp else 12.dp
    val desplazamientoY = if (compacta) 2.dp else 4.dp

    Box(
        modifier = Modifier
            .width(anchoTotal)
            .height(altoTotal)
            .semantics(mergeDescendants = true) {
                contentDescription = descripcion
            },
    ) {
        Surface(
            modifier = Modifier
                .align(Alignment.Center)
                .width(anchoFondo)
                .height(altoFondo),
            shape = Formas.pildora,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {}

        Surface(
            modifier = Modifier
                .align(Alignment.Center)
                .size(tamanoCentro),
            shape = Formas.tarjetaGrande,
            color = colorFondoPrincipal,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = iconoPrincipal,
                    contentDescription = null,
                    tint = colorIconoPrincipal,
                    modifier = Modifier.size(tamanoIconoCentro),
                )
            }
        }

        Surface(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = desplazamientoX, y = desplazamientoY)
                .size(tamanoSatelite),
            shape = Formas.campo,
            color = MaterialTheme.colorScheme.secondaryContainer,
            border = BorderStroke(2.dp, MaterialTheme.colorScheme.background),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = iconoSuperiorIzq,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(tamanoIconoSatelite),
                )
            }
        }

        Surface(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = -desplazamientoX, y = -desplazamientoY)
                .size(tamanoSatelite),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.tertiaryContainer,
            border = BorderStroke(2.dp, MaterialTheme.colorScheme.background),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = iconoInferiorDer,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.size(tamanoIconoSatelite),
                )
            }
        }
    }
}

@Composable
private fun PaginaQueEs() {
    ContenedorPagina(
        etiqueta = "Qué es",
        titulo = "Arma cómo trabaja tu IA",
        ilustracion = {
            IlustracionBienvenida(
                iconoPrincipal = Icons.Outlined.AutoAwesome,
                iconoSuperiorIzq = Icons.Outlined.Tune,
                iconoInferiorDer = Icons.Outlined.Archive,
                descripcion = "Ilustración: combinas opciones para armar la guía de tu IA y exportarla en un archivo zip",
            )
        },
    ) {
        Text(
            text = "Elige opciones, combínalas y llévate un .zip listo para instalar en Claude Code, Codex, Gemini, Cursor y más.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = Espacio.sm),
        )
    }
}

@Composable
private fun PaginaComoFunciona() {
    ContenedorPagina(
        etiqueta = "Cómo funciona",
        titulo = "Seis pasos claros",
        ilustracion = {
            IlustracionBienvenida(
                iconoPrincipal = Icons.Outlined.SmartToy,
                iconoSuperiorIzq = Icons.Outlined.Dashboard,
                iconoInferiorDer = Icons.Outlined.Extension,
                descripcion = "Ilustración: asistente paso a paso con IA, módulos y herramientas",
                compacta = true,
            )
        },
    ) {
        Surface(
            shape = Formas.tarjetaDestacada,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Espacio.md, vertical = Espacio.sm),
                verticalArrangement = Arrangement.spacedBy(Espacio.sm),
            ) {
                PASOS_RESUMEN.forEachIndexed { indice, paso ->
                    FilaPasoBienvenida(
                        numero = indice + 1,
                        paso = paso,
                    )
                    if (indice < PASOS_RESUMEN.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }

        Surface(
            shape = Formas.campo,
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.fillMaxWidth(),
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
                    text = "Lo técnico queda aparte en desplegables «Opciones avanzadas» para cuando lo necesites.",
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
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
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
private fun PaginaPrivacidad() {
    ContenedorPagina(
        etiqueta = "Tu privacidad",
        titulo = "Tu privacidad primero",
        ilustracion = {
            IlustracionBienvenida(
                iconoPrincipal = Icons.Outlined.Shield,
                iconoSuperiorIzq = Icons.Outlined.WifiOff,
                iconoInferiorDer = Icons.Outlined.Lock,
                descripcion = "Ilustración: privacidad sin Internet, datos guardados en el teléfono y respeto a la seguridad de la IA",
                colorFondoPrincipal = MaterialTheme.colorScheme.tertiaryContainer,
                colorIconoPrincipal = MaterialTheme.colorScheme.onTertiaryContainer,
            )
        },
    ) {
        Surface(
            shape = Formas.tarjetaDestacada,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Espacio.md, vertical = Espacio.sm),
                verticalArrangement = Arrangement.spacedBy(Espacio.sm),
            ) {
                PUNTOS_PRIVACIDAD.forEachIndexed { indice, punto ->
                    FilaPrivacidad(punto = punto)
                    if (indice < PUNTOS_PRIVACIDAD.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun FilaPrivacidad(punto: PuntoPrivacidad) {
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
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = Espacio.xs),
        horizontalArrangement = Arrangement.spacedBy(Espacio.md),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(Formas.campo)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = punto.icono,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(20.dp),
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

@Preview(showBackground = true, widthDp = 360, heightDp = 720)
@Composable
private fun VistaPreviaBienvenida() {
    TemaConfigurador(colorDinamico = false) {
        Bienvenida(onTerminar = {})
    }
}
