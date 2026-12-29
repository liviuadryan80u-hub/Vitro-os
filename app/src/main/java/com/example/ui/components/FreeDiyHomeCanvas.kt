package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.data.AppFolder
import com.example.data.DailyThemeConfig
import com.example.data.IconStyle
import com.example.data.LauncherSettings
import com.example.data.SmartInsight
import com.example.launcher.DeviceStatus
import com.example.launcher.FreeHomeItem
import com.example.launcher.HomeItemKind
import com.example.launcher.InstalledApp
import com.example.launcher.LiveNotificationItem
import com.example.launcher.VitroExtrasState
import com.example.launcher.WeatherState
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.LocalGlassConfig
import com.example.ui.theme.parseHexColor
import kotlin.math.abs
import kotlin.math.roundToInt

@Immutable
data class DiyDragSession(
    val item: FreeHomeItem,
    val grabOffsetPx: Offset,
    val fingerRoot: Offset,
    val itemSizePx: IntSize
)

/**
 * Resolves the authoritative list of DIY 2D Home items across all Home pages,
 * migrating seamlessly from legacy grid slots / block order on first use and
 * syncing live pinned apps, folders, and native Android widgets.
 */
fun resolveDiyHomeItems(
    extras: VitroExtrasState,
    settings: LauncherSettings,
    allHomeApps: List<InstalledApp>,
    pinnedFolders: List<AppFolder>,
    appsByPackage: Map<String, InstalledApp>
): List<FreeHomeItem> {
    val cols = settings.gridColumns.toInt().coerceIn(3, 6)
    val base = if (extras.freeHomeItems.isEmpty()) {
        buildInitialSeededItems(extras, settings, allHomeApps, pinnedFolders, cols)
    } else {
        extras.freeHomeItems
    }

    val result = base.toMutableList()

    // Ensure Clock exists
    if (result.none { it.kind == HomeItemKind.CLOCK }) {
        result.add(
            0,
            FreeHomeItem(
                id = "block:CLOCK",
                kind = HomeItemKind.CLOCK,
                key = "CLOCK",
                page = 0,
                xFrac = 0f,
                yFrac = 0.01f,
                widthFrac = 1.0f,
                scale = extras.homeBlockScales["CLOCK"] ?: 1.0f
            )
        )
    }

    // Sync Smart Widget visibility
    if (settings.showSmartWidgets) {
        if (result.none { it.kind == HomeItemKind.SMART_WIDGET }) {
            result.add(
                FreeHomeItem(
                    id = "block:SMART_WIDGET",
                    kind = HomeItemKind.SMART_WIDGET,
                    key = "SMART_WIDGET",
                    page = 0,
                    xFrac = 0f,
                    yFrac = 0.20f,
                    widthFrac = 1.0f,
                    scale = extras.homeBlockScales["SMART_WIDGET"] ?: 1.0f
                )
            )
        }
    } else {
        result.removeAll { it.kind == HomeItemKind.SMART_WIDGET }
    }

    // Sync Native Widgets pinned to Home
    val widgetIdsSet = extras.nativeWidgetIdsOnHome.toSet()
    result.removeAll { it.kind == HomeItemKind.NATIVE_WIDGET && (it.key.toIntOrNull() !in widgetIdsSet) }
    val existingWidgetKeys = result.filter { it.kind == HomeItemKind.NATIVE_WIDGET }.mapNotNull { it.key.toIntOrNull() }.toSet()
    extras.nativeWidgetIdsOnHome.forEachIndexed { idx, wId ->
        if (wId !in existingWidgetKeys) {
            result.add(
                FreeHomeItem(
                    id = "widget:$wId",
                    kind = HomeItemKind.NATIVE_WIDGET,
                    key = wId.toString(),
                    page = if (idx == 0) 0 else 1,
                    xFrac = 0f,
                    yFrac = if (idx == 0) 0.43f else 0.04f,
                    widthFrac = 1.0f,
                    scale = 1.0f
                )
            )
        }
    }

    // Sync Pinned Folders
    val folderIdsSet = pinnedFolders.map { it.id }.toSet()
    result.removeAll { it.kind == HomeItemKind.PINNED_FOLDER && it.key !in folderIdsSet }
    val existingFolderKeys = result.filter { it.kind == HomeItemKind.PINNED_FOLDER }.map { it.key }.toSet()
    pinnedFolders.forEachIndexed { idx, folder ->
        if (folder.id !in existingFolderKeys) {
            result.add(
                FreeHomeItem(
                    id = "folder:${folder.id}",
                    kind = HomeItemKind.PINNED_FOLDER,
                    key = folder.id,
                    page = 0,
                    xFrac = if (idx % 2 == 0) 0.01f else 0.51f,
                    yFrac = (0.43f + (idx / 2) * 0.13f).coerceAtMost(0.84f),
                    widthFrac = 0.48f,
                    scale = 1.0f
                )
            )
        }
    }

    // Remove hidden/uninstalled apps once package index is loaded
    if (appsByPackage.isNotEmpty()) {
        result.removeAll { it.kind == HomeItemKind.APP && it.key !in appsByPackage }
    }

    return result
}

