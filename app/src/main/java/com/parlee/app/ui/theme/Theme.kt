package com.parlee.app.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.parlee.app.R

// region Cores — "Parlee — Acordo Justo"

/** Cores fixas fora do esquema M3: identidade dos moradores e o "âmbar de sol" do clima. */
@Immutable
data class ParleeExtraColors(
    val sunAmber: Color,
    val sunAmberContainer: Color,
    val onSunAmberContainer: Color,
    val success: Color,
    /** Card "Equilíbrio da semana": verde profundo nos dois temas. */
    val balanceContainer: Color,
    val onBalanceContainer: Color,
    val balanceMuted: Color,
    /** Faixa do prêmio (terracota suave). */
    val prizeContainer: Color,
    val prizeIconContainer: Color,
    val onPrizeContainer: Color,
    /** Degradê terracota da marca, de cima para baixo (splash e cabeçalhos). O texto em cima é sempre branco. */
    val brandGradient: List<Color>,
    /** Painel que sobe sobre o cabeçalho terracota. */
    val brandPanel: Color,
    /** Campos e cartões dentro do [brandPanel]. */
    val brandPanelInset: Color,
)

private val LightExtra = ParleeExtraColors(
    sunAmber = Color(0xFFB45309),
    sunAmberContainer = Color(0xFFFEF3C7),
    onSunAmberContainer = Color(0xFF78350F),
    success = Color(0xFF006A63),
    balanceContainer = Color(0xFF153E36),
    onBalanceContainer = Color(0xFFFFFCF2),
    balanceMuted = Color(0xFFD5E5D9),
    prizeContainer = Color(0xFFF5E8DC),
    prizeIconContainer = Color(0xFFEAD2BF),
    onPrizeContainer = Color(0xFF7E2A0D),
    brandGradient = listOf(Color(0xFFC2410C), Color(0xFFA83403), Color(0xFF9B2F00)),
    brandPanel = Color(0xFFFFFFFF),
    brandPanelInset = Color(0xFFFFF1ED),
)

private val DarkExtra = ParleeExtraColors(
    sunAmber = Color(0xFFFBBF24),
    sunAmberContainer = Color(0xFF4A2A06),
    onSunAmberContainer = Color(0xFFFEF3C7),
    success = Color(0xFF80D5CB),
    balanceContainer = Color(0xFF16372E),
    onBalanceContainer = Color(0xFFFFFCF2),
    balanceMuted = Color(0xFFBFD6C6),
    prizeContainer = Color(0xFF3B251E),
    prizeIconContainer = Color(0xFF5E382B),
    onPrizeContainer = Color(0xFFFFCDB6),
    brandGradient = listOf(Color(0xFF8A2C07), Color(0xFF5E1D04), Color(0xFF3A1206)),
    brandPanel = Color(0xFF261814),
    brandPanelInset = Color(0xFF352722),
)

val LocalParleeColors = staticCompositionLocalOf { LightExtra }

private val LightColors = lightColorScheme(
    primary = Color(0xFF9B2F00),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFC2410C),
    onPrimaryContainer = Color(0xFFFFECE7),
    secondary = Color(0xFF006A63),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFF99EFE5),
    onSecondaryContainer = Color(0xFF00504A),
    tertiary = Color(0xFF0051AF),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD8E2FF),
    onTertiaryContainer = Color(0xFF002E69),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF93000A),
    background = Color(0xFFFFF8F6),
    onBackground = Color(0xFF261814),
    surface = Color(0xFFFFF8F6),
    surfaceDim = Color(0xFFEED5CD),
    surfaceBright = Color(0xFFFFF8F6),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFF1ED),
    surfaceContainer = Color(0xFFFFE9E3),
    surfaceContainerHigh = Color(0xFFFCE3DB),
    surfaceContainerHighest = Color(0xFFF7DDD6),
    onSurface = Color(0xFF261814),
    surfaceVariant = Color(0xFFFFDBD0),
    onSurfaceVariant = Color(0xFF59413A),
    outline = Color(0xFF8D7168),
    outlineVariant = Color(0xFFE1BFB5),
    inverseSurface = Color(0xFF3C2D28),
    inverseOnSurface = Color(0xFFFFEDE8),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFFB59D),
    onPrimary = Color(0xFF5D1800),
    primaryContainer = Color(0xFFC2410C),
    onPrimaryContainer = Color(0xFFFFECE7),
    secondary = Color(0xFF80D5CB),
    onSecondary = Color(0xFF003733),
    secondaryContainer = Color(0xFF007068),
    onSecondaryContainer = Color(0xFF9AF0E5),
    tertiary = Color(0xFFADC6FF),
    onTertiary = Color(0xFF002E69),
    tertiaryContainer = Color(0xFF0069DE),
    onTertiaryContainer = Color(0xFFECF0FF),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF1D100C),
    onBackground = Color(0xFFF7DDD6),
    surface = Color(0xFF1D100C),
    surfaceDim = Color(0xFF1D100C),
    surfaceBright = Color(0xFF463631),
    surfaceContainerLowest = Color(0xFF170B08),
    surfaceContainerLow = Color(0xFF261814),
    surfaceContainer = Color(0xFF2A1C18),
    surfaceContainerHigh = Color(0xFF352722),
    surfaceContainerHighest = Color(0xFF41312C),
    onSurface = Color(0xFFF7DDD6),
    surfaceVariant = Color(0xFF59413A),
    onSurfaceVariant = Color(0xFFE1BFB5),
    outline = Color(0xFFA88A81),
    outlineVariant = Color(0xFF59413A),
    inverseSurface = Color(0xFFF7DDD6),
    inverseOnSurface = Color(0xFF3C2D28),
)

