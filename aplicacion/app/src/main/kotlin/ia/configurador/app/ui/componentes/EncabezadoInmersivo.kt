package ia.configurador.app.ui.componentes

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import ia.configurador.app.datos.TemaVisual
import ia.configurador.app.ui.efectos.FondoVivo
import ia.configurador.app.ui.tema.LocalEstiloVisual
import ia.configurador.app.ui.tema.TemaConfigurador
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

private const val DURACION_AJUSTE_MS = 180
private const val DURACION_LINEA_MS = 180
private const val ALFA_FONDO_SUPERIOR = 0.85f
private const val ALFA_FONDO_MEDIO = 0.74f
private const val ALFA_FONDO_TRANSICION = 0.36f
private const val UMBRAL_CONTENIDO_PX = 1f

/**
 * Estado del encabezado inmersivo con comportamiento «enterAlways»: se desliza hacia arriba al bajar el
 * contenido y vuelve a bajar en cuanto se sube, sin consumir el desplazamiento de la lista.
 */
@Stable
class EstadoEncabezadoInmersivo internal constructor(
    alturaInicialPx: Float,
    desplazamientoInicialPx: Float,
    contenidoInicialPx: Float,
) {
    constructor() : this(alturaInicialPx = 0f, desplazamientoInicialPx = 0f, contenidoInicialPx = 0f)

    private val _alturaPx = mutableFloatStateOf(alturaInicialPx.coerceAtLeast(0f))
    private val _desplazamientoPx = mutableFloatStateOf(
        desplazamientoInicialPx.coerceIn(-_alturaPx.floatValue, 0f),
    )
    private val _desplazamientoContenidoPx = mutableFloatStateOf(contenidoInicialPx.coerceAtLeast(0f))

    private var alcance: CoroutineScope? = null
    private var animar: Boolean = true
    private var tocoTope: Boolean = false
    private var trabajoAnimacion: Job? = null

    /** Altura medida del encabezado en píxeles (incluyendo la barra de estado). */
    val alturaPx: Float
        get() = _alturaPx.floatValue

    /** Desplazamiento vertical actual entre `0f` (visible) y `-alturaPx` (escondido). */
    val desplazamientoPx: Float
        get() = _desplazamientoPx.floatValue

    internal val hayContenidoDebajo: Boolean
        get() = _desplazamientoContenidoPx.floatValue > UMBRAL_CONTENIDO_PX

    /** Conexión de desplazamiento anidado para asignar con `Modifier.nestedScroll(estado.conexion)` al contenedor. */
    val conexion: NestedScrollConnection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            if (available.y != 0f) {
                cancelarAnimacion()
            }
            return Offset.Zero
        }

        override fun onPostScroll(
            consumed: Offset,
            available: Offset,
            source: NestedScrollSource,
        ): Offset {
            val altura = _alturaPx.floatValue
            if (consumed.y < 0f) {
                tocoTope = false
                _desplazamientoContenidoPx.floatValue =
                    (_desplazamientoContenidoPx.floatValue - consumed.y).coerceAtLeast(0f)
                if (altura > 0f) {
                    _desplazamientoPx.floatValue =
                        (_desplazamientoPx.floatValue + consumed.y).coerceIn(-altura, 0f)
                }
            } else if (consumed.y > 0f || available.y > 0f) {
                if (available.y > 0f) {
                    tocoTope = true
                    _desplazamientoContenidoPx.floatValue = 0f
                } else {
                    tocoTope = false
                    _desplazamientoContenidoPx.floatValue =
                        (_desplazamientoContenidoPx.floatValue - consumed.y).coerceAtLeast(0f)
                }
                val deltaSubida = consumed.y.coerceAtLeast(0f) + available.y.coerceAtLeast(0f)
                if (altura > 0f && deltaSubida > 0f) {
                    _desplazamientoPx.floatValue =
                        (_desplazamientoPx.floatValue + deltaSubida).coerceIn(-altura, 0f)
                }
            }
            return Offset.Zero
        }

        override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
            val altura = _alturaPx.floatValue
            if (altura <= 0f) return Velocity.Zero
            val actual = _desplazamientoPx.floatValue
            val objetivo = when {
                tocoTope -> if (actual >= 0f) return Velocity.Zero else 0f
                actual >= 0f || actual <= -altura -> return Velocity.Zero
                actual >= -altura * 0.5f -> 0f
                else -> -altura
            }
            tocoTope = false
            if (!animar) {
                _desplazamientoPx.floatValue = objetivo
                return Velocity.Zero
            }
            cancelarAnimacion()
            coroutineScope {
                val trabajo = launch { animarDesplazamiento(objetivo) }
                trabajoAnimacion = trabajo
            }
            return Velocity.Zero
        }
    }

    /** Vuelve a mostrar el encabezado por completo (por ejemplo, al cambiar de paso en el editor). */
    fun mostrar() {
        cancelarAnimacion()
        val ambito = alcance
        if (!animar || ambito == null || _alturaPx.floatValue <= 0f) {
            _desplazamientoPx.floatValue = 0f
            return
        }
        trabajoAnimacion = ambito.launch {
            animarDesplazamiento(0f)
        }
    }

    internal fun vincular(alcance: CoroutineScope, animar: Boolean) {
        this.alcance = alcance
        this.animar = animar
    }

    internal fun actualizarAltura(nuevaAlturaPx: Float) {
        val alturaSaneada = nuevaAlturaPx.coerceAtLeast(0f)
        val alturaAnterior = _alturaPx.floatValue
        if (alturaAnterior == alturaSaneada) return
        val estabaOculto = alturaAnterior > 0f && _desplazamientoPx.floatValue <= -alturaAnterior + 0.5f
        _alturaPx.floatValue = alturaSaneada
        _desplazamientoPx.floatValue = if (estabaOculto) {
            -alturaSaneada
        } else {
            _desplazamientoPx.floatValue.coerceIn(-alturaSaneada, 0f)
        }
    }

    private fun cancelarAnimacion() {
        trabajoAnimacion?.cancel()
        trabajoAnimacion = null
    }

    private suspend fun animarDesplazamiento(objetivo: Float) {
        val limiteInferior = -_alturaPx.floatValue
        val destino = objetivo.coerceIn(limiteInferior, 0f)
        val inicio = _desplazamientoPx.floatValue
        if (abs(destino - inicio) < 0.5f || !animar) {
            _desplazamientoPx.floatValue = destino
            return
        }
        animate(
            initialValue = inicio,
            targetValue = destino,
            animationSpec = tween(
                durationMillis = DURACION_AJUSTE_MS,
                easing = FastOutSlowInEasing,
            ),
        ) { valor, _ ->
            _desplazamientoPx.floatValue = valor.coerceIn(-_alturaPx.floatValue, 0f)
        }
    }

    internal companion object {
        val Saver: Saver<EstadoEncabezadoInmersivo, Any> = listSaver(
            save = { listOf(it.alturaPx, it.desplazamientoPx, it._desplazamientoContenidoPx.floatValue) },
            restore = { lista ->
                EstadoEncabezadoInmersivo(
                    alturaInicialPx = lista[0],
                    desplazamientoInicialPx = lista[1],
                    contenidoInicialPx = lista[2],
                )
            },
        )
    }
}

