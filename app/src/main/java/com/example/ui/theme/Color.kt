package com.example.ui.theme

import androidx.compose.ui.graphics.Color

val OledBlack = Color(0xFF000000)
val ObsidianGlass = Color(0xB30A0C10)
val ObsidianGlassSolid = Color(0xFF0A0C10)
val ObsidianSurface = Color(0xFF0D1016)
val ObsidianSurfaceHigh = Color(0xFF141922)
val ObsidianBorderMuted = Color(0x33FFFFFF)

val NeonGreen = Color(0xFF00FF66)
val NeonRed = Color(0xFFFF3B5C)
val NeonCyan = Color(0xFF00F0FF)
val NeonPurple = Color(0xFFB026FF)
val NeonAmber = Color(0xFFFFB020)
val NeonSky = Color(0xFF38BDF8)

val TextPrimary = Color(0xFFF3F6FA)
val TextSecondary = Color(0xFF94A3B8)
val TextMuted = Color(0xFF64748B)

fun neonColorForHex(hex: String): Color =
    when (hex.trim().uppercase()) {
        "#00FF66", "GREEN" -> NeonGreen
        "#FF3B5C", "RED" -> NeonRed
        "#00F0FF", "CYAN" -> NeonCyan
        "#B026FF", "PURPLE" -> NeonPurple
        "#FFB020", "AMBER" -> NeonAmber
        "#38BDF8", "SKY" -> NeonSky
        else -> runCatching {
            Color(android.graphics.Color.parseColor(hex))
        }.getOrDefault(NeonCyan)
    }

val NeonPaletteHexes = listOf(
    "#00FF66",
    "#00F0FF",
    "#FF3B5C",
    "#B026FF",
    "#FFB020",
    "#38BDF8"
)
