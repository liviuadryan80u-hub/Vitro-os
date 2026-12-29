package com.example.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.launcher.DeviceStatus
import com.example.launcher.LiveNotificationItem
import com.example.launcher.LiveTimerItem
import com.example.launcher.MediaTrackState
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.LocalGlassConfig
import kotlinx.coroutines.delay
import kotlin.math.abs

/**
 * Compact Dynamic Island-inspired Liquid Glass Pill centered cleanly inside the top bar.
 * Shows live Timer/Chronometer, active Media playback (with equalizer animation), or Notifications.
 */
@Composable
fun GlassPillBar(
    mediaState: MediaTrackState,
    @Suppress("UNUSED_PARAMETER") deviceStatus: DeviceStatus,
    notifications: List<LiveNotificationItem>,
    liveTimers: List<LiveTimerItem> = emptyList(),
    @Suppress("UNUSED_PARAMETER") torchOn: Boolean,
    onMediaPlayPause: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onMediaNext: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onToggleTorch: () -> Unit,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasMedia = mediaState.hasActiveController
    val hasTimers = liveTimers.isNotEmpty()
    if (notifications.isEmpty() && !hasMedia && !hasTimers) return

    val glass = LocalGlassConfig.current
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(hasTimers) {
        if (hasTimers) {
            while (true) {
                nowMs = System.currentTimeMillis()
                delay(1_000L)
            }
        }
    }

    val firstTimer = liveTimers.firstOrNull()
    val showMediaPriority = !hasTimers && hasMedia && (mediaState.isPlaying || notifications.isEmpty())

    val compactText = when {
        firstTimer != null -> {
            val formatted = formatTimerDuration(firstTimer, nowMs)
            if (notifications.isNotEmpty()) "$formatted • ${notifications.size} not."
            else "$formatted • ${firstTimer.title}"
        }
        showMediaPriority -> {
            val title = mediaState.title.ifBlank { mediaState.artist }
            if (notifications.isNotEmpty()) "$title • ${notifications.size}"
            else title
        }
        notifications.size == 1 -> {
            val latest = notifications.first()
            "${latest.appName}: ${latest.title.ifBlank { latest.text }}"
        }
        else -> {
            val latest = notifications.first()
            "${notifications.size} notificări • ${latest.appName}"
        }
    }

    GlassSurface(
        shape = RoundedCornerShape(50),
        elevatedAlphaBoost = if (expanded) 0.14f else 0.08f,
        tintColor = if (glass.isDarkGlass) glass.accent.copy(alpha = 0.26f) else androidx.compose.ui.graphics.Color.White,
        modifier = modifier
            .widthIn(max = 216.dp)
            .clickable(onClick = onToggleExpanded)
            .testTag("home_glass_pill")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            when {
                firstTimer != null -> {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.tertiary)
                    )
                    Spacer(Modifier.width(5.dp))
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = null,
                        tint = glass.accent,
                        modifier = Modifier.size(14.dp)
                    )
                }
                showMediaPriority -> {
                    if (mediaState.isPlaying) {
                        LiveEqualizerBars(color = glass.accent)
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = glass.accent,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                else -> {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(glass.accent)
                    )
                    Spacer(Modifier.width(5.dp))
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = glass.accent,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
            Spacer(Modifier.width(6.dp))
            Text(
                text = compactText,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (showMediaPriority && !expanded) {
                Spacer(Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(glass.accent.copy(alpha = 0.24f))
                        .clickable(onClick = onMediaPlayPause),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (mediaState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (mediaState.isPlaying) "Pauză media" else "Redare media",
                        tint = glass.accent,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveEqualizerBars(color: androidx.compose.ui.graphics.Color) {
    val transition = rememberInfiniteTransition(label = "pill_eq")
    val bar1 by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
        label = "eq1"
    )
    val bar2 by transition.animateFloat(
        initialValue = 0.95f,
        targetValue = 0.30f,
        animationSpec = infiniteRepeatable(tween(360), RepeatMode.Reverse),
        label = "eq2"
    )
    val bar3 by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.90f,
        animationSpec = infiniteRepeatable(tween(500), RepeatMode.Reverse),
        label = "eq3"
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.height(14.dp)
    ) {
        listOf(bar1, bar2, bar3).forEach { frac ->
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .height((13f * frac).dp)
                    .clip(RoundedCornerShape(50))
                    .background(color)
            )
        }
    }
}

/**
 * Floating expanded Live Island panel rendered beneath the top bar with opaque frost,
 * showing live Timers, live Media player controls, and active Notifications.
 */
@Composable
fun GlassPillExpandedCard(
    notifications: List<LiveNotificationItem>,
    liveTimers: List<LiveTimerItem> = emptyList(),
    mediaState: MediaTrackState = MediaTrackState(),
    onMediaPlayPause: () -> Unit = {},
    onMediaPrev: () -> Unit = {},
    onMediaNext: () -> Unit = {},
    onOpenNotificationApp: (String) -> Unit,
    onDismissNotification: (String) -> Unit = {},
    onClearAllNotifications: () -> Unit = {},
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (notifications.isEmpty() && liveTimers.isEmpty() && !mediaState.hasActiveController) return
    val glass = LocalGlassConfig.current

    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(liveTimers.isNotEmpty()) {
        if (liveTimers.isNotEmpty()) {
            while (true) {
                nowMs = System.currentTimeMillis()
                delay(1_000L)
            }
        }
    }

    GlassSurface(
        shape = RoundedCornerShape(24.dp),
        borderWidth = 1.2.dp,
        elevatedAlphaBoost = 0.36f,
        opaqueOverlay = true,
        tintColor = MaterialTheme.colorScheme.surface,
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_glass_pill_expanded")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = when {
                            liveTimers.isNotEmpty() -> Icons.Rounded.Timer
                            mediaState.isPlaying -> Icons.Rounded.GraphicEq
                            else -> Icons.Rounded.NotificationsActive
                        },
                        contentDescription = null,
                        tint = glass.accent,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = when {
                            notifications.isNotEmpty() -> "${notifications.size} notificări active"
                            liveTimers.isNotEmpty() -> "Activitate live"
                            else -> "Redare media activă"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = glass.accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (notifications.any { it.clearable }) {
                        Text(
                            text = "Șterge tot",
                            style = MaterialTheme.typography.labelMedium,
                            color = glass.accent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { onClearAllNotifications() }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("pill_clear_all_notifications")
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Restrânge panoul",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Active live timers / chronometers
            liveTimers.take(2).forEach { timer ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(glass.accent.copy(alpha = 0.12f))
                        .clickable {
                            onDismiss()
                            onOpenNotificationApp(timer.packageName)
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = null,
                        tint = glass.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = timer.title,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = timer.appName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                    Text(
                        text = formatTimerDuration(timer, nowMs),
                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                        color = glass.accent
                    )
                }
            }

            // Live Media Player strip right inside Pill
            if (mediaState.hasActiveController) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(glass.accent.copy(alpha = 0.12f))
                        .clickable {
                            if (mediaState.packageName.isNotBlank()) {
                                onDismiss()
                                onOpenNotificationApp(mediaState.packageName)
                            }
                        }
                        .padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(glass.accent.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = glass.accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = mediaState.title.ifBlank { "Redare activă" },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = mediaState.artist,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onMediaPrev) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = "Piesa anterioară",
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(glass.accent.copy(alpha = 0.24f))
                            .clickable(onClick = onMediaPlayPause),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (mediaState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (mediaState.isPlaying) "Pauză" else "Redare",
                            tint = glass.accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onMediaNext) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "Piesa următoare",
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            // Active notifications
            notifications.take(4).forEach { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                        .clickable {
                            onDismiss()
                            onOpenNotificationApp(item.packageName)
                        }
                        .padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${item.appName} • ${item.title}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (item.text.isNotBlank()) {
                            Text(
                                text = item.text,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (item.clearable) {
                        IconButton(onClick = { onDismissNotification(item.key) }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Șterge notificarea",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatTimerDuration(timer: LiveTimerItem, nowMs: Long): String {
    val diffSec = abs(if (timer.isCountDown) (timer.baseTimestampMs - nowMs) else (nowMs - timer.baseTimestampMs)) / 1000L
    val hours = diffSec / 3600L
    val mins = (diffSec % 3600L) / 60L
    val secs = diffSec % 60L
    return if (hours > 0L) {
        String.format("%d:%02d:%02d", hours, mins, secs)
    } else {
        String.format("%02d:%02d", mins, secs)
    }
}
