package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.data.IconStyle
import com.example.launcher.InstalledApp
import com.example.ui.theme.LocalGlassConfig
import kotlin.math.roundToInt

@androidx.compose.runtime.Immutable
data class HomeDragState(
    val fromPage: Int,
    val fromSlot: Int,
    val app: InstalledApp,
    val fingerRoot: Offset
)

/**
 * True free-position Home grid supporting empty slots, cross-page drag-and-drop reordering,
 * tap-to-move/swap across slots & pages, and direct app insertion into any cell.
 */
@Composable
fun FreeHomeGrid(
    pageIndex: Int,
    slots: List<String>,
    appsByPackage: Map<String, InstalledApp>,
    cols: Int,
    rows: Int,
    iconStyle: IconStyle,
    iconSize: Dp,
    showLabels: Boolean,
    showBadges: Boolean,
    lockedPackages: Set<String>,
    editMode: Boolean,
    selectedSlot: Pair<Int, Int>?,
    activeDrag: HomeDragState? = null,
    hoverTargetSlot: Pair<Int, Int>? = null,
    onRegisterSlotBounds: (pageIndex: Int, slotIndex: Int, rect: Rect) -> Unit = { _, _, _ -> },
    onStartDrag: (pageIndex: Int, slotIndex: Int, app: InstalledApp, fingerRoot: Offset) -> Unit = { _, _, _, _ -> },
    onUpdateDrag: (fingerRoot: Offset) -> Unit = {},
    onEndDrag: () -> Unit = {},
    onCancelDrag: () -> Unit = {},
    onTapSlotInEdit: (pageIndex: Int, slotIndex: Int) -> Unit,
    onClearSlot: (pageIndex: Int, slotIndex: Int) -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onAppLongClick: (InstalledApp) -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassConfig.current
    val totalCells = (cols * rows).coerceAtLeast(cols)
    val cellHeight = iconSize + (if (showLabels) 30.dp else 12.dp)

    val haptics = LocalHapticFeedback.current
    val localSlotBounds = remember(pageIndex, cols, rows) { mutableStateMapOf<Int, Rect>() }
    val showGridGuides = editMode || activeDrag != null

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        for (r in 0 until rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (c in 0 until cols) {
                    val slotIdx = r * cols + c
                    val pkg = slots.getOrNull(slotIdx).orEmpty()
                    val app = if (pkg.isNotBlank()) appsByPackage[pkg] else null
                    val isSelected = selectedSlot == (pageIndex to slotIdx)
                    val isDragSource = activeDrag?.fromPage == pageIndex && activeDrag.fromSlot == slotIdx
                    val isDragHover = hoverTargetSlot == (pageIndex to slotIdx) && activeDrag != null && !isDragSource

                    val slotBorderColor by animateColorAsState(
                        targetValue = when {
                            isDragHover -> glass.accent
                            isSelected -> glass.accent
                            showGridGuides -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.24f)
                            else -> androidx.compose.ui.graphics.Color.Transparent
                        },
                        label = "slot_border"
                    )

                    val dragModifier = when {
                        editMode && app != null -> Modifier.pointerInput(pageIndex, slotIdx, app.packageName, totalCells) {
                            detectDragGestures(
                                onDragStart = { localOffset ->
                                    val rect = localSlotBounds[slotIdx]
                                    if (rect != null) {
                                        onStartDrag(pageIndex, slotIdx, app, rect.topLeft + localOffset)
                                    }
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val rect = localSlotBounds[slotIdx]
                                    if (rect != null) {
                                        onUpdateDrag(rect.topLeft + change.position)
                                    }
                                },
                                onDragEnd = { onEndDrag() },
                                onDragCancel = { onCancelDrag() }
                            )
                        }
                        !editMode && app != null -> Modifier.pointerInput(pageIndex, slotIdx, app.packageName, totalCells) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val startPos = down.position
                                var releasedEarly = false
                                var movedEarly = false

                                val timedOutInPlace = withTimeoutOrNull(280L) {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val ch = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                                        if (ch == null || !ch.pressed) {
                                            releasedEarly = true
                                            break
                                        }
                                        if ((ch.position - startPos).getDistance() > viewConfiguration.touchSlop) {
                                            movedEarly = true
                                            break
                                        }
                                    }
                                    false
                                } ?: true

                                if (releasedEarly && !movedEarly) {
                                    onLaunchApp(app)
                                    return@awaitEachGesture
                                }
                                if (!timedOutInPlace) {
                                    return@awaitEachGesture
                                }

                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                val startRect = localSlotBounds[slotIdx]
                                var lastRootPos = (startRect?.topLeft ?: Offset.Zero) + startPos
                                onStartDrag(pageIndex, slotIdx, app, lastRootPos)
                                var hasDragged = false

                                while (true) {
                                    val event = awaitPointerEvent()
                                    val ch = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                                    if (ch == null || !ch.pressed) {
                                        ch?.consume()
                                        break
                                    }
                                    val delta = ch.positionChange()
                                    if ((ch.position - startPos).getDistance() > viewConfiguration.touchSlop) {
                                        hasDragged = true
                                    }
                                    ch.consume()
                                    val currentRect = localSlotBounds[slotIdx]
                                    lastRootPos = if (currentRect != null) {
                                        currentRect.topLeft + ch.position
                                    } else {
                                        lastRootPos + delta
                                    }
                                    onUpdateDrag(lastRootPos)
                                }

                                if (hasDragged) {
                                    onEndDrag()
                                } else {
                                    onCancelDrag()
                                    onAppLongClick(app)
                                }
                            }
                        }
                        else -> Modifier
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = cellHeight)
                            .onGloballyPositioned { coords ->
                                val rect = coords.boundsInRoot()
                                localSlotBounds[slotIdx] = rect
                                onRegisterSlotBounds(pageIndex, slotIdx, rect)
                            }
                            .then(
                                if (showGridGuides) {
                                    Modifier
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(
                                            when {
                                                isDragHover || isSelected -> glass.accent.copy(alpha = 0.22f)
                                                app == null -> MaterialTheme.colorScheme.surface.copy(alpha = 0.16f)
                                                else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.08f)
                                            }
                                        )
                                        .border(
                                            width = if (isSelected || isDragHover) 1.6.dp else 0.9.dp,
                                            color = slotBorderColor,
                                            shape = RoundedCornerShape(18.dp)
                                        )
                                        .let { m ->
                                            if (editMode) m.clickable { onTapSlotInEdit(pageIndex, slotIdx) } else m
                                        }
                                } else {
                                    Modifier
                                }
                            )
                            .then(dragModifier)
                            .testTag("home_slot_${pageIndex}_$slotIdx"),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        if (app != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .alpha(if (isDragSource) 0.18f else 1f),
                                contentAlignment = Alignment.TopCenter
                            ) {
                                AppIconItem(
                                    app = app,
                                    iconStyle = iconStyle,
                                    iconSize = iconSize,
                                    showLabel = showLabels,
                                    showBadge = showBadges,
                                    locked = app.packageName in lockedPackages,
                                    enablePointerClick = false,
                                    onClick = {
                                        if (editMode) onTapSlotInEdit(pageIndex, slotIdx)
                                        else onLaunchApp(app)
                                    },
                                    onLongClick = { onAppLongClick(app) }
                                )
                            }
                            if (editMode) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .minimumInteractiveComponentSize()
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f))
                                        .border(1.dp, glass.accent.copy(alpha = 0.55f), CircleShape)
                                        .clickable { onClearSlot(pageIndex, slotIdx) }
                                        .testTag("clear_slot_${pageIndex}_$slotIdx"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Scoate de pe Home",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        } else if (showGridGuides) {
                            Box(
                                modifier = Modifier
                                    .height(cellHeight)
                                    .fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Adaugă aplicație în căsuță",
                                    tint = if (isDragHover || selectedSlot != null) glass.accent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        } else {
                            // Empty space preserved so surrounding apps stay exactly where placed
                            Spacer(modifier = Modifier.height(cellHeight))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddAppToSlotSheet(
    apps: List<InstalledApp>,
    iconStyle: IconStyle,
    onPickApp: (InstalledApp) -> Unit,
    onDismiss: () -> Unit
) {
    val glass = LocalGlassConfig.current
    var query by remember { mutableStateOf("") }
    val filtered = remember(apps, query) {
        val q = query.trim().lowercase()
        if (q.isBlank()) apps.sortedByDescending { it.habitScore }
        else apps.filter { it.label.lowercase().contains(q) || it.category.lowercase().contains(q) }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Alege o aplicație pentru această căsuță",
                style = MaterialTheme.typography.titleLarge
            )
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Caută aplicație…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = glass.accent) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(filtered, key = { it.packageName }) { app ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                            .clickable {
                                onPickApp(app)
                                onDismiss()
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StyledAppIcon(
                            drawable = app.icon,
                            label = app.label,
                            iconStyle = iconStyle,
                            size = 38.dp,
                            preRendered = app.iconBitmap,
                            foregroundBitmap = app.foregroundBitmap,
                            monochromeBitmap = app.monochromeBitmap
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = app.category,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
