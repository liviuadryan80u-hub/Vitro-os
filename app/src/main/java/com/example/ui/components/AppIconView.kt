package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.IconStyle
import com.example.launcher.InstalledApp
import com.example.ui.theme.LocalGlassConfig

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
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val glass = LocalGlassConfig.current

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                }
            )
            .padding(horizontal = 4.dp, vertical = 6.dp),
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
                preRendered = app.iconBitmap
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
            Spacer(Modifier.height(5.dp))
            Text(
                text = app.label,
                style = MaterialTheme.typography.labelMedium,
                color = if (glass.isDarkGlass) Color.White.copy(alpha = 0.92f) else MaterialTheme.colorScheme.onBackground,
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
    preRendered: ImageBitmap? = null
) {
    val glass = LocalGlassConfig.current
    val bitmap = preRendered ?: remember(drawable) { drawable?.toSafeBitmap(144)?.asImageBitmap() }
    val shape = when (iconStyle) {
        IconStyle.LIQUID_GLASS -> RoundedCornerShape(size * 0.30f)
        IconStyle.FROSTED_MONO -> RoundedCornerShape(50)
        IconStyle.VIVID_SQUIRCLE -> RoundedCornerShape(size * 0.26f)
        IconStyle.MINIMAL_OUTLINE -> RoundedCornerShape(size * 0.32f)
    }

    val colorFilter = remember(iconStyle) {
        when (iconStyle) {
            IconStyle.FROSTED_MONO -> {
                val matrix = ColorMatrix().apply { setToSaturation(0.15f) }
                ColorFilter.colorMatrix(matrix)
            }
            else -> null
        }
    }

    val frameModifier = when (iconStyle) {
        IconStyle.LIQUID_GLASS -> Modifier
            .background(
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = if (glass.isDarkGlass) 0.18f else 0.72f),
                        glass.accent.copy(alpha = if (glass.isDarkGlass) 0.14f else 0.12f)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = if (glass.isDarkGlass) 0.52f else 0.90f),
                        glass.accent.copy(alpha = 0.30f)
                    )
                ),
                shape = shape
            )
            .padding(if (bitmap != null) 2.5.dp else 0.dp)
        IconStyle.FROSTED_MONO -> Modifier
            .background(MaterialTheme.colorScheme.surface.copy(alpha = if (glass.isDarkGlass) 0.38f else 0.58f))
            .border(1.dp, glass.accent.copy(alpha = 0.40f), shape)
            .padding(if (bitmap != null) 4.dp else 0.dp)
        IconStyle.VIVID_SQUIRCLE -> Modifier
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.12f))
        IconStyle.MINIMAL_OUTLINE -> Modifier
            .background(Color.Transparent)
            .border(1.25.dp, MaterialTheme.colorScheme.onBackground.copy(alpha = 0.45f), shape)
            .padding(if (bitmap != null) 4.dp else 0.dp)
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .then(frameModifier),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = label,
                contentScale = ContentScale.Crop,
                colorFilter = colorFilter,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape)
            )
        } else {
            Text(
                text = label.take(1).uppercase(),
                style = MaterialTheme.typography.titleLarge,
                color = glass.accent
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
