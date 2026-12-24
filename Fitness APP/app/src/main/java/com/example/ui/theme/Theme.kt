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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class PulseFitColors(
    val volt: Color,
    val onVolt: Color,
    val emerald: Color,
    val emeraldContainer: Color,
    val coral: Color,
    val coralContainer: Color,
    val hydration: Color,
    val hydrationContainer: Color,
    val amber: Color,
    val border: Color,
    val heroDarkSurface: Color,
    val heroOnDark: Color,
    val heroOnDarkMuted: Color,
)

private val LightPulseFitColors = PulseFitColors(
    volt = VoltLime,
    onVolt = Obsidian,
    emerald = EmeraldDeep,
    emeraldContainer = EmeraldSoft,
    coral = SolarCoral,
    coralContainer = SolarCoralSoft,
    hydration = GlacierBlue,
    hydrationContainer = GlacierBlueSoft,
    amber = AmberHeat,
    border = SubtleBorderLight,
    heroDarkSurface = Obsidian,
    heroOnDark = PureWhite,
    heroOnDarkMuted = TextDarkSecondary,
)

private val DarkPulseFitColors = PulseFitColors(
    volt = VoltLime,
    onVolt = Obsidian,
    emerald = VoltLime,
    emeraldContainer = Color(0xFF213115),
    coral = SolarCoral,
    coralContainer = Color(0xFF3A1E17),
    hydration = Color(0xFF54A8F7),
    hydrationContainer = Color(0xFF142B42),
    amber = AmberHeat,
    border = SubtleBorderDark,
    heroDarkSurface = ObsidianElevated,
    heroOnDark = PureWhite,
    heroOnDarkMuted = TextDarkSecondary,
)

val LocalPulseFitColors = staticCompositionLocalOf { LightPulseFitColors }

private val DarkColorScheme = darkColorScheme(
    primary = VoltLime,
    onPrimary = Obsidian,
    primaryContainer = Color(0xFF253517),
    onPrimaryContainer = VoltLime,
    secondary = EmeraldSoft,
    onSecondary = Obsidian,
    secondaryContainer = DarkCardElevated,
    onSecondaryContainer = TextDarkPrimary,
    tertiary = SolarCoral,
    onTertiary = Obsidian,
    background = DeepDarkBg,
    onBackground = TextDarkPrimary,
    surface = DarkCardBg,
    onSurface = TextDarkPrimary,
    surfaceVariant = DarkCardElevated,
    onSurfaceVariant = TextDarkSecondary,
    outline = SubtleBorderDark,
    error = ErrorDark,
    errorContainer = ErrorContainerDark,
)

private val LightColorScheme = lightColorScheme(
    primary = Obsidian,
    onPrimary = VoltLime,
    primaryContainer = EmeraldSoft,
    onPrimaryContainer = EmeraldDeep,
    secondary = EmeraldDeep,
    onSecondary = PureWhite,
    secondaryContainer = SoftMist,
    onSecondaryContainer = TextLightPrimary,
    tertiary = SolarCoral,
    onTertiary = PureWhite,
    background = AlabasterBg,
    onBackground = TextLightPrimary,
    surface = PureWhite,
    onSurface = TextLightPrimary,
    surfaceVariant = SoftMist,
    onSurfaceVariant = TextLightSecondary,
    outline = SubtleBorderLight,
    error = ErrorLight,
    errorContainer = ErrorContainerLight,
)

val PulseFitShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
}

@Composable
fun PulseFitTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkPulseFitColors else LightPulseFitColors

    CompositionLocalProvider(LocalPulseFitColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = PulseFitShapes,
            content = content,
        )
    }
}

object PulseFitThemeExtras {
    val colors: PulseFitColors
        @Composable get() = LocalPulseFitColors.current
}