private fun buildInitialSeededItems(
    extras: VitroExtrasState,
    settings: LauncherSettings,
    allHomeApps: List<InstalledApp>,
    pinnedFolders: List<AppFolder>,
    cols: Int
): List<FreeHomeItem> {
    val list = mutableListOf<FreeHomeItem>()
    val topOffset = if (extras.oneHandMode) 0.09f else 0.01f

    list.add(
        FreeHomeItem(
            id = "block:CLOCK",
            kind = HomeItemKind.CLOCK,
            key = "CLOCK",
            page = 0,
            xFrac = 0f,
            yFrac = topOffset,
            widthFrac = 1.0f,
            scale = extras.homeBlockScales["CLOCK"] ?: 1.0f
        )
    )

    var cursorY = topOffset + 0.19f
    if (settings.showSmartWidgets) {
        list.add(
            FreeHomeItem(
                id = "block:SMART_WIDGET",
                kind = HomeItemKind.SMART_WIDGET,
                key = "SMART_WIDGET",
                page = 0,
                xFrac = 0f,
                yFrac = cursorY,
                widthFrac = 1.0f,
                scale = extras.homeBlockScales["SMART_WIDGET"] ?: 1.0f
            )
        )
        cursorY += 0.25f
    }

    if (extras.nativeWidgetIdsOnHome.isNotEmpty()) {
        extras.nativeWidgetIdsOnHome.forEachIndexed { idx, wId ->
            list.add(
                FreeHomeItem(
                    id = "widget:$wId",
                    kind = HomeItemKind.NATIVE_WIDGET,
                    key = wId.toString(),
                    page = if (idx == 0 && cursorY < 0.62f) 0 else 1,
                    xFrac = 0f,
                    yFrac = if (idx == 0 && cursorY < 0.62f) cursorY else 0.03f,
                    widthFrac = 1.0f,
                    scale = 1.0f
                )
            )
            if (idx == 0 && cursorY < 0.62f) cursorY += 0.22f
        }
    }

    if (pinnedFolders.isNotEmpty()) {
        pinnedFolders.forEachIndexed { idx, folder ->
            list.add(
                FreeHomeItem(
                    id = "folder:${folder.id}",
                    kind = HomeItemKind.PINNED_FOLDER,
                    key = folder.id,
                    page = 0,
                    xFrac = if (idx % 2 == 0) 0.01f else 0.51f,
                    yFrac = (cursorY + (idx / 2) * 0.12f).coerceAtMost(0.84f),
                    widthFrac = 0.48f,
                    scale = 1.0f
                )
            )
        }
        cursorY = (cursorY + ((pinnedFolders.size + 1) / 2) * 0.12f).coerceAtMost(0.75f)
    }

    val colWidth = 1f / cols.toFloat()
    val rowsPage0 = extras.homeRowsPageOne.coerceIn(1, 3)
    val page0Cap = cols * rowsPage0
    val savedPage0 = extras.homeGridSlots[0]
    val page0Pkgs = if (savedPage0 != null) {
        savedPage0.take(page0Cap)
    } else {
        allHomeApps.take(page0Cap).map { it.packageName }
    }

    val rowStep0 = ((0.96f - cursorY) / rowsPage0.coerceAtLeast(1)).coerceIn(0.14f, 0.18f)
    page0Pkgs.forEachIndexed { idx, pkg ->
        if (pkg.isBlank()) return@forEachIndexed
        val r = idx / cols
        val c = idx % cols
        val y = (cursorY + r * rowStep0).coerceIn(0.02f, 0.85f)
        val x = (c * colWidth + 0.015f).coerceIn(0f, 0.90f)
        list.add(
            FreeHomeItem(
                id = "app:$pkg",
                kind = HomeItemKind.APP,
                key = pkg,
                page = 0,
                xFrac = x,
                yFrac = y,
                widthFrac = (colWidth - 0.02f).coerceIn(0.15f, 0.30f),
                scale = settings.iconScale.toFloat().coerceIn(0.75f, 1.35f)
            )
        )
    }

    val remainingApps = allHomeApps.map { it.packageName }.filterNot { it in page0Pkgs.toSet() }
    val savedPage1 = extras.homeGridSlots[1]
    val page1Pkgs = (savedPage1?.filter { it.isNotBlank() }?.takeIf { it.isNotEmpty() } ?: remainingApps).take(cols * 4)
    page1Pkgs.forEachIndexed { idx, pkg ->
        val r = idx / cols
        val c = idx % cols
        list.add(
            FreeHomeItem(
                id = "app:$pkg",
                kind = HomeItemKind.APP,
                key = pkg,
                page = 1,
                xFrac = (c * colWidth + 0.015f).coerceIn(0f, 0.90f),
                yFrac = (0.04f + r * 0.19f).coerceIn(0.02f, 0.85f),
                widthFrac = (colWidth - 0.02f).coerceIn(0.15f, 0.30f),
                scale = settings.iconScale.toFloat().coerceIn(0.75f, 1.35f)
            )
        )
    }

    return list
}

