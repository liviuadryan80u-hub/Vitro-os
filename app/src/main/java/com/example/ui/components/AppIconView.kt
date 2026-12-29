package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.IconStyle
import com.example.launcher.InstalledApp
import com.example.ui.theme.DayTextPrimary
import com.example.ui.theme.LocalGlassConfig
import com.example.ui.theme.LocalInsideOverlay

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppIconItem(
    app: InstalledApp,
    iconStyle: IconStyle,
    iconSize: Dp,
    showLabel: Boolean,
    showBadge: Boolean,
    locked: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    enablePointerClick: Boolean = true
) {
    val haptics = LocalHapticFeedback.current
    val glass = LocalGlassConfig.current

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .then(
                if (enablePointerClick) {
                    Modifier.combinedClickable(
                        onClick = onClick,
                        onLongClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onLongClick()
                        }
                    )
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 3.dp, vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(iconSize),
            contentAlignment = Alignment.Center
        ) {
            StyledAppIcon(
                drawable = app.icon,
                label = app.label,
                iconStyle = iconStyle,
                size = iconSize,
                preRendered = app.iconBitmap,
                foregroundBitmap = app.foregroundBitmap,
                monochromeBitmap = app.monochromeBitmap,
                isLightForeground = app.isLightForeground
            )

            if (showBadge && app.notificationCount > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 3.dp, y = (-3).dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.error)
                        .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (app.notificationCount > 9) "9+" else app.notificationCount.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White
                    )
                }
            }

            if (locked) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 2.dp, y = 2.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.9f))
                        .border(1.dp, glass.accent, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "Aplicație blocată",
                        tint = glass.accent,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
        }

        if (showLabel) {
            Spacer(Modifier.height(4.dp))
            val insideOverlay = LocalInsideOverlay.current
            val useLightText = if (insideOverlay) glass.isDarkGlass else glass.useLightTextOnWallpaper
            val labelShadow = Shadow(
                color = if (useLightText) Color.Black.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.65f),
                offset = Offset(0f, 1.5f),
                blurRadius = 5f
            )
            Text(
                text = app.label,
                style = MaterialTheme.typography.labelMedium.copy(shadow = labelShadow),
                color = if (useLightText) Color.White.copy(alpha = 0.96f) else DayTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 76.dp)
            )
        }
    }
}

