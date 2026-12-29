package com.example.ui.components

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
 * Compact Dynamic Island-inspired Liquid Glass Pill centered cleanly inside the top bar.
 * Visible ONLY when live notifications exist, and never overlaps side buttons.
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
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (notifications.isEmpty()) return

    val glass = LocalGlassConfig.current
    val latest = notifications.first()
    val compactText = if (notifications.size == 1) {
        "${latest.appName}: ${latest.title.ifBlank { latest.text }}"
    } else {
        "${notifications.size} notificări • ${latest.appName}"
    }

    GlassSurface(
        shape = RoundedCornerShape(50),
        elevatedAlphaBoost = if (expanded) 0.24f else 0.18f,
        tintColor = glass.accent.copy(alpha = 0.26f),
        modifier = modifier
            .widthIn(max = 200.dp)
            .clickable(onClick = onToggleExpanded)
            .testTag("home_glass_pill")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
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
            Spacer(Modifier.width(5.dp))
            Text(
                text = compactText,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Floating expanded notification overlay rendered beneath the top bar so top controls stay unobscured.
 */
@Composable
fun GlassPillExpandedCard(
    notifications: List<LiveNotificationItem>,
    onOpenNotificationApp: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (notifications.isEmpty()) return
    val glass = LocalGlassConfig.current

    GlassSurface(
        shape = RoundedCornerShape(24.dp),
        elevatedAlphaBoost = 0.36f,
        tintColor = if (glass.isDarkGlass) {
            MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
        } else {
            MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
        },
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 380.dp)
            .testTag("home_glass_pill_expanded")
    ) {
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
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = "${notifications.size} notificări active",
                        style = MaterialTheme.typography.labelLarge,
                        color = glass.accent
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Restrânge notificările",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            notifications.take(3).forEach { item ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                        .clickable {
                            onDismiss()
                            onOpenNotificationApp(item.packageName)
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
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
