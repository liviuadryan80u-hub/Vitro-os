package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.FormatAlignLeft
import androidx.compose.material.icons.rounded.FormatAlignRight
import androidx.compose.material.icons.rounded.Remove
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

import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen

@Composable
fun HomeEditToolbar(
    gridColumns: Int,
    homeRowsPageOne: Int,
    homePageCount: Int,
    layoutLocked: Boolean,
    selectedAppLabel: String? = null,
    onAdjustColumns: (Int) -> Unit,
    onAdjustRows: (Int) -> Unit,
    onAdjustPages: (Int) -> Unit,
    onToggleLock: () -> Unit,
    onCancelSelection: () -> Unit = {},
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
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (selectedAppLabel != null) "Mută: $selectedAppLabel" else "Editare liberă Home",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    MiniCircleIconButton(
                        icon = if (layoutLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                        description = if (layoutLocked) "Deblochează layout" else "Blochează layout",
                        onClick = onToggleLock
                    )
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                            .clickable(onClick = onResetLayout)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("home_edit_reset_button"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = "Resetează", modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Reset", style = MaterialTheme.typography.labelMedium)
                    }
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(50))
                            .background(glass.accent)
                            .clickable(onClick = onDone)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("home_edit_done_button"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = "Gata", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Gata", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimary)
                    }
                }
            }
            Text(
                text = if (selectedAppLabel != null) {
                    "Atinge orice căsuță liberă (+) sau altă aplicație pentru a schimba locul."
                } else {
                    "Trage aplicațiile sau atinge o aplicație + căsuță liberă. Apasă + pentru a adăuga."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.clickable(enabled = selectedAppLabel != null, onClick = onCancelSelection)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StepperControl(
                    label = "$gridColumns col",
                    onMinus = { onAdjustColumns(-1) },
                    onPlus = { onAdjustColumns(+1) }
                )
                StepperControl(
                    label = "$homeRowsPageOne rând",
                    onMinus = { onAdjustRows(-1) },
                    onPlus = { onAdjustRows(+1) }
                )
                StepperControl(
                    label = "$homePageCount pag",
                    onMinus = { onAdjustPages(-1) },
                    onPlus = { onAdjustPages(+1) }
                )
            }
        }
    }
}

@Composable
private fun StepperControl(
    label: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        MiniCircleIconButton(Icons.Rounded.Remove, "Micșorează $label", onMinus)
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        MiniCircleIconButton(Icons.Rounded.Add, "Mărește $label", onPlus)
    }
}

@Composable
fun EditableHomeBlockWrapper(
    title: String,
    editMode: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    scalePercent: Int? = null,
    alignmentValue: String? = null,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onResizeMinus: (() -> Unit)? = null,
    onResizePlus: (() -> Unit)? = null,
    onCycleAlignment: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val glass = LocalGlassConfig.current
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
            Text(
                text = if (scalePercent != null) "$title • $scalePercent%" else title,
                style = MaterialTheme.typography.labelMedium,
                color = glass.accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(start = 6.dp)
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (onCycleAlignment != null) {
                    val alignIcon = when (alignmentValue) {
                        "CENTER" -> Icons.Rounded.FormatAlignCenter
                        "END" -> Icons.Rounded.FormatAlignRight
                        else -> Icons.Rounded.FormatAlignLeft
                    }
                    MiniCircleIconButton(alignIcon, "Aliniere $title", onCycleAlignment)
                }
                if (onResizeMinus != null && onResizePlus != null) {
                    MiniCircleIconButton(Icons.Rounded.Remove, "Micșorează $title", onResizeMinus)
                    MiniCircleIconButton(Icons.Rounded.Add, "Mărește $title", onResizePlus)
                }
                if (canMoveUp) {
                    MiniCircleIconButton(Icons.Rounded.ArrowUpward, "Mută $title mai sus", onMoveUp)
                }
                if (canMoveDown) {
                    MiniCircleIconButton(Icons.Rounded.ArrowDownward, "Mută $title mai jos", onMoveDown)
                }
            }
        }
        content()
    }
}

@Composable
private fun MiniCircleIconButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit
) {
    val glass = LocalGlassConfig.current
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(30.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.65f))
            .clickable(onClick = onClick),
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
