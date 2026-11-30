package ia.configurador.app.ui.tema

import android.content.ContentResolver
import android.database.ContentObserver
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import ia.configurador.app.datos.TemaVisual

private const val DURACION_TRANSICION_MS = 320

// --- Paleta Normal (índigo, única que admite color dinámico de Material You) ---
private val NormalIndigo = Color(0xFF3D4FD6)
private val NormalIndigoClaro = Color(0xFFBAC3FF)
private val NormalVioletaAcento = Color(0xFF7C4DFF)
private val NormalVioletaClaroAcento = Color(0xFF9F8CFF)
private val NormalFondoClaro = Color(0xFFFBFAFF)
private val NormalFondoOscuro = Color(0xFF121318)

private val NormalClaro = lightColorScheme(
    primary = NormalIndigo,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDFE0FF),
    onPrimaryContainer = Color(0xFF00105C),
    inversePrimary = NormalIndigoClaro,
    secondary = Color(0xFF5B5D72),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0E1F9),
    onSecondaryContainer = Color(0xFF181A2C),
    tertiary = Color(0xFF77536D),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFD7F1),
    onTertiaryContainer = Color(0xFF2D1128),
    background = NormalFondoClaro,
    onBackground = Color(0xFF1B1B21),
    surface = NormalFondoClaro,
    onSurface = Color(0xFF1B1B21),
    surfaceVariant = Color(0xFFE4E1EC),
    onSurfaceVariant = Color(0xFF46464F),
    surfaceTint = NormalIndigo,
    inverseSurface = Color(0xFF303036),
    inverseOnSurface = Color(0xFFF2EFF7),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    outline = Color(0xFF777680),
    outlineVariant = Color(0xFFC7C5D0),
    scrim = Color.Black,
    surfaceBright = NormalFondoClaro,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF5F3FA),
    surfaceContainer = Color(0xFFEFEDF5),
    surfaceContainerHigh = Color(0xFFE9E7F0),
    surfaceContainerHighest = Color(0xFFE4E2EC),
    surfaceDim = Color(0xFFDBD9E2),
)

private val NormalOscuro = darkColorScheme(
    primary = NormalIndigoClaro,
    onPrimary = Color(0xFF001A8F),
    primaryContainer = Color(0xFF2234BE),
    onPrimaryContainer = Color(0xFFDFE0FF),
    inversePrimary = NormalIndigo,
    secondary = Color(0xFFC4C5DD),
    onSecondary = Color(0xFF2D2F42),
    secondaryContainer = Color(0xFF434559),
    onSecondaryContainer = Color(0xFFE0E1F9),
    tertiary = Color(0xFFE6BAD7),
    onTertiary = Color(0xFF45263D),
    tertiaryContainer = Color(0xFF5D3C54),
    onTertiaryContainer = Color(0xFFFFD7F1),
    background = NormalFondoOscuro,
    onBackground = Color(0xFFE4E1E9),
    surface = NormalFondoOscuro,
    onSurface = Color(0xFFE4E1E9),
    surfaceVariant = Color(0xFF46464F),
    onSurfaceVariant = Color(0xFFC7C5D0),
    surfaceTint = NormalIndigoClaro,
    inverseSurface = Color(0xFFE4E1E9),
    inverseOnSurface = Color(0xFF303036),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF91909A),
    outlineVariant = Color(0xFF46464F),
    scrim = Color.Black,
    surfaceDim = NormalFondoOscuro,
    surfaceContainerLowest = Color(0xFF0D0E13),
    surfaceContainerLow = Color(0xFF1B1B21),
    surfaceContainer = Color(0xFF1F1F25),
    surfaceContainerHigh = Color(0xFF292931),
    surfaceContainerHighest = Color(0xFF34343C),
    surfaceBright = Color(0xFF383841),
)

// --- Paleta Codex (terminal: grafito, verde menta y cian frío) ---
private val CodexMenta = Color(0xFF10A37F)
private val CodexMentaLuminoso = Color(0xFF19B890)
private val CodexMentaBrillo = Color(0xFF2ED9AC)
private val CodexMentaOscuro = Color(0xFF066D53)
private val CodexCianClaro = Color(0xFF5CD6EE)
private val CodexCianOscuro = Color(0xFF0B6478)
private val CodexFondoClaro = Color(0xFFF6F8F8)
private val CodexFondoOscuro = Color(0xFF0B0E0D)