@Composable
fun StyledAppIcon(
    drawable: Drawable?,
    label: String,
    iconStyle: IconStyle,
    size: Dp,
    modifier: Modifier = Modifier,
    preRendered: ImageBitmap? = null,
    foregroundBitmap: ImageBitmap? = null,
    monochromeBitmap: ImageBitmap? = null,
    isLightForeground: Boolean = false
) {
    val glass = LocalGlassConfig.current
    val fallbackFull = preRendered ?: remember(drawable) { drawable?.toSafeBitmap(128)?.asImageBitmap() }
    val activeBitmap = when (iconStyle) {
        IconStyle.LIQUID_GLASS -> {
            if (!glass.isDarkGlass && isLightForeground && fallbackFull != null) {
                fallbackFull
            } else {
                foregroundBitmap ?: fallbackFull
            }
        }
        IconStyle.FROSTED_MONO -> monochromeBitmap ?: foregroundBitmap ?: fallbackFull
        IconStyle.VIVID_SQUIRCLE -> fallbackFull
        IconStyle.MINIMAL_OUTLINE -> monochromeBitmap ?: foregroundBitmap ?: fallbackFull
    }

    val shape = RoundedCornerShape(size * 0.27f)
    val innerGlyphShape = RoundedCornerShape(size * 0.20f)
    val isGlassTile = iconStyle == IconStyle.LIQUID_GLASS || iconStyle == IconStyle.FROSTED_MONO

    val rimBrush = remember(glass.isDarkGlass, glass.accent, iconStyle) {
        if (glass.isDarkGlass) {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.78f),
                    Color.White.copy(alpha = 0.16f),
                    if (iconStyle == IconStyle.FROSTED_MONO) Color.White.copy(alpha = 0.44f)
                    else glass.accent.copy(alpha = 0.46f)
                )
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.96f),
                    Color.White.copy(alpha = 0.48f),
                    Color.White.copy(alpha = 0.80f)
                )
            )
        }
    }

    val glassBodyBrush = remember(glass.isDarkGlass, glass.accent, iconStyle, glass.useLightTextOnWallpaper) {
        if (glass.isDarkGlass) {
            if (iconStyle == IconStyle.FROSTED_MONO) {
                Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.22f),
                        Color.White.copy(alpha = 0.08f),
                        Color.White.copy(alpha = 0.15f)
                    )
                )
            } else {
                Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.20f),
                        Color.White.copy(alpha = 0.07f),
                        glass.accent.copy(alpha = 0.18f)
                    )
                )
            }
        } else {
            val topA = if (glass.useLightTextOnWallpaper) 0.34f else 0.26f
            val midA = if (glass.useLightTextOnWallpaper) 0.18f else 0.11f
            val botA = if (glass.useLightTextOnWallpaper) 0.28f else 0.20f
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = topA),
                    Color.White.copy(alpha = midA),
                    Color.White.copy(alpha = botA)
                )
            )
        }
    }

    val glassTopSheenBrush = remember(glass.isDarkGlass) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = if (glass.isDarkGlass) 0.24f else 0.34f),
                Color.Transparent,
                Color.White.copy(alpha = if (glass.isDarkGlass) 0.08f else 0.14f)
            )
        )
    }

    val monoColorFilter = remember(iconStyle, monochromeBitmap, glass.isDarkGlass) {
        val isMonoStyle = iconStyle == IconStyle.FROSTED_MONO || iconStyle == IconStyle.MINIMAL_OUTLINE
        when {
            isMonoStyle && !glass.isDarkGlass && monochromeBitmap != null ->
                ColorFilter.tint(DayTextPrimary.copy(alpha = 0.86f), BlendMode.SrcIn)
            isMonoStyle && monochromeBitmap == null ->
                ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0.05f) })
            else -> null
        }
    }

    val frameModifier = when (iconStyle) {
        IconStyle.LIQUID_GLASS, IconStyle.FROSTED_MONO -> Modifier
            .background(glassBodyBrush)
            .border(width = 1.2.dp, brush = rimBrush, shape = shape)
        IconStyle.VIVID_SQUIRCLE -> Modifier
            .background(MaterialTheme.colorScheme.surface.copy(alpha = if (glass.isDarkGlass) 0.12f else 0.32f))
        IconStyle.MINIMAL_OUTLINE -> Modifier
            .background(MaterialTheme.colorScheme.surface.copy(alpha = if (glass.isDarkGlass) 0.08f else 0.28f))
            .border(1.25.dp, MaterialTheme.colorScheme.onBackground.copy(alpha = 0.48f), shape)
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .then(frameModifier),
        contentAlignment = Alignment.Center
    ) {
        if (activeBitmap != null) {
            val innerPadding = when (iconStyle) {
                IconStyle.LIQUID_GLASS, IconStyle.FROSTED_MONO -> size * 0.10f
                IconStyle.MINIMAL_OUTLINE -> size * 0.13f
                IconStyle.VIVID_SQUIRCLE -> 0.dp
            }
            val glyphAlpha = when (iconStyle) {
                IconStyle.FROSTED_MONO -> 0.90f
                IconStyle.LIQUID_GLASS -> 0.96f
                else -> 1.0f
            }
            Image(
                bitmap = activeBitmap,
                contentDescription = label,
                contentScale = ContentScale.Crop,
                colorFilter = monoColorFilter,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .clip(if (isGlassTile) innerGlyphShape else shape)
                    .alpha(glyphAlpha)
            )
        } else {
            Text(
                text = label.take(1).uppercase(),
                style = MaterialTheme.typography.titleLarge,
                color = if (iconStyle == IconStyle.FROSTED_MONO) {
                    if (glass.isDarkGlass) Color.White else DayTextPrimary
                } else glass.accent
            )
        }

        // Specular optical lens refraction wash on top of Liquid Glass & Clear Glass tiles
        if (isGlassTile) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(glassTopSheenBrush)
            )
        }
    }
}

private fun Drawable.toSafeBitmap(targetPx: Int): Bitmap? {
    return try {
        if (this is BitmapDrawable && bitmap != null && !bitmap.isRecycled) {
            bitmap
        } else {
            val w = if (intrinsicWidth > 0) intrinsicWidth.coerceAtMost(targetPx) else targetPx
            val h = if (intrinsicHeight > 0) intrinsicHeight.coerceAtMost(targetPx) else targetPx
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            setBounds(0, 0, canvas.width, canvas.height)
            draw(canvas)
            bmp
        }
    } catch (_: Exception) {
        null
    }
}
