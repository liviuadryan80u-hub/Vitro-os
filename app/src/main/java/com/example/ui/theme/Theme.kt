package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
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
data class GlassVisualConfig(
    val isDarkGlass: Boolean = true,
    val accent: Color = CyanGlow,
    val accentText: Color = Color(0xFFBAE6FD),
    val glassOpacity: Float = 0.36f,
    val blurIntensity: Int = 18,
    val batterySaverGlass: Boolean = false,
    val backdropPreset: String = "AUTO",
    val customWallpaperUri: String = "",
    val customWallpaperIsDark: Boolean = true,
    val wallpaperDimAlpha: Float = 0.24f
) {
    val hasCustomWallpaper: Boolean
        get() = customWallpaperUri.isNotBlank()

    val useLightTextOnWallpaper: Boolean
        get() = when {
            hasCustomWallpaper -> customWallpaperIsDark
            !isDarkGlass -> false
            backdropPreset == "OBSIDIAN_NIGHT" -> true
            backdropPreset == "AURORA_DAY" -> false
            else -> isDarkGlass
        }
}

val LocalGlassConfig = staticCompositionLocalOf { GlassVisualConfig() }
val LocalInsideOverlay = staticCompositionLocalOf { false }

private val VitroShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(30.dp)
)

@Composable
fun VitroOSTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    accentColor: Color = if (darkTheme) CyanGlow else CobaltGlacial,
    glassOpacity: Float = if (darkTheme) 0.44f else 0.34f,
    blurIntensity: Int = 18,
    batterySaverGlass: Boolean = false,
    backdropPreset: String = "AUTO",
    customWallpaperUri: String = "",
    customWallpaperIsDark: Boolean = true,
    wallpaperDimAlpha: Float = 0.24f,
    content: @Composable () -> Unit
) {
    val resolvedAccent = if (darkTheme) accentColor else ensureDayContrastAccent(accentColor)
    val resolvedAccentText = readableAccentOnGlass(accentColor, isDarkGlass = darkTheme)
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = resolvedAccent,
            onPrimary = ObsidianBg,
            secondary = IndigoPrism,
            onSecondary = NightTextPrimary,
            tertiary = EmeraldPulse,
            error = OpalCoral,
            background = ObsidianBg,
            onBackground = Color(0xFFF8FAFC),
            surface = ObsidianSurface,
            onSurface = Color(0xFFF8FAFC),
            surfaceVariant = ObsidianSurfaceVariant,
            onSurfaceVariant = Color(0xFFE2E8F0),
            outline = NightOutline
        )
    } else {
        lightColorScheme(
            primary = resolvedAccent,
            onPrimary = FrostSurface,
            secondary = CyanCrystal,
            onSecondary = FrostSurface,
            tertiary = TealFresh,
            error = CoralSoft,
            background = FrostBg,
            onBackground = DayTextPrimary,
            surface = FrostSurface,
            onSurface = DayTextPrimary,
            surfaceVariant = FrostSurfaceVariant,
            onSurfaceVariant = DayTextSecondary,
            outline = DayOutline
        )
    }

    val glassConfig = GlassVisualConfig(
        isDarkGlass = darkTheme,
        accent = resolvedAccent,
        accentText = resolvedAccentText,
        glassOpacity = glassOpacity.coerceIn(0.14f, 0.90f),
        blurIntensity = if (batterySaverGlass) 0 else blurIntensity.coerceIn(0, 28),
        batterySaverGlass = batterySaverGlass,
        backdropPreset = backdropPreset,
        customWallpaperUri = customWallpaperUri,
        customWallpaperIsDark = customWallpaperIsDark,
        wallpaperDimAlpha = wallpaperDimAlpha.coerceIn(0f, 0.65f)
    )

    CompositionLocalProvider(LocalGlassConfig provides glassConfig) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = VitroTypography,
            shapes = VitroShapes
        ) {
            CompositionLocalProvider(LocalContentColor provides colorScheme.onBackground) {
                content()
            }
        }
    }
}
