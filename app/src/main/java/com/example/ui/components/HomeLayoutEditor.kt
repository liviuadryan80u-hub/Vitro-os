package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.FormatAlignLeft
import androidx.compose.material.icons.rounded.FormatAlignRight
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.LocalGlassConfig
import com.example.ui.theme.LocalVitroStrings

/**
 * Clean standard-grid Edit Toolbar shown ONLY while editing Home (zero + / - stepper clutter).
 */
@Composable
fun HomeEditToolbar(
    layoutLocked: Boolean,
    selectedAppLabel: String? = null,
    canAddPage: Boolean = false,
    onToggleLock: () -> Unit,
    onCancelSelection: () -> Unit = {},
    onResetLayout: () -> Unit,
    onOpenSettings: () -> Unit = {},
    onOpenWidgets: () -> Unit = {},
    onWallpaperPeek: () -> Unit = {},
    onAddPage: () -> Unit = {},
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassConfig.current
    val strings = LocalVitroStrings.current
    GlassSurface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        tintColor = glass.accent.copy(alpha = 0.22f),
        elevatedAlphaBoost = 0.14f
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (selectedAppLabel != null) "${strings.movingPrefix}: $selectedAppLabel" else strings.editHomeTitle,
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
                    MiniCircleIconButton(
                        icon = if (layoutLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                        description = if (layoutLocked) strings.unlockBiometric else strings.lockBiometric,
                        onClick = onToggleLock
                    )
                    MiniCircleIconButton(
                        icon = Icons.Rounded.RestartAlt,
                        description = strings.resetBtn,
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
                            contentDescription = strings.doneBtn,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = strings.doneBtn,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
            Text(
                text = if (selectedAppLabel != null) strings.editHintSelected else strings.editHintNormal,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.clickable(enabled = selectedAppLabel != null, onClick = onCancelSelection)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                EditQuickPill(
                    icon = Icons.Rounded.Tune,
                    label = strings.pillSettings,
                    tag = "edit_open_settings_button",
                    onClick = onOpenSettings,
                    modifier = Modifier.weight(1f)
                )
                EditQuickPill(
                    icon = Icons.Rounded.Widgets,
                    label = strings.pillWidget,
                    tag = "edit_open_widgets_button",
                    onClick = onOpenWidgets,
                    modifier = Modifier.weight(1f)
                )
                EditQuickPill(
                    icon = Icons.Rounded.VisibilityOff,
                    label = strings.pillWallpaper,
                    tag = "edit_wallpaper_peek_button",
                    onClick = onWallpaperPeek,
                    modifier = Modifier.weight(1f)
                )
                if (canAddPage) {
                    EditQuickPill(
                        icon = Icons.Rounded.Add,
                        label = strings.pillPage,
                        tag = "edit_add_page_button",
                        onClick = onAddPage,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun EditQuickPill(
    icon: ImageVector,
    label: String,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassConfig.current
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = if (glass.isDarkGlass) 0.55f else 0.45f))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 7.dp)
            .testTag(tag),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = glass.accent,
            modifier = Modifier.size(14.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Edge-to-edge aligned editable wrapper for Home blocks (Clock, Smart Widget, Native Widgets, App Grid).
 * Resizing uses a sleek drag-bottom handle bar rather than + / - steppers.
 */
@Composable
fun EditableHomeBlockWrapper(
    title: String,
    editMode: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    scalePercent: Int? = null,
    alignmentValue: String? = null,
    fillAvailableHeight: Boolean = false,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDragResizeDeltaPx: ((Float) -> Unit)? = null,
    onCycleAlignment: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val glass = LocalGlassConfig.current
    val haptics = LocalHapticFeedback.current
    if (!editMode) {
        Box(modifier = modifier.fillMaxWidth()) {
            content()
        }
        return
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .border(1.2.dp, glass.accent.copy(alpha = 0.65f), RoundedCornerShape(22.dp))
            .background(glass.accent.copy(alpha = 0.06f))
            .padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = if (glass.isDarkGlass) 0.78f else 0.86f))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (scalePercent != null) "$title • $scalePercent%" else title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (onCycleAlignment != null) {
                    val alignIcon = when (alignmentValue) {
                        "CENTER" -> Icons.Rounded.FormatAlignCenter
                        "END" -> Icons.Rounded.FormatAlignRight
                        else -> Icons.Rounded.FormatAlignLeft
                    }
                    MiniCircleIconButton(alignIcon, "Aliniere $title", onCycleAlignment)
                }
                if (canMoveUp) {
                    MiniCircleIconButton(Icons.Rounded.ArrowUpward, "Mută $title mai sus", onMoveUp)
                }
                if (canMoveDown) {
                    MiniCircleIconButton(Icons.Rounded.ArrowDownward, "Mută $title mai jos", onMoveDown)
                }
            }
        }
        if (fillAvailableHeight) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                content()
            }
        } else {
            content()
        }
        if (onDragResizeDeltaPx != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp)
                    .pointerInput(title) {
                        detectVerticalDragGestures(
                            onDragStart = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            },
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                onDragResizeDeltaPx(dragAmount)
                            }
                        )
                    }
                    .testTag("block_resize_handle_$title"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(46.dp)
                        .height(4.5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(glass.accent.copy(alpha = 0.78f))
                )
            }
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