private val CodexClaro = lightColorScheme(
    primary = CodexMentaOscuro,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFBDF2DF),
    onPrimaryContainer = Color(0xFF002117),
    inversePrimary = CodexMentaLuminoso,
    secondary = CodexCianOscuro,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFC2ECF7),
    onSecondaryContainer = Color(0xFF001F27),
    tertiary = Color(0xFF2B5D82),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFCFE5FA),
    onTertiaryContainer = Color(0xFF091E30),
    background = CodexFondoClaro,
    onBackground = Color(0xFF111816),
    surface = CodexFondoClaro,
    onSurface = Color(0xFF111816),
    surfaceVariant = Color(0xFFDAE3E1),
    onSurfaceVariant = Color(0xFF3E4A47),
    surfaceTint = CodexMentaOscuro,
    inverseSurface = Color(0xFF1F2624),
    inverseOnSurface = Color(0xFFE7EEEC),
    error = Color(0xFFB31D1D),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    outline = Color(0xFF6B7774),
    outlineVariant = Color(0xFFBFCAC7),
    scrim = Color.Black,
    surfaceBright = CodexFondoClaro,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFEEF2F2),
    surfaceContainer = Color(0xFFE7ECEB),
    surfaceContainerHigh = Color(0xFFE0E6E5),
    surfaceContainerHighest = Color(0xFFD8E0DF),
    surfaceDim = Color(0xFFCFD8D7),
)

private val CodexOscuro = darkColorScheme(
    primary = CodexMentaLuminoso,
    onPrimary = Color(0xFF00241A),
    primaryContainer = Color(0xFF0C4D3D),
    onPrimaryContainer = Color(0xFF9DF7DC),
    inversePrimary = CodexMentaOscuro,
    secondary = CodexCianClaro,
    onSecondary = Color(0xFF002730),
    secondaryContainer = Color(0xFF0E4452),
    onSecondaryContainer = Color(0xFFB3EEFA),
    tertiary = Color(0xFF8FB8DE),
    onTertiary = Color(0xFF092338),
    tertiaryContainer = Color(0xFF1E3E59),
    onTertiaryContainer = Color(0xFFCDE5FF),
    background = CodexFondoOscuro,
    onBackground = Color(0xFFE3EAE7),
    surface = CodexFondoOscuro,
    onSurface = Color(0xFFE3EAE7),
    surfaceVariant = Color(0xFF222B28),
    onSurfaceVariant = Color(0xFFAAB8B2),
    surfaceTint = CodexMentaLuminoso,
    inverseSurface = Color(0xFFE3EAE7),
    inverseOnSurface = Color(0xFF1B211F),
    error = Color(0xFFFF8A80),
    onError = Color(0xFF4A0805),
    errorContainer = Color(0xFF6E1410),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF6B7B75),
    outlineVariant = Color(0xFF2E3A36),
    scrim = Color.Black,
    surfaceDim = CodexFondoOscuro,
    surfaceContainerLowest = Color(0xFF060807),
    surfaceContainerLow = Color(0xFF111614),
    surfaceContainer = Color(0xFF161C1A),
    surfaceContainerHigh = Color(0xFF1F2724),
    surfaceContainerHighest = Color(0xFF29332F),
    surfaceBright = Color(0xFF313D38),
)

// --- Paleta Claude (cálido y literario: marfil, terracota/coral y carbón cálido) ---
private val ClaudeCoral = Color(0xFFD97757)
private val ClaudeCoralClaro = Color(0xFFEB8E70)
private val ClaudeTerracotaOscuro = Color(0xFF9E4023)
private val ClaudeArena = Color(0xFFD8BFAA)
private val ClaudeSepia = Color(0xFF6E5341)
private val ClaudeFondoClaro = Color(0xFFF5F0E8)
private val ClaudeFondoOscuro = Color(0xFF262624)

