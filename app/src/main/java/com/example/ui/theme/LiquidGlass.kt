package com.example.ui.theme

import android.net.Uri
import android.os.Build
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R

/**
 * Adaptive atmospheric Liquid Glass backdrop with optional subtle blur and prism aura.
 * Battery saver mode disables blur and continuous shimmer animations automatically.
 */
@Composable
fun LiquidGlassBackdrop(
    modifier: Modifier = Modifier,
    darkenForOverlay: Boolean = false
) {
    val glass = LocalGlassConfig.current
    val useNightBackdrop = when {
        !glass.isDarkGlass -> false
        glass.backdropPreset == "OBSIDIAN_NIGHT" -> true
        glass.backdropPreset == "AURORA_DAY" -> false
        else -> glass.isDarkGlass
    }
    val fallbackRes = if (useNightBackdrop) R.drawable.img_glass_night else R.drawable.img_glass_day
    val model: Any = remember(glass.backdropPreset, glass.customWallpaperUri, fallbackRes) {
        if (glass.backdropPreset == "CUSTOM" && glass.customWallpaperUri.isNotBlank()) {
            Uri.parse(glass.customWallpaperUri)
        } else {
            fallbackRes
        }
    }
    val fallbackPainter = painterResource(fallbackRes)

    // Lightweight drift offset only when battery saver is OFF
    val shimmerFraction = if (!glass.batterySaverGlass) {
        val transition = rememberInfiniteTransition(label = "liquid_aura")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 14000, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "aura_phase"
        )
        value
    } else {
        0.5f
    }

    val blurModifier = if (darkenForOverlay && !glass.batterySaverGlass && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && glass.blurIntensity > 0) {
        Modifier.blur(radius = glass.blurIntensity.coerceIn(0, 32).dp, edgeTreatment = BlurredEdgeTreatment.Rectangle)
    } else {
        Modifier
    }

    val accent = glass.accent
    val secondaryAura = if (glass.isDarkGlass) Color(0xFF818CF8) else Color(0xFF38BDF8)
    val scrimBase = when {
        !glass.isDarkGlass && darkenForOverlay -> Color(0xFFF3F7FF)
        glass.useLightTextOnWallpaper -> GlassScrimNight
        else -> GlassScrimDay
    }
    val scrimAlpha = if (darkenForOverlay) {
        if (glass.isDarkGlass) 0.74f else 0.62f
    } else if (glass.hasCustomWallpaper) {
        glass.wallpaperDimAlpha.coerceIn(0.04f, 0.65f)
    } else {
        if (glass.isDarkGlass) 0.22f else 0.06f
    }

    val primaryColors = remember(accent, glass.isDarkGlass) {
        listOf(
            accent.copy(alpha = if (glass.isDarkGlass) 0.20f else 0.12f),
            Color.Transparent
        )
    }
    val secondaryColors = remember(secondaryAura, glass.isDarkGlass) {
        listOf(
            secondaryAura.copy(alpha = if (glass.isDarkGlass) 0.14f else 0.09f),
            Color.Transparent
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(if (glass.isDarkGlass) ObsidianBg else Color.White)
    ) {
        AsyncImage(
            model = model,
            contentDescription = null,
            placeholder = fallbackPainter,
            error = fallbackPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .then(blurModifier)
        )

        // Dual animated liquid prism refraction wash (disabled automatically in ECO mode)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val primaryCenter = Offset(
                        x = size.width * (0.18f + 0.54f * shimmerFraction),
                        y = size.height * (0.16f + 0.10f * shimmerFraction)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = primaryColors,
                            center = primaryCenter,
                            radius = size.width * 0.88f
                        ),
                        radius = size.width * 0.88f,
                        center = primaryCenter
                    )
                    if (!glass.batterySaverGlass) {
                        val secondaryCenter = Offset(
                            x = size.width * (0.86f - 0.50f * shimmerFraction),
                            y = size.height * (0.78f - 0.14f * shimmerFraction)
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = secondaryColors,
                                center = secondaryCenter,
                                radius = size.width * 0.76f
                            ),
                            radius = size.width * 0.76f,
                            center = secondaryCenter
                        )
                    }
                    if (glass.hasCustomWallpaper && !darkenForOverlay) {
                        // Gentle vertical gradient vignette keeps clock & bottom dock crisp while letting the center image shine
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    scrimBase.copy(alpha = (scrimAlpha + 0.12f).coerceAtMost(0.75f)),
                                    scrimBase.copy(alpha = (scrimAlpha * 0.55f).coerceAtLeast(0.02f)),
                                    scrimBase.copy(alpha = (scrimAlpha + 0.14f).coerceAtMost(0.75f))
                                )
                            )
                        )
                    } else {
                        drawRect(color = scrimBase.copy(alpha = scrimAlpha))
                    }
                }
        )
    }
}

