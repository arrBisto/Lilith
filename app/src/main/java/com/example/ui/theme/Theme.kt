package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LilithColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = OledBlack,
    primaryContainer = ObsidianSurfaceHigh,
    onPrimaryContainer = NeonCyan,
    secondary = NeonGreen,
    onSecondary = OledBlack,
    secondaryContainer = ObsidianSurfaceHigh,
    onSecondaryContainer = NeonGreen,
    tertiary = NeonPurple,
    onTertiary = OledBlack,
    background = OledBlack,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = TextSecondary,
    error = NeonRed,
    onError = OledBlack,
    outline = ObsidianBorderMuted
)

private val LilithShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun LilithTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = LilithColorScheme,
        typography = LilithTypography,
        shapes = LilithShapes,
        content = content
    )
}