private enum class ResizeCorner {
    TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT
}

/**
 * Full-screen 2D Samsung-DIY-style Home canvas:
 * - Move any widget or app freely up, down, left, right, or across Home pages.
 * - Live magnetic alignment crosshairs while dragging.
 * - Direct corner handle dragging and 2-finger pinch to scale widgets/apps larger or smaller (zero + / - buttons).
 */
@Composable
fun FreeDiyHomeCanvas(
    pageIndex: Int,
    pageItems: List<FreeHomeItem>,
    allItems: List<FreeHomeItem>,
    appsByPackage: Map<String, InstalledApp>,
    foldersById: Map<String, AppFolder>,
    extras: VitroExtrasState,
    settings: LauncherSettings,
    todayTheme: DailyThemeConfig,
    iconStyle: IconStyle,
    baseIconSize: Dp,
    lockedPackages: Set<String>,
    insight: SmartInsight?,
    recommendedApps: List<InstalledApp>,
    aiLoading: Boolean,
    aiError: String?,
    notifications: List<LiveNotificationItem>,
    deviceStatus: DeviceStatus,
    weatherState: WeatherState,
    editMode: Boolean,
    selectedItemId: String?,
    activeDrag: DiyDragSession?,
    onRegisterCanvasBounds: (pageIndex: Int, rect: Rect) -> Unit,
    onSelectItem: (String?) -> Unit,
    onStartDrag: (DiyDragSession) -> Unit,
    onUpdateDrag: (fingerRoot: Offset) -> Unit,
    onEndDrag: () -> Unit,
    onCancelDrag: () -> Unit,
    onCommitResize: (itemId: String, newXFrac: Float, newYFrac: Float, newWidthFrac: Float, newScale: Float, newNativeHeightDp: Int?) -> Unit,
    onRemoveItem: (FreeHomeItem) -> Unit,
    onRefreshWeather: () -> Unit,
    onToggleBatterySaver: () -> Unit,
    onOpenVault: () -> Unit,
    onRefreshAi: () -> Unit,
    onLocalSort: () -> Unit,
    onOpenFolder: (AppFolder) -> Unit,
    onGrantNotifications: () -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onAppLongClick: (InstalledApp) -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassConfig.current
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    var canvasBounds by remember(pageIndex) { mutableStateOf(Rect.Zero) }
    val itemBoundsMap = remember(pageIndex) { mutableStateMapOf<String, Rect>() }
    val itemSizeMap = remember(pageIndex) { mutableStateMapOf<String, IntSize>() }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                val rect = coords.boundsInRoot()
                canvasBounds = rect
                onRegisterCanvasBounds(pageIndex, rect)
            }
            .then(
                if (editMode) {
                    Modifier.pointerInput(pageIndex, editMode) {
                        detectTapGestures(onTap = { onSelectItem(null) })
                    }
                } else Modifier
            )
            .testTag("diy_home_canvas_$pageIndex")
    ) {
        val canvasWidthPx = with(density) { maxWidth.toPx().coerceAtLeast(1f) }
        val canvasHeightPx = with(density) { maxHeight.toPx().coerceAtLeast(1f) }

        val pageTitle = extras.pageTitles[pageIndex].orEmpty()
        if (pageTitle.isNotBlank()) {
            Text(
                text = pageTitle,
                style = MaterialTheme.typography.labelMedium,
                color = glass.accent,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            )
        }

        // Alignment guide crosshairs shown while dragging on this page
        val curDrag = activeDrag
        if (curDrag != null && canvasBounds != Rect.Zero) {
            val leftPx = (curDrag.fingerRoot.x - canvasBounds.left - curDrag.grabOffsetPx.x)
                .coerceIn(0f, (canvasWidthPx - curDrag.itemSizePx.width).coerceAtLeast(1f))
            val topPx = (curDrag.fingerRoot.y - canvasBounds.top - curDrag.grabOffsetPx.y)
                .coerceIn(0f, (canvasHeightPx - curDrag.itemSizePx.height).coerceAtLeast(1f))
            val centerX = leftPx + curDrag.itemSizePx.width / 2f
            val centerY = topPx + curDrag.itemSizePx.height / 2f

            val snapTolPx = with(density) { 10.dp.toPx() }
            val verticalMatchX: Float? = when {
                abs(centerX - canvasWidthPx / 2f) <= snapTolPx -> canvasWidthPx / 2f
                else -> pageItems
                    .filter { it.id != curDrag.item.id }
                    .firstNotNullOfOrNull { other ->
                        val sz = itemSizeMap[other.id] ?: return@firstNotNullOfOrNull null
                        val ox = other.xFrac * canvasWidthPx
                        val ocx = ox + sz.width / 2f
                        when {
                            abs(centerX - ocx) <= snapTolPx -> ocx
                            abs(leftPx - ox) <= snapTolPx -> ox
                            else -> null
                        }
                    }
            }
            val horizontalMatchY: Float? = pageItems
                .filter { it.id != curDrag.item.id }
                .firstNotNullOfOrNull { other ->
                    val sz = itemSizeMap[other.id] ?: return@firstNotNullOfOrNull null
                    val oy = other.yFrac * canvasHeightPx
                    val ocy = oy + sz.height / 2f
                    when {
                        abs(centerY - ocy) <= snapTolPx -> ocy
                        abs(topPx - oy) <= snapTolPx -> oy
                        else -> null
                    }
                }

            val guideColor = glass.accent
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(45f)
            ) {
                val dash = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                if (verticalMatchX != null) {
                    drawLine(
                        color = guideColor.copy(alpha = 0.85f),
                        start = Offset(verticalMatchX, 0f),
                        end = Offset(verticalMatchX, size.height),
                        strokeWidth = 3f,
                        pathEffect = dash
                    )
                }
                if (horizontalMatchY != null) {
                    drawLine(
                        color = guideColor.copy(alpha = 0.85f),
                        start = Offset(0f, horizontalMatchY),
                        end = Offset(size.width, horizontalMatchY),
                        strokeWidth = 3f,
                        pathEffect = dash
                    )
                }
            }
        }

        // Render all DIY items positioned freely by (xFrac, yFrac, widthFrac, scale)
        pageItems.sortedBy { it.zOrder }.forEach { item ->
            val isDraggingThis = curDrag?.item?.id == item.id
            val isSelected = editMode && selectedItemId == item.id

            // Ephemeral live resize preview state for silky 60/120fps corner dragging
            var liveXFrac by remember(item.id, item.xFrac) { mutableFloatStateOf(item.xFrac) }
            var liveYFrac by remember(item.id, item.yFrac) { mutableFloatStateOf(item.yFrac) }
            var liveWidthFrac by remember(item.id, item.widthFrac) { mutableFloatStateOf(item.widthFrac) }
            var liveScale by remember(item.id, item.scale) { mutableFloatStateOf(item.scale) }
            val initialNativeHeight = if (item.kind == HomeItemKind.NATIVE_WIDGET) {
                extras.nativeWidgetHeights[item.key.toIntOrNull() ?: -1] ?: 140
            } else 140
            var liveNativeHeightDp by remember(item.id, initialNativeHeight) {
                mutableFloatStateOf(initialNativeHeight.toFloat())
            }

            val measuredSize = itemSizeMap[item.id] ?: IntSize.Zero
            val itemWidthModifier = when (item.kind) {
                HomeItemKind.APP -> Modifier
                else -> Modifier.width((maxWidth * liveWidthFrac.coerceIn(0.38f, 1.0f)).coerceAtLeast(136.dp))
            }
            val maxLeftPx = (canvasWidthPx - measuredSize.width).coerceAtLeast(0f)
            val maxTopPx = (canvasHeightPx - measuredSize.height).coerceAtLeast(0f)
            val offsetXPx = (liveXFrac * canvasWidthPx).coerceIn(0f, maxLeftPx).roundToInt()
            val offsetYPx = (liveYFrac * canvasHeightPx).coerceIn(0f, maxTopPx).roundToInt()

            val appObj = if (item.kind == HomeItemKind.APP) appsByPackage[item.key] else null
            val folderObj = if (item.kind == HomeItemKind.PINNED_FOLDER) foldersById[item.key] else null
            if ((item.kind == HomeItemKind.APP && appObj == null) ||
                (item.kind == HomeItemKind.PINNED_FOLDER && folderObj == null)
            ) {
                return@forEach
            }

            val normalAppPointerModifier = if (!editMode && appObj != null) {
                Modifier.pointerInput(item.id, appObj.packageName) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val startPos = down.position
                        var releasedEarly = false
                        var movedEarly = false

                        val timedOutInPlace = withTimeoutOrNull(250L) {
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
                            onLaunchApp(appObj)
                            return@awaitEachGesture
                        }
                        if (!timedOutInPlace) return@awaitEachGesture

                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        val startRect = itemBoundsMap[item.id] ?: Rect.Zero
                        val sz = itemSizeMap[item.id] ?: IntSize(160, 160)
                        var lastRootPos = startRect.topLeft + startPos
                        onStartDrag(
                            DiyDragSession(
                                item = item,
                                grabOffsetPx = startPos,
                                fingerRoot = lastRootPos,
                                itemSizePx = sz
                            )
                        )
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
                            lastRootPos += delta
                            onUpdateDrag(lastRootPos)
                        }
                        if (hasDragged) {
                            onEndDrag()
                        } else {
                            onCancelDrag()
                            onAppLongClick(appObj)
                        }
                    }
                }
            } else {
                Modifier
            }

            val editDragModifier = if (editMode) {
                Modifier
                    .pointerInput(item.id, editMode) {
                        detectTapGestures(onTap = { onSelectItem(item.id) })
                    }
                    .pointerInput(item.id, editMode) {
                        detectDragGestures(
                            onDragStart = { localOffset ->
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onSelectItem(item.id)
                                val rect = itemBoundsMap[item.id] ?: Rect.Zero
                                val sz = itemSizeMap[item.id] ?: IntSize(180, 140)
                                onStartDrag(
                                    DiyDragSession(
                                        item = item,
                                        grabOffsetPx = localOffset,
                                        fingerRoot = rect.topLeft + localOffset,
                                        itemSizePx = sz
                                    )
                                )
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                val current = activeDrag?.fingerRoot ?: ((itemBoundsMap[item.id]?.topLeft ?: Offset.Zero) + change.position)
                                onUpdateDrag(current + dragAmount)
                            },
                            onDragEnd = { onEndDrag() },
                            onDragCancel = { onCancelDrag() }
                        )
                    }
            } else {
                Modifier
            }

            // Two-finger pinch scaling directly on the selected DIY item
            val pinchModifier = if (isSelected) {
                Modifier.pointerInput(item.id, isSelected) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        var changed = false
                        while (true) {
                            val event = awaitPointerEvent()
                            val pressed = event.changes.filter { it.pressed }
                            if (pressed.isEmpty()) break
                            if (pressed.size >= 2) {
                                val zoom = event.calculateZoom()
                                if (abs(zoom - 1f) > 0.01f) {
                                    changed = true
                                    pressed.forEach { it.consume() }
                                    if (item.kind == HomeItemKind.NATIVE_WIDGET) {
                                        liveWidthFrac = (liveWidthFrac * zoom).coerceIn(0.40f, 1.0f)
                                        liveNativeHeightDp = (liveNativeHeightDp * zoom).coerceIn(84f, 380f)
                                    } else if (item.kind == HomeItemKind.APP) {
                                        liveScale = (liveScale * zoom).coerceIn(0.68f, 1.80f)
                                    } else {
                                        liveWidthFrac = (liveWidthFrac * zoom).coerceIn(0.40f, 1.0f)
                                        liveScale = (liveScale * zoom).coerceIn(0.72f, 1.50f)
                                    }
                                }
                            }
                        }
                        if (changed) {
                            onCommitResize(
                                item.id,
                                liveXFrac,
                                liveYFrac,
                                liveWidthFrac,
                                liveScale,
                                if (item.kind == HomeItemKind.NATIVE_WIDGET) liveNativeHeightDp.roundToInt() else null
                            )
                        }
                    }
                }
            } else {
                Modifier
            }

            Box(
                modifier = Modifier
                    .offset { IntOffset(offsetXPx, offsetYPx) }
                    .then(itemWidthModifier)
                    .zIndex(if (isSelected) 30f else if (isDraggingThis) 50f else item.zOrder.toFloat() + 1f)
                    .alpha(if (isDraggingThis) 0.14f else 1f)
                    .onSizeChanged { itemSizeMap[item.id] = it }
                    .onGloballyPositioned { itemBoundsMap[item.id] = it.boundsInRoot() }
                    .then(
                        if (editMode) {
                            Modifier
                                .clip(RoundedCornerShape(22.dp))
                                .border(
                                    width = if (isSelected) 2.dp else 0.9.dp,
                                    color = if (isSelected) glass.accent else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f),
                                    shape = RoundedCornerShape(22.dp)
                                )
                                .background(
                                    if (isSelected) glass.accent.copy(alpha = 0.08f)
                                    else Color.Transparent
                                )
                        } else {
                            Modifier
                        }
                    )
                    .then(normalAppPointerModifier)
                    .then(editDragModifier)
                    .then(pinchModifier)
                    .testTag("diy_item_${item.id}")
            ) {
                Box(modifier = Modifier.padding(if (isSelected) 4.dp else 0.dp)) {
                    DiyItemContent(
                        item = item.copy(scale = liveScale, widthFrac = liveWidthFrac),
                        appObj = appObj,
                        folderObj = folderObj,
                        appsByPackage = appsByPackage,
                        extras = extras,
                        settings = settings,
                        todayTheme = todayTheme,
                        iconStyle = iconStyle,
                        baseIconSize = baseIconSize,
                        lockedPackages = lockedPackages,
                        insight = insight,
                        recommendedApps = recommendedApps,
                        aiLoading = aiLoading,
                        aiError = aiError,
                        notifications = notifications,
                        deviceStatus = deviceStatus,
                        weatherState = weatherState,
                        nativeHeightDp = liveNativeHeightDp.roundToInt(),
                        interactive = !editMode,
                        onRefreshWeather = onRefreshWeather,
                        onToggleBatterySaver = onToggleBatterySaver,
                        onOpenVault = onOpenVault,
                        onRefreshAi = onRefreshAi,
                        onLocalSort = onLocalSort,
                        onOpenFolder = onOpenFolder,
                        onGrantNotifications = onGrantNotifications,
                        onLaunchApp = onLaunchApp
                    )
                }

                // DIY Corner Resize Handles & optional Remove chip (ZERO + / - buttons!)
                if (isSelected) {
                    if (item.kind == HomeItemKind.APP || item.kind == HomeItemKind.PINNED_FOLDER || item.kind == HomeItemKind.NATIVE_WIDGET) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .minimumInteractiveComponentSize()
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.90f))
                                .border(1.2.dp, glass.accent, CircleShape)
                                .clickable { onRemoveItem(item) }
                                .testTag("diy_remove_${item.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Scoate de pe Home",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    ResizeCorner.entries.forEach { corner ->
                        val handleAlign = when (corner) {
                            ResizeCorner.TOP_LEFT -> Alignment.TopStart
                            ResizeCorner.TOP_RIGHT -> Alignment.TopEnd
                            ResizeCorner.BOTTOM_LEFT -> Alignment.BottomStart
                            ResizeCorner.BOTTOM_RIGHT -> Alignment.BottomEnd
                        }
                        Box(
                            modifier = Modifier
                                .align(handleAlign)
                                .size(34.dp)
                                .pointerInput(item.id, corner, canvasWidthPx, canvasHeightPx) {
                                    detectDragGestures(
                                        onDragStart = {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            val dxFrac = dragAmount.x / canvasWidthPx
                                            val dyFrac = dragAmount.y / canvasHeightPx
                                            val horizSign = if (corner == ResizeCorner.TOP_LEFT || corner == ResizeCorner.BOTTOM_LEFT) -1f else 1f
                                            val vertSign = if (corner == ResizeCorner.TOP_LEFT || corner == ResizeCorner.TOP_RIGHT) -1f else 1f

                                            if (item.kind == HomeItemKind.APP) {
                                                val deltaScale = (dxFrac * horizSign + dyFrac * vertSign) * 1.45f
                                                liveScale = (liveScale + deltaScale).coerceIn(0.68f, 1.80f)
                                                if (horizSign < 0f && dxFrac != 0f) {
                                                    liveXFrac = (liveXFrac + dxFrac * 0.4f).coerceIn(0f, 0.90f)
                                                }
                                                if (vertSign < 0f && dyFrac != 0f) {
                                                    liveYFrac = (liveYFrac + dyFrac * 0.4f).coerceIn(0f, 0.90f)
                                                }
                                            } else {
                                                val deltaW = dxFrac * horizSign
                                                val nextW = (liveWidthFrac + deltaW).coerceIn(0.40f, 1.0f)
                                                val actualDeltaW = nextW - liveWidthFrac
                                                liveWidthFrac = nextW
                                                if (horizSign < 0f) {
                                                    liveXFrac = (liveXFrac - actualDeltaW).coerceIn(0f, (1f - nextW).coerceAtLeast(0f))
                                                } else {
                                                    liveXFrac = liveXFrac.coerceIn(0f, (1f - nextW).coerceAtLeast(0f))
                                                }

                                                if (item.kind == HomeItemKind.NATIVE_WIDGET) {
                                                    val deltaH = with(density) { dragAmount.y.toDp().value } * vertSign
                                                    val nextH = (liveNativeHeightDp + deltaH).coerceIn(84f, 380f)
                                                    val actualDeltaH = nextH - liveNativeHeightDp
                                                    liveNativeHeightDp = nextH
                                                    if (vertSign < 0f) {
                                                        val dyShift = with(density) { actualDeltaH.dp.toPx() } / canvasHeightPx
                                                        liveYFrac = (liveYFrac - dyShift).coerceIn(0f, 0.88f)
                                                    }
                                                } else {
                                                    val deltaScale = dyFrac * vertSign * 1.4f
                                                    liveScale = (liveScale + deltaScale).coerceIn(0.72f, 1.50f)
                                                    if (vertSign < 0f) {
                                                        liveYFrac = (liveYFrac + dyFrac * 0.45f).coerceIn(0f, 0.88f)
                                                    }
                                                }
                                            }
                                        },
                                        onDragEnd = {
                                            onCommitResize(
                                                item.id,
                                                liveXFrac,
                                                liveYFrac,
                                                liveWidthFrac,
                                                liveScale,
                                                if (item.kind == HomeItemKind.NATIVE_WIDGET) liveNativeHeightDp.roundToInt() else null
                                            )
                                        }
                                    )
                                }
                                .testTag("diy_handle_${item.id}_${corner.name}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(13.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                                    .border(2.2.dp, glass.accent, CircleShape)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DiyItemContent(
    item: FreeHomeItem,
    appObj: InstalledApp?,
    folderObj: AppFolder?,
    appsByPackage: Map<String, InstalledApp>,
    extras: VitroExtrasState,
    settings: LauncherSettings,
    todayTheme: DailyThemeConfig,
    iconStyle: IconStyle,
    baseIconSize: Dp,
    lockedPackages: Set<String>,
    insight: SmartInsight?,
    recommendedApps: List<InstalledApp>,
    aiLoading: Boolean,
    aiError: String?,
    notifications: List<LiveNotificationItem>,
    deviceStatus: DeviceStatus,
    weatherState: WeatherState,
    nativeHeightDp: Int,
    interactive: Boolean,
    onRefreshWeather: () -> Unit,
    onToggleBatterySaver: () -> Unit,
    onOpenVault: () -> Unit,
    onRefreshAi: () -> Unit,
    onLocalSort: () -> Unit,
    onOpenFolder: (AppFolder) -> Unit,
    onGrantNotifications: () -> Unit,
    onLaunchApp: (InstalledApp) -> Unit
) {
    val glass = LocalGlassConfig.current
    when (item.kind) {
        HomeItemKind.CLOCK -> {
            GlassClockHeader(
                todayTheme = todayTheme,
                deviceStatus = deviceStatus,
                batterySaverGlass = settings.batterySaverGlass,
                weatherState = weatherState,
                onRefreshWeather = if (interactive) onRefreshWeather else ({}),
                onToggleBatterySaver = if (interactive) onToggleBatterySaver else ({}),
                onClockLongClick = if (interactive) onOpenVault else ({}),
                clockScale = item.scale,
                clockAlignment = extras.clockAlignment
            )
        }

        HomeItemKind.SMART_WIDGET -> {
            SmartWidgetStack(
                insight = insight,
                recommendedApps = recommendedApps,
                iconStyle = iconStyle,
                aiLoading = aiLoading,
                aiError = aiError,
                notifications = notifications,
                hasNotificationAccess = deviceStatus.hasNotificationAccess,
                deviceStatus = deviceStatus,
                onRefreshAi = if (interactive) onRefreshAi else ({}),
                onLocalSort = if (interactive) onLocalSort else ({}),
                onLaunchApp = if (interactive) onLaunchApp else ({}),
                onOpenNotificationApp = { pkg ->
                    if (interactive) appsByPackage[pkg]?.let(onLaunchApp)
                },
                onGrantNotificationAccess = if (interactive) onGrantNotifications else ({}),
                compactScale = item.scale
            )
        }

        HomeItemKind.NATIVE_WIDGET -> {
            val widgetId = item.key.toIntOrNull() ?: return
            SingleNativeWidgetBox(
                widgetId = widgetId,
                heightDp = nativeHeightDp
            )
        }

        HomeItemKind.PINNED_FOLDER -> {
            val folder = folderObj ?: return
            val folderTint = extras.folderAccentHexes[folder.id]?.let { parseHexColor(it) } ?: glass.accent
            val primaryApp = folder.packages.firstNotNullOfOrNull { appsByPackage[it] }
            var folderDragY by remember(folder.id) { mutableFloatStateOf(0f) }
            var folderSwipeHandled by remember(folder.id) { mutableStateOf(false) }

            GlassSurface(
                shape = RoundedCornerShape(20.dp),
                tintColor = folderTint.copy(alpha = 0.16f),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .then(
                        if (interactive) {
                            Modifier
                                .pointerInput(folder.id) {
                                    detectVerticalDragGestures(
                                        onDragStart = {
                                            folderDragY = 0f
                                            folderSwipeHandled = false
                                        },
                                        onDragEnd = {
                                            if (!folderSwipeHandled && folderDragY < -24f) {
                                                onOpenFolder(folder)
                                            }
                                            folderDragY = 0f
                                            folderSwipeHandled = false
                                        },
                                        onDragCancel = {
                                            folderDragY = 0f
                                            folderSwipeHandled = false
                                        },
                                        onVerticalDrag = { change, dragAmount ->
                                            if (dragAmount < 0f || folderDragY < 0f) {
                                                folderDragY += dragAmount
                                                change.consume()
                                                if (!folderSwipeHandled && folderDragY < -36f) {
                                                    folderSwipeHandled = true
                                                    onOpenFolder(folder)
                                                }
                                            }
                                        }
                                    )
                                }
                                .combinedClickable(
                                    onClick = {
                                        if (primaryApp != null) onLaunchApp(primaryApp)
                                        else onOpenFolder(folder)
                                    },
                                    onLongClick = { onOpenFolder(folder) }
                                )
                        } else {
                            Modifier
                        }
                    )
                    .testTag("smart_folder_stack_${folder.id}")
            ) {
                Row(
                    modifier = Modifier.padding(
                        horizontal = (12f * item.scale.coerceIn(0.8f, 1.3f)).dp,
                        vertical = (9f * item.scale.coerceIn(0.8f, 1.3f)).dp
                    ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (primaryApp != null) {
                        StyledAppIcon(
                            drawable = primaryApp.icon,
                            label = primaryApp.label,
                            iconStyle = iconStyle,
                            size = (34f * item.scale.coerceIn(0.8f, 1.3f)).dp,
                            preRendered = primaryApp.iconBitmap,
                            foregroundBitmap = primaryApp.foregroundBitmap,
                            monochromeBitmap = primaryApp.monochromeBitmap,
                            isLightForeground = primaryApp.isLightForeground
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Folder,
                            contentDescription = null,
                            tint = folderTint,
                            modifier = Modifier.size((22f * item.scale.coerceIn(0.8f, 1.3f)).dp)
                        )
                    }
                    Spacer(Modifier.width(9.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = folder.name,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (primaryApp != null) "↑ ${folder.packages.size} apl." else "Folder gol",
                            style = MaterialTheme.typography.labelSmall,
                            color = folderTint,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        HomeItemKind.APP -> {
            val app = appObj ?: return
            val effectiveIconDp = (baseIconSize.value * item.scale).coerceIn(32f, 92f).dp
            AppIconItem(
                app = app,
                iconStyle = iconStyle,
                iconSize = effectiveIconDp,
                showLabel = settings.showHomeLabels,
                showBadge = settings.showNotificationBadges,
                locked = app.packageName in lockedPackages,
                enablePointerClick = false,
                onClick = {},
                onLongClick = {}
            )
        }
    }
}