/**
 * Tactile translucent Liquid Glass card with directional specular rim highlight.
 * In Day Mode uses crystal-clear white translucent glass with crisp white specular edges;
 * supports opaqueOverlay for floating dropdown panels.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    borderWidth: Dp = 1.1.dp,
    elevatedAlphaBoost: Float = 0f,
    tintColor: Color? = null,
    opaqueOverlay: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val glass = LocalGlassConfig.current
    val neutralBase = if (glass.isDarkGlass) GlassFillNight else Color.White
    val blendedBase = remember(neutralBase, tintColor, glass.isDarkGlass, opaqueOverlay) {
        if (tintColor == null) {
            neutralBase
        } else if (!glass.isDarkGlass) {
            val tintStrength = if (opaqueOverlay) 0.04f else (tintColor.alpha * 0.25f).coerceIn(0.04f, 0.12f)
            lerp(neutralBase, tintColor.copy(alpha = 1f), tintStrength)
        } else {
            val tintStrength = if (opaqueOverlay) 0.10f else tintColor.alpha.coerceIn(0.12f, 0.34f)
            lerp(neutralBase, tintColor.copy(alpha = 1f), tintStrength)
        }
    }

    val effectiveAlpha = when {
        opaqueOverlay -> if (glass.isDarkGlass) 0.96f else 0.94f
        !glass.isDarkGlass && glass.hasCustomWallpaper ->
            // Strong frosted white over busy wallpapers keeps colors glowing while dark ink stays crystal clear
            (glass.glassOpacity * 0.32f + elevatedAlphaBoost + 0.50f).coerceIn(0.62f, 0.80f)
        !glass.isDarkGlass ->
            // Over a Day/light default backdrop, crystal-white glass stays genuinely airy and transparent
            (glass.glassOpacity * 0.28f + elevatedAlphaBoost + 0.18f).coerceIn(0.24f, 0.44f)
        glass.hasCustomWallpaper -> (glass.glassOpacity + elevatedAlphaBoost + 0.10f).coerceIn(0.66f, 0.90f)
        else -> (glass.glassOpacity + elevatedAlphaBoost + 0.04f).coerceIn(0.52f, 0.88f)
    }

    val rimTop = if (glass.isDarkGlass) GlassRimDarkTop else GlassRimLightTop
    val rimBottom = if (glass.isDarkGlass) GlassRimDarkBottom else GlassRimLightBottom

    val fillBrush = remember(blendedBase, effectiveAlpha, glass.accent, glass.isDarkGlass, glass.hasCustomWallpaper, opaqueOverlay) {
        if (glass.isDarkGlass) {
            val midAlpha = if (opaqueOverlay) 0.95f else (effectiveAlpha - 0.02f).coerceAtLeast(0.50f)
            val tailColor = lerp(blendedBase, glass.accent, 0.09f)
            val tailAlpha = if (opaqueOverlay) 0.94f else (effectiveAlpha - 0.03f).coerceAtLeast(0.48f)
            Brush.linearGradient(
                colors = listOf(
                    blendedBase.copy(alpha = effectiveAlpha),
                    blendedBase.copy(alpha = midAlpha),
                    tailColor.copy(alpha = tailAlpha)
                )
            )
        } else {
            val midFactor = if (glass.hasCustomWallpaper) 0.88f else 0.72f
            val tailFactor = if (glass.hasCustomWallpaper) 0.95f else 0.86f
            val midAlpha = if (opaqueOverlay) 0.92f else (effectiveAlpha * midFactor).coerceAtLeast(0.18f)
            val tailAlpha = if (opaqueOverlay) 0.94f else (effectiveAlpha * tailFactor).coerceAtLeast(0.22f)
            Brush.linearGradient(
                colors = listOf(
                    blendedBase.copy(alpha = effectiveAlpha),
                    blendedBase.copy(alpha = midAlpha),
                    blendedBase.copy(alpha = tailAlpha)
                )
            )
        }
    }

    val rimBrush = remember(rimTop, rimBottom, glass.accent, glass.isDarkGlass, opaqueOverlay) {
        if (glass.isDarkGlass) {
            Brush.linearGradient(
                colors = listOf(
                    rimTop.copy(alpha = 0.65f),
                    glass.accent.copy(alpha = if (opaqueOverlay) 0.42f else 0.30f),
                    rimBottom
                )
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.95f),
                    Color.White.copy(alpha = 0.52f),
                    Color.White.copy(alpha = 0.82f)
                )
            )
        }
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(fillBrush)
            .border(width = borderWidth, brush = rimBrush, shape = shape)
    ) {
        val boxScope = this
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
            boxScope.content()
        }
    }
}

@Composable
fun GlassPillSurface(
    modifier: Modifier = Modifier,
    tintColor: Color = MaterialTheme.colorScheme.primary,
    content: @Composable BoxScope.() -> Unit
) {
    GlassSurface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        elevatedAlphaBoost = 0.08f,
        tintColor = tintColor.copy(alpha = 0.18f),
        content = content
    )
}
