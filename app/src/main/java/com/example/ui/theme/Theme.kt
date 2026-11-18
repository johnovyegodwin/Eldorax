package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class ThemeMode(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    AUTO("System Auto")
}

@Immutable
data class EldoraxExtendedColors(
    val isDark: Boolean,
    val canvas: Color,
    val cardSurface: Color,
    val cardElevated: Color,
    val cardBorder: Color,
    val cardBorderStrong: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val electricBlue: Color,
    val indigoAccent: Color,
    val neonViolet: Color,
    val skyCyan: Color,
    val neonEmerald: Color,
    val rewardAmber: Color,
    val errorCoral: Color,
    val primaryGradient: Brush,
    val stageBackdrop: Color
)

private val DarkExtendedColors = EldoraxExtendedColors(
    isDark = true,
    canvas = MidnightObsidian,
    cardSurface = SurfaceDarkPrimary,
    cardElevated = SurfaceDarkElevated,
    cardBorder = IndigoBorderDark,
    cardBorderStrong = IndigoBorderStrongDark,
    textPrimary = TextPrimaryDark,
    textSecondary = TextSecondaryDark,
    textMuted = TextMutedDark,
    electricBlue = ElectricBlue,
    indigoAccent = IndigoAccent,
    neonViolet = NeonViolet,
    skyCyan = SkyCyan,
    neonEmerald = NeonEmerald,
    rewardAmber = RewardAmber,
    errorCoral = ErrorCoral,
    primaryGradient = Brush.horizontalGradient(listOf(ElectricBlue, IndigoAccent, NeonViolet)),
    stageBackdrop = StageBackdropLight
)

private val LightExtendedColors = EldoraxExtendedColors(
    isDark = false,
    canvas = LightCanvas,
    cardSurface = SurfaceLightPrimary,
    cardElevated = SurfaceLightElevated,
    cardBorder = IndigoBorderLight,
    cardBorderStrong = IndigoBorderStrongLight,
    textPrimary = TextPrimaryLight,
    textSecondary = TextSecondaryLight,
    textMuted = TextMutedLight,
    electricBlue = ElectricBlue,
    indigoAccent = IndigoAccent,
    neonViolet = NeonViolet,
    skyCyan = Color(0xFF0284C7),
    neonEmerald = Color(0xFF059669),
    rewardAmber = Color(0xFFD97706),
    errorCoral = Color(0xFFDC2626),
    primaryGradient = Brush.horizontalGradient(listOf(ElectricBlue, IndigoAccent, NeonViolet)),
    stageBackdrop = Color(0xFFDDE5F5)
)

val LocalEldoraxColors = staticCompositionLocalOf { DarkExtendedColors }
val LocalReduceMotion = staticCompositionLocalOf { false }

private val EldoraxDarkColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = Color.White,
    primaryContainer = SurfaceDarkElevated,
    onPrimaryContainer = SkyCyan,
    secondary = IndigoAccent,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF1E1B4B),
    onSecondaryContainer = Color(0xFFC7D2FE),
    tertiary = NeonViolet,
    onTertiary = Color.White,
    background = MidnightObsidian,
    onBackground = TextPrimaryDark,
    surface = SurfaceDarkPrimary,
    onSurface = TextPrimaryDark,
    surfaceVariant = SurfaceDarkElevated,
    onSurfaceVariant = TextSecondaryDark,
    outline = IndigoBorderStrongDark,
    outlineVariant = IndigoBorderDark,
    error = ErrorCoral,
    onError = Color.White
)

private val EldoraxLightColorScheme = lightColorScheme(
    primary = ElectricBlue,
    onPrimary = Color.White,
    primaryContainer = SurfaceLightElevated,
    onPrimaryContainer = ElectricBlue,
    secondary = IndigoAccent,
    onSecondary = Color.White,
    secondaryContainer = SurfaceLightHighest,
    onSecondaryContainer = Color(0xFF312E81),
    tertiary = NeonViolet,
    onTertiary = Color.White,
    background = LightCanvas,
    onBackground = TextPrimaryLight,
    surface = SurfaceLightPrimary,
    onSurface = TextPrimaryLight,
    surfaceVariant = SurfaceLightElevated,
    onSurfaceVariant = TextSecondaryLight,
    outline = IndigoBorderStrongLight,
    outlineVariant = IndigoBorderLight,
    error = Color(0xFFDC2626),
    onError = Color.White
)

val EldoraxShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun EldoraxPlusTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    reduceMotion: Boolean = false,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.AUTO -> isSystemInDarkTheme()
    }
    val colorScheme = if (isDark) EldoraxDarkColorScheme else EldoraxLightColorScheme
    val extended = if (isDark) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(
        LocalEldoraxColors provides extended,
        LocalReduceMotion provides reduceMotion
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = EldoraxTypography,
            shapes = EldoraxShapes,
            content = content
        )
    }
}
