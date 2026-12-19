package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class JarvisExtendedColors(
    val cyanGlow: Color = HoloCyan,
    val cyanBright: Color = HoloCyanBright,
    val azure: Color = ElectricAzure,
    val surfaceGlass: Color = SurfaceGlass,
    val surfaceGlassElevated: Color = SurfaceGlassElevated,
    val borderSubtle: Color = BorderSubtle,
    val borderActive: Color = BorderActive,
    val statusActive: Color = SignalActive,
    val statusStandby: Color = SignalStandby,
    val statusAlert: Color = SignalAlert,
    val textMuted: Color = TextMuted,
    val voidBackground: Color = ObsidianVoid
)

val LocalJarvisColors = staticCompositionLocalOf { JarvisExtendedColors() }

private val JarvisColorScheme = darkColorScheme(
    primary = HoloCyan,
    onPrimary = ObsidianVoid,
    primaryContainer = AzureDeep,
    onPrimaryContainer = IceWhite,
    secondary = ElectricAzure,
    onSecondary = ObsidianVoid,
    secondaryContainer = SurfaceGlassElevated,
    onSecondaryContainer = TextPrimary,
    tertiary = HoloCyanBright,
    onTertiary = ObsidianVoid,
    background = ObsidianVoid,
    onBackground = TextPrimary,
    surface = ObsidianDeep,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceGlass,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianVoid,
    surfaceContainerLow = ObsidianDeep,
    surfaceContainer = SurfaceGlass,
    surfaceContainerHigh = SurfaceGlassElevated,
    surfaceContainerHighest = SurfaceGlassHigh,
    outline = BorderSubtle,
    outlineVariant = BorderSubtle.copy(alpha = 0.6f),
    error = SignalAlert,
    onError = ObsidianVoid,
    errorContainer = Color(0xFF3B101A),
    onErrorContainer = Color(0xFFFFD6DC)
)

private val JarvisShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun JarvisTheme(
    isArabic: Boolean = false,
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalJarvisColors provides JarvisExtendedColors()) {
        MaterialTheme(
            colorScheme = JarvisColorScheme,
            typography = jarvisTypography(isArabic = isArabic),
            shapes = JarvisShapes,
            content = content
        )
    }
}

object JarvisThemeTokens {
    val colors: JarvisExtendedColors
        @Composable get() = LocalJarvisColors.current
}
