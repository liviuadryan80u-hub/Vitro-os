package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Adaptive Night Glass (Obsidian & Bioluminescent Prism)
val ObsidianBg = Color(0xFF070B14)
val ObsidianSurface = Color(0xFF101829)
val ObsidianSurfaceVariant = Color(0xFF1A253C)
val CyanGlow = Color(0xFF38BDF8)
val IndigoPrism = Color(0xFF818CF8)
val EmeraldPulse = Color(0xFF34D399)
val OpalCoral = Color(0xFFFB7185)
val AmberWarm = Color(0xFFFBBF24)
val NightTextPrimary = Color(0xFFF1F5F9)
val NightTextSecondary = Color(0xFFCBD5E1)
val NightOutline = Color(0xFF334155)

// Adaptive Day Glass (Pure White Frosted Glass & Glacial Ink)
val FrostBg = Color(0xFFF6F9FF)
val FrostSurface = Color(0xFFFFFFFF)
val FrostSurfaceVariant = Color(0xFFF0F5FC)
val CobaltGlacial = Color(0xFF1D4ED8)
val CyanCrystal = Color(0xFF0E7490)
val TealFresh = Color(0xFF047857)
val CoralSoft = Color(0xFFBE123C)
val DayTextPrimary = Color(0xFF0B1220)
val DayTextSecondary = Color(0xFF141E30)
val DayOutline = Color(0x99FFFFFF)

// Liquid Glass Overlay Helpers
val GlassRimLightTop = Color(0xFAFFFFFF)
val GlassRimLightBottom = Color(0x99FFFFFF)
val GlassRimDarkTop = Color(0x5CFFFFFF)
val GlassRimDarkBottom = Color(0x1FFFFFFF)

val GlassFillDay = Color(0xFFFFFFFF)
val GlassFillNight = Color(0xFF101829)
val GlassScrimDay = Color(0x2EF5F9FF)
val GlassScrimNight = Color(0x8A04070E)

fun ensureDayContrastAccent(color: Color): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(
        android.graphics.Color.argb(
            255,
            (color.red * 255f).toInt().coerceIn(0, 255),
            (color.green * 255f).toInt().coerceIn(0, 255),
            (color.blue * 255f).toInt().coerceIn(0, 255)
        ),
        hsv
    )
    val r = color.red.toDouble()
    val g = color.green.toDouble()
    val b = color.blue.toDouble()
    val lum = 0.2126 * r + 0.7152 * g + 0.0722 * b
    if (lum <= 0.36) return color
    // Darken bright/pastel accents (e.g., CyanGlow #38BDF8) for crisp contrast on luminous frosted white
    hsv[1] = (hsv[1].coerceAtLeast(0.68f)).coerceAtMost(0.95f)
    hsv[2] = (hsv[2] * 0.62f).coerceIn(0.38f, 0.62f)
    val packed = android.graphics.Color.HSVToColor(hsv)
    return Color(packed)
}

fun parseHexColor(hex: String, fallback: Color = CyanGlow): Color {
    return try {
        val clean = hex.removePrefix("#")
        if (clean.length == 6) {
            Color(("FF$clean").toLong(16))
        } else {
            fallback
        }
    } catch (_: Exception) {
        fallback
    }
}