private val ClaudeClaro = lightColorScheme(
    primary = ClaudeTerracotaOscuro,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF6D5C7),
    onPrimaryContainer = Color(0xFF3E1205),
    inversePrimary = ClaudeCoralClaro,
    secondary = ClaudeSepia,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEADACB),
    onSecondaryContainer = Color(0xFF281910),
    tertiary = Color(0xFF566341),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD9E4C5),
    onTertiaryContainer = Color(0xFF1A220D),
    background = ClaudeFondoClaro,
    onBackground = Color(0xFF2D221B),
    surface = ClaudeFondoClaro,
    onSurface = Color(0xFF2D221B),
    surfaceVariant = Color(0xFFE5DDD0),
    onSurfaceVariant = Color(0xFF56473D),
    surfaceTint = ClaudeTerracotaOscuro,
    inverseSurface = Color(0xFF38302A),
    inverseOnSurface = Color(0xFFF5EFE6),
    error = Color(0xFFA8221D),
    onError = Color.White,
    errorContainer = Color(0xFFFCD8D4),
    onErrorContainer = Color(0xFF410402),
    outline = Color(0xFF7D6E63),
    outlineVariant = Color(0xFFD0C5B6),
    scrim = Color.Black,
    surfaceBright = ClaudeFondoClaro,
    surfaceContainerLowest = Color(0xFFFCF9F4),
    surfaceContainerLow = Color(0xFFEFE9DF),
    surfaceContainer = Color(0xFFE8E1D5),
    surfaceContainerHigh = Color(0xFFE1D8CA),
    surfaceContainerHighest = Color(0xFFDAD0C0),
    surfaceDim = Color(0xFFD2C7B5),
)

private val ClaudeOscuro = darkColorScheme(
    primary = ClaudeCoralClaro,
    onPrimary = Color(0xFF2C1006),
    primaryContainer = Color(0xFF6B2D19),
    onPrimaryContainer = Color(0xFFFFDCCF),
    inversePrimary = ClaudeTerracotaOscuro,
    secondary = ClaudeArena,
    onSecondary = Color(0xFF342417),
    secondaryContainer = Color(0xFF4F3E30),
    onSecondaryContainer = Color(0xFFF4E2D3),
    tertiary = Color(0xFFB5C79B),
    onTertiary = Color(0xFF212C12),
    tertiaryContainer = Color(0xFF3C492A),
    onTertiaryContainer = Color(0xFFD9E7C4),
    background = ClaudeFondoOscuro,
    onBackground = Color(0xFFF2ECE1),
    surface = ClaudeFondoOscuro,
    onSurface = Color(0xFFF2ECE1),
    surfaceVariant = Color(0xFF3F3D38),
    onSurfaceVariant = Color(0xFFCEC5B7),
    surfaceTint = ClaudeCoralClaro,
    inverseSurface = Color(0xFFF2ECE1),
    inverseOnSurface = Color(0xFF2B2A27),
    error = Color(0xFFFFA096),
    onError = Color(0xFF4F0905),
    errorContainer = Color(0xFF7A1812),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF9C9387),
    outlineVariant = Color(0xFF524E47),
    scrim = Color.Black,
    surfaceDim = ClaudeFondoOscuro,
    surfaceContainerLowest = Color(0xFF1B1B19),
    surfaceContainerLow = Color(0xFF2B2A27),
    surfaceContainer = Color(0xFF31302C),
    surfaceContainerHigh = Color(0xFF3A3834),
    surfaceContainerHighest = Color(0xFF45433E),
    surfaceBright = Color(0xFF4F4C46),
)

// --- Paleta Gemini (cósmico: azul, violeta y rosa sobre noche profunda o velo lavanda) ---
private val GeminiAzul = Color(0xFF4285F4)
private val GeminiAzulClaro = Color(0xFF70A5FF)
private val GeminiAzulOscuro = Color(0xFF1E5CC8)
private val GeminiVioleta = Color(0xFF9B72CB)
private val GeminiVioletaClaro = Color(0xFFBE9AF0)
private val GeminiVioletaOscuro = Color(0xFF664199)
private val GeminiRosa = Color(0xFFD96570)
private val GeminiRosaClaro = Color(0xFFF28B95)
private val GeminiRosaOscuro = Color(0xFFA63344)
private val GeminiFondoClaro = Color(0xFFF7F7FF)
private val GeminiFondoOscuro = Color(0xFF0B0F1A)

