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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NotificationsActive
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
 * Dynamic Island-inspired Liquid Glass Pill centered at the very top of Home.
 * Visible ONLY when live notifications exist.
 */
@Composable
fun GlassPillBar(
    @Suppress("UNUSED_PARAMETER") mediaState: MediaTrackState,
    @Suppress("UNUSED_PARAMETER") deviceStatus: DeviceStatus,
    notifications: List<LiveNotificationItem>,
    @Suppress("UNUSED_PARAMETER") torchOn: Boolean,
    @Suppress("UNUSED_PARAMETER") onMediaPlayPause: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onMediaNext: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onToggleTorch: () -> Unit,
    onOpenNotificationApp: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (notifications.isEmpty()) return

    val glass = LocalGlassConfig.current
    var expanded by remember { mutableStateOf(false) }
    val latest = notifications.first()
    val compactText = if (notifications.size == 1) {
        "${latest.appName}: ${latest.title.ifBlank { latest.text }}"
    } else {
        "${notifications.size} notificări • ${latest.appName}"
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
            shape = if (isExpanded) RoundedCornerShape(22.dp) else RoundedCornerShape(50),
            elevatedAlphaBoost = 0.16f,
            tintColor = glass.accent.copy(alpha = 0.24f),
            modifier = Modifier
                .widthIn(max = if (isExpanded) 310.dp else 210.dp)
                .clickable { expanded = !expanded }
                .testTag("home_glass_pill")
        ) {
            if (!isExpanded) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(glass.accent)
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = glass.accent,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = compactText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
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
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = glass.accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "${notifications.size} notificări active",
                                style = MaterialTheme.typography.labelLarge,
                                color = glass.accent
                            )
                        }
                        IconButton(onClick = { expanded = false }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Restrânge notificările",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    notifications.take(3).forEach { item ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
                                .clickable {
                                    expanded = false
                                    onOpenNotificationApp(item.packageName)
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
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
                    }
                }
            }
        }
    }
}
