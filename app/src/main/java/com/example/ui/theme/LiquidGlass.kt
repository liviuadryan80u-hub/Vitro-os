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
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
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
    val useNightBackdrop = when (glass.backdropPreset) {
        "OBSIDIAN_NIGHT" -> true
        "AURORA_DAY" -> false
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
    val previewPainter = if (LocalInspectionMode.current) painterResource(fallbackRes) else null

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

    val blurModifier = if (darkenForOverlay && !glass.batterySaverGlass && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.blur(radius = (glass.blurIntensity.coerceAtLeast(8) / 2).dp, edgeTreatment = BlurredEdgeTreatment.Rectangle)
    } else {
        Modifier
    }

    val accent = glass.accent
    val scrimBase = if (glass.isDarkGlass) GlassScrimNight else GlassScrimDay
    val scrimAlpha = if (darkenForOverlay) {
        if (glass.isDarkGlass) 0.72f else 0.70f
    } else {
        if (glass.isDarkGlass) 0.24f else 0.14f
    }

    Box(modifier = modifier.fillMaxSize()) {
        AsyncImage(
            model = model,
            contentDescription = null,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .then(blurModifier)
        )

        // Subtle animated liquid refraction wash (cached geometry math, low GPU overhead)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val center1 = Offset(
                        x = size.width * (0.2f + 0.5f * shimmerFraction),
                        y = size.height * (0.18f + 0.08f * shimmerFraction)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accent.copy(alpha = if (glass.isDarkGlass) 0.16f else 0.14f),
                                Color.Transparent
                            ),
                            center = center1,
                            radius = size.width * 0.85f
                        ),
                        radius = size.width * 0.85f,
                        center = center1
                    )
                    drawRect(color = scrimBase.copy(alpha = scrimAlpha))
                }
        )
    }
}

/**
 * Tactile translucent Liquid Glass card with directional specular rim highlight.
 */
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    borderWidth: Dp = 1.dp,
    elevatedAlphaBoost: Float = 0f,
    tintColor: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val glass = LocalGlassConfig.current
    val baseFill = tintColor ?: if (glass.isDarkGlass) GlassFillNight else GlassFillDay
    val effectiveAlpha = (glass.glassOpacity + elevatedAlphaBoost).coerceIn(0.16f, 0.90f)
    val rimTop = if (glass.isDarkGlass) GlassRimDarkTop else GlassRimLightTop
    val rimBottom = if (glass.isDarkGlass) GlassRimDarkBottom else GlassRimLightBottom

    val fillBrush = remember(baseFill, effectiveAlpha, glass.accent, glass.isDarkGlass) {
        Brush.linearGradient(
            colors = listOf(
                baseFill.copy(alpha = effectiveAlpha),
                baseFill.copy(alpha = (effectiveAlpha - 0.10f).coerceAtLeast(0.12f)),
                glass.accent.copy(alpha = if (glass.isDarkGlass) 0.09f else 0.07f)
            )
        )
    }

    val rimBrush = remember(rimTop, rimBottom, glass.accent) {
        Brush.linearGradient(
            colors = listOf(
                rimTop,
                glass.accent.copy(alpha = 0.24f),
                rimBottom
            )
        )
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(fillBrush)
            .border(width = borderWidth, brush = rimBrush, shape = shape),
        content = content
    )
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
