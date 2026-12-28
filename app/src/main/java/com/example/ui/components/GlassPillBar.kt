package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import com.example.launcher.MediaTrackState
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.LocalGlassConfig

/**
 * Dynamic Island-inspired animated Liquid Glass Pill displayed at the top of Home
 * when media is playing, flashlight is active, phone is charging, or live alerts exist.
 */
@Composable
fun GlassPillBar(
    mediaState: MediaTrackState,
    deviceStatus: DeviceStatus,
    notifications: List<LiveNotificationItem>,
    torchOn: Boolean,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onToggleTorch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasActivity = mediaState.hasActiveController || torchOn || deviceStatus.charging || notifications.isNotEmpty()
    if (!hasActivity) return

    val glass = LocalGlassConfig.current
    var expanded by remember { mutableStateOf(false) }

    val primaryIcon = when {
        torchOn -> Icons.Rounded.FlashlightOn
        mediaState.hasActiveController -> Icons.Rounded.MusicNote
        deviceStatus.charging -> Icons.Rounded.BatteryChargingFull
        else -> Icons.Rounded.Notifications
    }
    val compactText = when {
        torchOn -> "Lanternă pornită"
        mediaState.hasActiveController -> mediaState.title
        deviceStatus.charging -> "Încărcare ${deviceStatus.batteryPercent}%"
        else -> "${notifications.size} alerte"
    }

    AnimatedContent(
        targetState = expanded,
        transitionSpec = {
            (fadeIn(spring(stiffness = 480f)) + scaleIn(initialScale = 0.92f)) togetherWith fadeOut(spring(stiffness = 500f))
        },
        label = "glass_pill_expand",
        modifier = modifier
    ) { isExpanded ->
        GlassSurface(
            shape = if (isExpanded) RoundedCornerShape(24.dp) else RoundedCornerShape(50),
            elevatedAlphaBoost = 0.14f,
            tintColor = glass.accent.copy(alpha = 0.22f),
            modifier = Modifier
                .clickable { expanded = !expanded }
                .testTag("home_glass_pill")
        ) {
            if (!isExpanded) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(glass.accent)
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(primaryIcon, contentDescription = null, tint = glass.accent, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = compactText,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(primaryIcon, contentDescription = null, tint = glass.accent, modifier = Modifier.size(18.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(compactText, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (mediaState.hasActiveController) {
                                Text(
                                    text = mediaState.artist,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            } else if (notifications.isNotEmpty()) {
                                val first = notifications.first()
                                Text(
                                    text = "${first.appName}: ${first.title}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (mediaState.hasActiveController) {
                            IconButton(onClick = onMediaPlayPause) {
                                Icon(
                                    imageVector = if (mediaState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (mediaState.isPlaying) "Pauză" else "Redare"
                                )
                            }
                            IconButton(onClick = onMediaNext) {
                                Icon(Icons.Rounded.SkipNext, contentDescription = "Piesa următoare")
                            }
                        } else if (torchOn) {
                            IconButton(onClick = onToggleTorch) {
                                Icon(Icons.Rounded.FlashlightOn, contentDescription = "Oprește lanterna", tint = glass.accent)
                            }
                        }
                    }
                }
            }
        }
    }
}
