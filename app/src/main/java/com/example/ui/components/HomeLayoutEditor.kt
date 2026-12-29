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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.FormatAlignLeft
import androidx.compose.material.icons.rounded.FormatAlignRight
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.LocalGlassConfig

/**
 * Clean Samsung DIY-inspired toolbar without any + or - stepper clutter.
 * Users drag widgets/apps anywhere in 2D and drag corner handles or pinch to resize.
 */
@Composable
fun HomeEditToolbar(
    layoutLocked: Boolean,
    selectedItemLabel: String? = null,
    selectedScalePercent: Int? = null,
    isClockSelected: Boolean = false,
    clockAlignment: String = "START",
    onCycleClockAlignment: () -> Unit = {},
    onOpenAddApp: () -> Unit = {},
    onToggleLock: () -> Unit,
    onResetLayout: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassConfig.current
    GlassSurface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        tintColor = glass.accent.copy(alpha = 0.22f),
        elevatedAlphaBoost = 0.14f
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when {
                        selectedItemLabel != null && selectedScalePercent != null ->
                            "$selectedItemLabel • $selectedScalePercent%"
                        selectedItemLabel != null -> selectedItemLabel
                        else -> "Mod DIY liber"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isClockSelected) {
                        val alignIcon = when (clockAlignment) {
                            "CENTER" -> Icons.Rounded.FormatAlignCenter
                            "END" -> Icons.Rounded.FormatAlignRight
                            else -> Icons.Rounded.FormatAlignLeft
                        }
                        MiniCircleIconButton(
                            icon = alignIcon,
                            description = "Aliniere ceas",
                            onClick = onCycleClockAlignment
                        )
                    }
                    MiniCircleIconButton(
                        icon = Icons.Rounded.Apps,
                        description = "Pune aplicație pe Home",
                        onClick = onOpenAddApp,
                        tag = "home_edit_add_app_button"
                    )
                    MiniCircleIconButton(
                        icon = if (layoutLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                        description = if (layoutLocked) "Deblochează layout" else "Blochează layout",
                        onClick = onToggleLock
                    )
                    MiniCircleIconButton(
                        icon = Icons.Rounded.RestartAlt,
                        description = "Resetează layout",
                        onClick = onResetLayout,
                        tag = "home_edit_reset_button"
                    )
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .background(glass.accent)
                            .clickable(onClick = onDone)
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                            .testTag("home_edit_done_button"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Gata",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Gata",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
            Text(
                text = "Trage orice element oriunde (sus, jos, stânga, dreapta) • Trage colțurile pentru mărime",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MiniCircleIconButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    tag: String? = null
) {
    val glass = LocalGlassConfig.current
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(32.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.65f))
            .clickable(onClick = onClick)
            .let { if (tag != null) it.testTag(tag) else it },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = glass.accent,
            modifier = Modifier.size(16.dp)
        )
    }
}