/** Recuerda un [EstadoEncabezadoInmersivo] que sobrevive a rotaciones y cambios de configuración. */
@Composable
fun rememberEstadoEncabezadoInmersivo(): EstadoEncabezadoInmersivo {
    val estado = rememberSaveable(saver = EstadoEncabezadoInmersivo.Saver) {
        EstadoEncabezadoInmersivo()
    }
    val alcance = rememberCoroutineScope()
    val animaciones = LocalEstiloVisual.current.animaciones
    SideEffect {
        estado.vincular(alcance, animaciones)
    }
    return estado
}

/**
 * Encabezado flotante translúcido que respeta la barra de estado y se desliza sobre el contenido desplazable
 * dejando ver el fondo vivo a través de un degradado desde `surface` hasta transparente.
 */
@Composable
fun EncabezadoInmersivo(
    estado: EstadoEncabezadoInmersivo,
    modifier: Modifier = Modifier,
    contenido: @Composable ColumnScope.() -> Unit,
) {
    val estilo = LocalEstiloVisual.current
    val alcance = rememberCoroutineScope()
    SideEffect {
        estado.vincular(alcance, estilo.animaciones)
    }

    val superficie = MaterialTheme.colorScheme.surface
    val acentos = acentosEncabezado(estilo.acentos)
    val pincelFondo = remember(superficie) {
        Brush.verticalGradient(
            0.00f to superficie.copy(alpha = ALFA_FONDO_SUPERIOR),
            0.70f to superficie.copy(alpha = ALFA_FONDO_MEDIO),
            0.90f to superficie.copy(alpha = ALFA_FONDO_TRANSICION),
            1.00f to superficie.copy(alpha = 0f),
        )
    }
    val pincelLinea = remember(acentos) {
        Brush.horizontalGradient(
            colors = listOf(
                acentos.first().copy(alpha = 0.24f),
                acentos[1 % acentos.size].copy(alpha = 0.64f),
                acentos.last().copy(alpha = 0.24f),
            ),
        )
    }

    val alfaLinea by animateFloatAsState(
        targetValue = if (estado.hayContenidoDebajo) 1f else 0f,
        animationSpec = if (estilo.animaciones) tween(durationMillis = DURACION_LINEA_MS) else snap(),
        label = "AlfaLineaEncabezadoInmersivo",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clipToBounds(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged { estado.actualizarAltura(it.height.toFloat()) }
                .graphicsLayer {
                    translationY = estado.desplazamientoPx
                    alpha = if (estado.alturaPx > 0f && estado.desplazamientoPx <= -estado.alturaPx + 0.5f) {
                        0f
                    } else {
                        1f
                    }
                }
                .drawBehind {
                    drawRect(brush = pincelFondo)
                    if (alfaLinea > 0.01f) {
                        val yLinea = size.height - 0.5.dp.toPx()
                        drawLine(
                            brush = pincelLinea,
                            start = Offset(0f, yLinea),
                            end = Offset(size.width, yLinea),
                            strokeWidth = 1.dp.toPx(),
                            alpha = alfaLinea,
                        )
                    }
                }
                .windowInsetsPadding(WindowInsets.statusBars)
                .consumeWindowInsets(WindowInsets.statusBars)
                .padding(bottom = Espacio.xs),
            content = contenido,
        )
    }
}