private val GeminiClaro = lightColorScheme(
    primary = GeminiAzulOscuro,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD8E4FF),
    onPrimaryContainer = Color(0xFF001947),
    inversePrimary = GeminiAzulClaro,
    secondary = GeminiVioletaOscuro,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFECDDFF),
    onSecondaryContainer = Color(0xFF23054A),
    tertiary = GeminiRosaOscuro,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFDADE),
    onTertiaryContainer = Color(0xFF3E0410),
    background = GeminiFondoClaro,
    onBackground = Color(0xFF131728),
    surface = GeminiFondoClaro,
    onSurface = Color(0xFF131728),
    surfaceVariant = Color(0xFFE0E2F2),
    onSurfaceVariant = Color(0xFF42475E),
    surfaceTint = GeminiAzulOscuro,
    inverseSurface = Color(0xFF1E2336),
    inverseOnSurface = Color(0xFFECEEFF),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    outline = Color(0xFF6F758F),
    outlineVariant = Color(0xFFC3C8DC),
    scrim = Color.Black,
    surfaceBright = GeminiFondoClaro,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF0F1FC),
    surfaceContainer = Color(0xFFE9EBF9),
    surfaceContainerHigh = Color(0xFFE2E5F6),
    surfaceContainerHighest = Color(0xFFDBE0F3),
    surfaceDim = Color(0xFFD2D7EB),
)

private val GeminiOscuro = darkColorScheme(
    primary = GeminiAzulClaro,
    onPrimary = Color(0xFF041C47),
    primaryContainer = Color(0xFF193C7A),
    onPrimaryContainer = Color(0xFFD6E4FF),
    inversePrimary = GeminiAzulOscuro,
    secondary = GeminiVioletaClaro,
    onSecondary = Color(0xFF270B4D),
    secondaryContainer = Color(0xFF42276E),
    onSecondaryContainer = Color(0xFFEDDFFF),
    tertiary = GeminiRosaClaro,
    onTertiary = Color(0xFF4B0714),
    tertiaryContainer = Color(0xFF6B1E2B),
    onTertiaryContainer = Color(0xFFFFD9DC),
    background = GeminiFondoOscuro,
    onBackground = Color(0xFFE7ECFF),
    surface = GeminiFondoOscuro,
    onSurface = Color(0xFFE7ECFF),
    surfaceVariant = Color(0xFF202842),
    onSurfaceVariant = Color(0xFFB4BFE0),
    surfaceTint = GeminiAzulClaro,
    inverseSurface = Color(0xFFE7ECFF),
    inverseOnSurface = Color(0xFF171E30),
    error = Color(0xFFFF9E99),
    onError = Color(0xFF540808),
    errorContainer = Color(0xFF7D161A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF7D89AD),
    outlineVariant = Color(0xFF333D5E),
    scrim = Color.Black,
    surfaceDim = GeminiFondoOscuro,
    surfaceContainerLowest = Color(0xFF070A12),
    surfaceContainerLow = Color(0xFF111727),
    surfaceContainer = Color(0xFF161D31),
    surfaceContainerHigh = Color(0xFF1E263F),
    surfaceContainerHighest = Color(0xFF26304E),
    surfaceBright = Color(0xFF2E3A5D),
)

// --- Formas por modo ---
private val FormasNormal = Shapes()

private val FormasCodex = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(6.dp),
    large = RoundedCornerShape(8.dp),
    extraLarge = RoundedCornerShape(8.dp),
)

