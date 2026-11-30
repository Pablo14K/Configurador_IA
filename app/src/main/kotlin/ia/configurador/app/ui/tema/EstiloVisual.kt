package ia.configurador.app.ui.tema

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import ia.configurador.app.datos.TemaVisual

/**
 * Lo que necesitan los efectos animados además del `MaterialTheme` (pedido del usuario, 30/11/2026: temas Normal, Codex,
 * Claude y Gemini con animaciones vivas). Lo provee `TemaConfigurador`.
 *
 * - [animaciones]: ya combina el ajuste de la app con el de Android («quitar animaciones»): si es falso, los efectos se
 *   dibujan quietos y las transiciones son instantáneas.
 * - [acentos]: 2 a 4 colores representativos del modo, para degradados, partículas y bordes.
 * - [fondoBase]: el color más profundo, debajo de la capa animada.
 */
@Immutable
data class EstiloVisual(
    val visual: TemaVisual = TemaVisual.NORMAL,
    val oscuro: Boolean = false,
    val animaciones: Boolean = true,
    val acentos: List<Color> = listOf(Color(0xFF3D4FD6), Color(0xFF7C4DFF)),
    val fondoBase: Color = Color(0xFFFBFAFF),
    val tipografiaTitulos: FontFamily = FontFamily.Default,
)

val LocalEstiloVisual = staticCompositionLocalOf { EstiloVisual() }