/**
 * Espacio reservado equivalente a la altura del [EncabezadoInmersivo], pensado para colocarse como primer
 * elemento del contenido desplazable y evitar que la parte superior quede tapada al iniciar.
 */
@Composable
fun EspacioEncabezado(estado: EstadoEncabezadoInmersivo) {
    val alturaDp = with(LocalDensity.current) { estado.alturaPx.toDp() }
    Spacer(modifier = Modifier.height(alturaDp))
}

@Composable
private fun acentosEncabezado(acentos: List<Color>): List<Color> {
    val esquema = MaterialTheme.colorScheme
    return remember(acentos, esquema.primary, esquema.secondary, esquema.tertiary) {
        when {
            acentos.isEmpty() -> listOf(esquema.primary, esquema.secondary, esquema.tertiary)
            acentos.size == 1 -> listOf(acentos[0], esquema.tertiary)
            else -> acentos
        }
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 560)
@Composable
private fun VistaPreviaEncabezadoInmersivo() {
    TemaConfigurador(colorDinamico = false, visual = TemaVisual.GEMINI, oscuro = true) {
        val estado = rememberEstadoEncabezadoInmersivo()
        val scroll = rememberScrollState()
        Surface(color = LocalEstiloVisual.current.fondoBase) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(estado.conexion),
            ) {
                FondoVivo(modifier = Modifier.fillMaxSize())
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scroll)
                        .padding(horizontal = Espacio.md),
                    verticalArrangement = Arrangement.spacedBy(Espacio.md),
                ) {
                    EspacioEncabezado(estado)
                    for (indice in 1..10) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = Formas.tarjeta,
                        ) {
                            Column(
                                modifier = Modifier.padding(Espacio.md),
                                verticalArrangement = Arrangement.spacedBy(Espacio.xs),
                            ) {
                                Text(
                                    text = "Bloque de configuración $indice",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "El contenido se desliza por debajo del encabezado translúcido.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
                EncabezadoInmersivo(estado = estado) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Espacio.md, vertical = Espacio.sm),
                        verticalArrangement = Arrangement.spacedBy(Espacio.xs),
                    ) {
                        Text(
                            text = "Configuración de agente",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Paso 3 de 6 · Módulos",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}