private val FormasClaude = Shapes(
    extraSmall = RoundedCornerShape(16.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

private val FormasGemini = Shapes(
    extraSmall = RoundedCornerShape(20.dp),
    small = RoundedCornerShape(22.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

private val TipografiaBase = Typography()
private val TipografiaMono = tipografiaConTitulos(FontFamily.Monospace)
private val TipografiaSerif = tipografiaConTitulos(FontFamily.Serif)

private fun tipografiaConTitulos(familiaTitulos: FontFamily): Typography =
    TipografiaBase.copy(
        displayLarge = TipografiaBase.displayLarge.copy(fontFamily = familiaTitulos),
        displayMedium = TipografiaBase.displayMedium.copy(fontFamily = familiaTitulos),
        displaySmall = TipografiaBase.displaySmall.copy(fontFamily = familiaTitulos),
        headlineLarge = TipografiaBase.headlineLarge.copy(fontFamily = familiaTitulos),
        headlineMedium = TipografiaBase.headlineMedium.copy(fontFamily = familiaTitulos),
        headlineSmall = TipografiaBase.headlineSmall.copy(fontFamily = familiaTitulos),
        titleLarge = TipografiaBase.titleLarge.copy(fontFamily = familiaTitulos),
        titleMedium = TipografiaBase.titleMedium.copy(fontFamily = familiaTitulos),
        titleSmall = TipografiaBase.titleSmall.copy(fontFamily = familiaTitulos),
    )

/**
 * Devuelve el [EstiloVisual] representativo de [visual] en modo claro u [oscuro], útil para vistas previas,
 * miniaturas y efectos que necesitan la paleta de un tema distinto al activo.
 */
fun estiloDe(visual: TemaVisual, oscuro: Boolean): EstiloVisual = when (visual) {
    TemaVisual.NORMAL -> EstiloVisual(
        visual = visual,
        oscuro = oscuro,
        acentos = if (oscuro) {
            listOf(NormalIndigoClaro, NormalVioletaClaroAcento, NormalOscuro.tertiary)
        } else {
            listOf(NormalIndigo, NormalVioletaAcento, NormalClaro.tertiary)
        },
        fondoBase = if (oscuro) NormalFondoOscuro else NormalFondoClaro,
        tipografiaTitulos = FontFamily.Default,
    )
    TemaVisual.CODEX -> EstiloVisual(
        visual = visual,
        oscuro = oscuro,
        acentos = if (oscuro) {
            listOf(CodexMenta, CodexCianClaro, CodexMentaBrillo)
        } else {
            listOf(CodexMentaOscuro, CodexMenta, CodexCianOscuro)
        },
        fondoBase = if (oscuro) CodexFondoOscuro else CodexFondoClaro,
        tipografiaTitulos = FontFamily.Monospace,
    )
    TemaVisual.CLAUDE -> EstiloVisual(
        visual = visual,
        oscuro = oscuro,
        acentos = if (oscuro) {
            listOf(ClaudeCoral, ClaudeCoralClaro, ClaudeArena)
        } else {
            listOf(ClaudeTerracotaOscuro, ClaudeCoral, ClaudeSepia)
        },
        fondoBase = if (oscuro) ClaudeFondoOscuro else ClaudeFondoClaro,
        tipografiaTitulos = FontFamily.Serif,
    )
    TemaVisual.GEMINI -> EstiloVisual(
        visual = visual,
        oscuro = oscuro,
        acentos = if (oscuro) {
            listOf(GeminiAzul, GeminiVioleta, GeminiRosa)
        } else {
            listOf(GeminiAzulOscuro, GeminiVioleta, GeminiRosa)
        },
        fondoBase = if (oscuro) GeminiFondoOscuro else GeminiFondoClaro,
        tipografiaTitulos = FontFamily.Default,
    )
}

internal fun esquemaDe(visual: TemaVisual, oscuro: Boolean): ColorScheme = when (visual) {
    TemaVisual.NORMAL -> if (oscuro) NormalOscuro else NormalClaro
    TemaVisual.CODEX -> if (oscuro) CodexOscuro else CodexClaro
    TemaVisual.CLAUDE -> if (oscuro) ClaudeOscuro else ClaudeClaro
    TemaVisual.GEMINI -> if (oscuro) GeminiOscuro else GeminiClaro
}

internal fun formasDe(visual: TemaVisual): Shapes = when (visual) {
    TemaVisual.NORMAL -> FormasNormal
    TemaVisual.CODEX -> FormasCodex
    TemaVisual.CLAUDE -> FormasClaude
    TemaVisual.GEMINI -> FormasGemini
}

private fun tipografiaDe(familia: FontFamily): Typography = when (familia) {
    FontFamily.Monospace -> TipografiaMono
    FontFamily.Serif -> TipografiaSerif
    else -> TipografiaBase
}

/**
 * Tema principal de la aplicación. Sólo [TemaVisual.NORMAL] usa el color dinámico de Material You cuando
 * [colorDinamico] está activo y el dispositivo corre Android 12+; los demás modos usan siempre su paleta propia.
 * Provee [LocalEstiloVisual] combinando [animaciones] con la escala del sistema.
 */
@Composable
fun TemaConfigurador(
    oscuro: Boolean = isSystemInDarkTheme(),
    colorDinamico: Boolean = true,
    visual: TemaVisual = TemaVisual.NORMAL,
    animaciones: Boolean = true,
    contenido: @Composable () -> Unit,
) {
    val animacionesEfectivas = animaciones && animacionesDelSistemaActivas()
    val usaDinamico = visual == TemaVisual.NORMAL &&
        colorDinamico &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val esquemaObjetivo = if (usaDinamico) {
        val contexto = LocalContext.current
        if (oscuro) dynamicDarkColorScheme(contexto) else dynamicLightColorScheme(contexto)
    } else {
        esquemaDe(visual, oscuro)
    }

    val estiloObjetivo = if (usaDinamico) {
        EstiloVisual(
            visual = visual,
            oscuro = oscuro,
            animaciones = animacionesEfectivas,
            acentos = listOf(esquemaObjetivo.primary, esquemaObjetivo.tertiary, esquemaObjetivo.secondary),
            fondoBase = esquemaObjetivo.background,
            tipografiaTitulos = FontFamily.Default,
        )
    } else {
        estiloDe(visual, oscuro).copy(animaciones = animacionesEfectivas)
    }

    val esquemaAnimado = esquemaObjetivo.animado(animacionesEfectivas)
    val estiloAnimado = estiloObjetivo.animado(animacionesEfectivas)

    CompositionLocalProvider(LocalEstiloVisual provides estiloAnimado) {
        MaterialTheme(
            colorScheme = esquemaAnimado,
            shapes = formasDe(visual),
            typography = tipografiaDe(estiloAnimado.tipografiaTitulos),
            content = contenido,
        )
    }
}

@Composable
private fun animacionesDelSistemaActivas(): Boolean {
    if (LocalInspectionMode.current) return true
    val resolver = LocalContext.current.contentResolver
    var activas by remember(resolver) { mutableStateOf(leerEscalaAnimaciones(resolver) > 0f) }
    DisposableEffect(resolver) {
        val escalaActual = leerEscalaAnimaciones(resolver) > 0f
        if (activas != escalaActual) activas = escalaActual
        val observador = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                activas = leerEscalaAnimaciones(resolver) > 0f
            }
        }
        val uri = runCatching { Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE) }.getOrNull()
        val registrado = uri != null && runCatching {
            resolver.registerContentObserver(uri, false, observador)
        }.isSuccess
        onDispose {
            if (registrado) runCatching { resolver.unregisterContentObserver(observador) }
        }
    }
    return activas
}

private fun leerEscalaAnimaciones(resolver: ContentResolver?): Float {
    if (resolver == null) return 1f
    return try {
        Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    } catch (_: Exception) {
        1f
    }
}

@Composable
private fun animarColor(destino: Color, especificacion: AnimationSpec<Color>, etiqueta: String): Color {
    val color by animateColorAsState(targetValue = destino, animationSpec = especificacion, label = etiqueta)
    return color
}

@Composable
private fun ColorScheme.animado(animar: Boolean): ColorScheme {
    val especificacion: AnimationSpec<Color> = if (animar) tween(DURACION_TRANSICION_MS) else snap()
    return copy(
        primary = animarColor(primary, especificacion, "primary"),
        onPrimary = animarColor(onPrimary, especificacion, "onPrimary"),
        primaryContainer = animarColor(primaryContainer, especificacion, "primaryContainer"),
        onPrimaryContainer = animarColor(onPrimaryContainer, especificacion, "onPrimaryContainer"),
        inversePrimary = animarColor(inversePrimary, especificacion, "inversePrimary"),
        secondary = animarColor(secondary, especificacion, "secondary"),
        onSecondary = animarColor(onSecondary, especificacion, "onSecondary"),
        secondaryContainer = animarColor(secondaryContainer, especificacion, "secondaryContainer"),
        onSecondaryContainer = animarColor(onSecondaryContainer, especificacion, "onSecondaryContainer"),
        tertiary = animarColor(tertiary, especificacion, "tertiary"),
        onTertiary = animarColor(onTertiary, especificacion, "onTertiary"),
        tertiaryContainer = animarColor(tertiaryContainer, especificacion, "tertiaryContainer"),
        onTertiaryContainer = animarColor(onTertiaryContainer, especificacion, "onTertiaryContainer"),
        background = animarColor(background, especificacion, "background"),
        onBackground = animarColor(onBackground, especificacion, "onBackground"),
        surface = animarColor(surface, especificacion, "surface"),
        onSurface = animarColor(onSurface, especificacion, "onSurface"),
        surfaceVariant = animarColor(surfaceVariant, especificacion, "surfaceVariant"),
        onSurfaceVariant = animarColor(onSurfaceVariant, especificacion, "onSurfaceVariant"),
        surfaceTint = animarColor(surfaceTint, especificacion, "surfaceTint"),
        inverseSurface = animarColor(inverseSurface, especificacion, "inverseSurface"),
        inverseOnSurface = animarColor(inverseOnSurface, especificacion, "inverseOnSurface"),
        error = animarColor(error, especificacion, "error"),
        onError = animarColor(onError, especificacion, "onError"),
        errorContainer = animarColor(errorContainer, especificacion, "errorContainer"),
        onErrorContainer = animarColor(onErrorContainer, especificacion, "onErrorContainer"),
        outline = animarColor(outline, especificacion, "outline"),
        outlineVariant = animarColor(outlineVariant, especificacion, "outlineVariant"),
        surfaceBright = animarColor(surfaceBright, especificacion, "surfaceBright"),
        surfaceContainer = animarColor(surfaceContainer, especificacion, "surfaceContainer"),
        surfaceContainerHigh = animarColor(surfaceContainerHigh, especificacion, "surfaceContainerHigh"),
        surfaceContainerHighest = animarColor(surfaceContainerHighest, especificacion, "surfaceContainerHighest"),
        surfaceContainerLow = animarColor(surfaceContainerLow, especificacion, "surfaceContainerLow"),
        surfaceContainerLowest = animarColor(surfaceContainerLowest, especificacion, "surfaceContainerLowest"),
        surfaceDim = animarColor(surfaceDim, especificacion, "surfaceDim"),
    )
}

@Composable
private fun EstiloVisual.animado(animar: Boolean): EstiloVisual {
    val especificacion: AnimationSpec<Color> = if (animar) tween(DURACION_TRANSICION_MS) else snap()
    val fondoAnimado = animarColor(fondoBase, especificacion, "fondoBase")
    val acento0 = animarColor(acentos[0], especificacion, "acento0")
    val acento1 = animarColor(acentos[1], especificacion, "acento1")
    val acento2 = animarColor(acentos[2], especificacion, "acento2")
    return copy(
        fondoBase = fondoAnimado,
        acentos = listOf(acento0, acento1, acento2),
    )
}

@Preview(showBackground = true, widthDp = 360)
@Composable
private fun VistaPreviaTemasVisuales() {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(8.dp)) {
        for (visual in TemaVisual.entries) {
            TemaConfigurador(oscuro = visual == TemaVisual.CODEX || visual == TemaVisual.GEMINI, colorDinamico = false, visual = visual) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = visual.etiqueta,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "Texto legible sobre superficie del modo.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            LocalEstiloVisual.current.acentos.forEach { acento ->
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(acento),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