// endregion

// region Tipografia — Sora (títulos), Work Sans (texto), Spline Sans Mono (pontos)

private fun variable(res: Int, vararg weights: FontWeight) = FontFamily(
    weights.map { w -> Font(res, w, variationSettings = FontVariation.Settings(FontVariation.weight(w.weight))) },
)

private val W = arrayOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold)

val Sora = variable(R.font.sora, *W)
val WorkSans = variable(R.font.work_sans, *W)
val SplineSansMono = variable(R.font.spline_sans_mono, *W)

private val ParleeTypography = Typography(
    displayMedium = TextStyle(fontFamily = Sora, fontSize = 36.sp, fontWeight = FontWeight.Bold, lineHeight = 42.sp, letterSpacing = (-0.5).sp),
    displaySmall = TextStyle(fontFamily = Sora, fontSize = 28.sp, fontWeight = FontWeight.Bold, lineHeight = 34.sp, letterSpacing = (-0.25).sp),
    headlineLarge = TextStyle(fontFamily = Sora, fontSize = 24.sp, fontWeight = FontWeight.Bold, lineHeight = 30.sp, letterSpacing = (-0.2).sp),
    headlineMedium = TextStyle(fontFamily = Sora, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, lineHeight = 26.sp, letterSpacing = (-0.1).sp),
    headlineSmall = TextStyle(fontFamily = Sora, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, lineHeight = 26.sp),
    titleLarge = TextStyle(fontFamily = Sora, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, lineHeight = 24.sp),
    titleMedium = TextStyle(fontFamily = Sora, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, lineHeight = 22.sp),
    titleSmall = TextStyle(fontFamily = Sora, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontFamily = WorkSans, fontSize = 16.sp, fontWeight = FontWeight.Normal, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = WorkSans, fontSize = 14.sp, fontWeight = FontWeight.Normal, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = WorkSans, fontSize = 12.sp, fontWeight = FontWeight.Normal, lineHeight = 16.sp, letterSpacing = 0.1.sp),
    labelLarge = TextStyle(fontFamily = WorkSans, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp, letterSpacing = 0.1.sp),
    labelMedium = TextStyle(fontFamily = WorkSans, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, lineHeight = 16.sp, letterSpacing = 0.2.sp),
    labelSmall = TextStyle(fontFamily = WorkSans, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, lineHeight = 16.sp, letterSpacing = 0.3.sp),
)

/** mono-md: contadores de pontos tabulares (`10 pts`, `28°C`). */
val MonoStyle = TextStyle(fontFamily = SplineSansMono, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, lineHeight = 18.sp)

// endregion

// region Formas, espaçamento e movimento

private val ParleeShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

object Spacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
    val xxxl = 32.dp
}

object Motion {
    /** state-change: 120ms ease-out (checkbox, contadores). */
    fun <T> stateChange() = tween<T>(durationMillis = 120, easing = FastOutSlowInEasing)

    /** surface-enter: 220ms cubic-bezier(0.2, 0, 0, 1) (cards da IA). */
    fun <T> surfaceEnter() = tween<T>(durationMillis = 220, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f))
}

// endregion

@Composable
fun ParleeTheme(darkTheme: Boolean = false, content: @Composable () -> Unit) {
    androidx.compose.runtime.CompositionLocalProvider(LocalParleeColors provides if (darkTheme) DarkExtra else LightExtra) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = ParleeTypography,
            shapes = ParleeShapes,
            content = content,
        )
    }
}
