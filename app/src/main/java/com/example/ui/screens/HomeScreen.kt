package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.data.AppFolder
import com.example.data.DailyThemeConfig
import com.example.data.GestureTrigger
import com.example.data.IconStyle
import com.example.data.LauncherSettings
import com.example.data.SmartInsight
import com.example.launcher.CalendarEventItem
import com.example.launcher.DeviceStatus
import com.example.launcher.FocusProfile
import com.example.launcher.InstalledApp
import com.example.launcher.LiveNotificationItem
import com.example.launcher.LiveTimerItem
import com.example.launcher.MediaTrackState
import com.example.launcher.UsageSummaryItem
import com.example.launcher.VitroExtrasState
import com.example.launcher.WeatherState
import com.example.ui.components.AddAppToSlotSheet
import com.example.ui.components.AppIconItem
import com.example.ui.components.EditableHomeBlockWrapper
import com.example.ui.components.FreeHomeGrid
import com.example.ui.components.GlassClockHeader
import com.example.ui.components.GlassPillBar
import com.example.ui.components.GlassPillExpandedCard
import com.example.ui.components.HomeDragState
import com.example.ui.components.HomeEditToolbar
import com.example.ui.components.NativeAppWidgetCard
import com.example.ui.components.SmartWidgetStack
import com.example.ui.components.StyledAppIcon
import com.example.ui.theme.GlassFillNight
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.LocalGlassConfig
import com.example.ui.theme.parseHexColor
import kotlinx.coroutines.delay
import kotlin.math.hypot
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    settings: LauncherSettings,
    todayTheme: DailyThemeConfig,
    visibleApps: List<InstalledApp>,
    folders: List<AppFolder>,
    extras: VitroExtrasState,
    mediaState: MediaTrackState,
    torchOn: Boolean = false,
    usageItems: List<UsageSummaryItem> = emptyList(),
    calendarEvents: List<CalendarEventItem> = emptyList(),
    lockedPackages: Set<String>,
    insight: SmartInsight?,
    aiLoading: Boolean,
    aiError: String?,
    notifications: List<LiveNotificationItem>,
    liveTimers: List<LiveTimerItem> = emptyList(),
    weatherState: WeatherState = WeatherState(),
    deviceStatus: DeviceStatus,
    statusBanner: String?,
    vaultDisguised: Boolean = false,
    onDismissBanner: () -> Unit,
    onRefreshWeather: () -> Unit = {},
    onGesture: (GestureTrigger) -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenVault: () -> Unit,
    onOpenSettings: () -> Unit,
    onRefreshAi: () -> Unit,
    onLocalSort: () -> Unit,
    onSelectFocusProfile: (FocusProfile) -> Unit,
    onToggleTorch: () -> Unit = {},
    onOpenCamera: () -> Unit = {},
    onGrantUsageAccess: () -> Unit = {},
    onRefreshCalendar: () -> Unit = {},
    onAddCountdown: (String, Int) -> Unit = { _, _ -> },
    onDeleteCountdown: (String) -> Unit = {},
    onMediaPlayPause: () -> Unit,
    onMediaPrev: () -> Unit,
    onMediaNext: () -> Unit,
    onAddNote: (String) -> Unit,
    onToggleNote: (String) -> Unit,
    onDeleteNote: (String) -> Unit,
    onWidgetAdded: (Int) -> Unit,
    onWidgetRemoved: (Int) -> Unit,
    onResizeWidget: (Int, Int) -> Unit = { _, _ -> },
    onToggleWidgetHome: (Int) -> Unit = {},
    onMoveHomeBlock: (String, Int, List<String>) -> Unit = { _, _, _ -> },
    onResizeHomeBlock: (String, Float) -> Unit = { _, _ -> },
    onCycleClockAlignment: () -> Unit = {},
    onAdjustGridColumns: (Int) -> Unit = {},
    onAdjustRowsPageOne: (Int) -> Unit = {},
    onAdjustHomePageCount: (Int) -> Unit = {},
    onToggleHomeLayoutLocked: () -> Unit = {},
    onResetHomeLayout: () -> Unit = {},
    externalMovePackage: String? = null,
    onClearExternalMovePackage: () -> Unit = {},
    onMoveOrSwapHomeSlot: (fromPage: Int, fromSlot: Int, toPage: Int, toSlot: Int, seededPages: List<List<String>>) -> Unit = { _, _, _, _, _ -> },
    onPlaceAppInHomeSlot: (pageIndex: Int, slotIndex: Int, packageName: String, seededPages: List<List<String>>) -> Unit = { _, _, _, _ -> },
    onClearHomeSlot: (pageIndex: Int, slotIndex: Int, seededPages: List<List<String>>) -> Unit = { _, _, _ -> },
    onOpenFolder: (AppFolder) -> Unit,
    onToggleBatterySaver: () -> Unit,
    onGrantNotifications: () -> Unit,
    onDismissNotification: (String) -> Unit = {},
    onClearAllNotifications: () -> Unit = {},
    onLaunchApp: (InstalledApp) -> Unit,
    onAppLongClick: (InstalledApp) -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassConfig.current
    val iconStyle = IconStyle.fromRaw(settings.activeIconStyle)
    val cols = settings.gridColumns.toInt().coerceIn(3, 6)
    val rowsPageOne = extras.homeRowsPageOne.coerceIn(1, 5)
    val rowsOtherPages = 4
    val homePageCount = extras.homePageCount.coerceIn(1, 5)
    val iconSize = (48f * settings.iconScale.toFloat()).coerceIn(36f, 66f).dp

    var editHomeMode by remember { mutableStateOf(false) }
    var pillExpanded by remember { mutableStateOf(false) }
    var wallpaperPeek by remember { mutableStateOf(false) }
    var selectedSlot by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var addAppTargetSlot by remember { mutableStateOf<Pair<Int, Int>?>(null) }

    val pillHasActivity = notifications.isNotEmpty() || liveTimers.isNotEmpty() || mediaState.hasActiveController

    LaunchedEffect(pillHasActivity) {
        if (!pillHasActivity) pillExpanded = false
    }

    val focusFilteredApps = remember(visibleApps, extras.focusProfile) {
        if (extras.focusProfile == FocusProfile.ALL || extras.focusProfile.preferredKeywords.isEmpty()) {
            visibleApps
        } else {
            val matched = visibleApps.filter { app ->
                val text = "${app.label} ${app.packageName} ${app.category}".lowercase()
                extras.focusProfile.preferredKeywords.any { it in text }
            }
            if (matched.size >= 4) matched else visibleApps
        }
    }

    val appsByPackage = remember(visibleApps) { visibleApps.associateBy { it.packageName } }

    val allHomeApps = remember(settings.pinnedPackages, focusFilteredApps, visibleApps) {
        val byPkg = visibleApps.associateBy { it.packageName }
        val pinned = settings.pinnedPackages.mapNotNull { byPkg[it] }
        if (pinned.isNotEmpty()) pinned else focusFilteredApps.sortedByDescending { it.habitScore }.take(24)
    }

    val slotPages = remember(extras.homeGridSlots, allHomeApps, cols, rowsPageOne, homePageCount) {
        val page0Size = cols * rowsPageOne
        val restSize = cols * rowsOtherPages
        val seededRemaining = allHomeApps.drop(page0Size).map { it.packageName }
        List(homePageCount) { pageIdx ->
            val targetSize = if (pageIdx == 0) page0Size else restSize
            val saved = extras.homeGridSlots[pageIdx]
            if (saved != null) {
                List(targetSize) { slot -> saved.getOrNull(slot).orEmpty() }
            } else if (extras.homeGridSlots.isEmpty()) {
                val slice = if (pageIdx == 0) {
                    allHomeApps.take(page0Size).map { it.packageName }
                } else {
                    seededRemaining.drop((pageIdx - 1) * restSize).take(restSize)
                }
                List(targetSize) { slot -> slice.getOrNull(slot).orEmpty() }
            } else {
                List(targetSize) { "" }
            }
        }
    }

    // Support entering free-move directly from AppContextMenuSheet ("Mută liber pe ecranul Home")
    LaunchedEffect(externalMovePackage, slotPages) {
        val pkg = externalMovePackage ?: return@LaunchedEffect
        editHomeMode = true
        wallpaperPeek = false
        var found: Pair<Int, Int>? = null
        slotPages.forEachIndexed { pIdx, list ->
            val sIdx = list.indexOf(pkg)
            if (sIdx >= 0 && found == null) {
                found = pIdx to sIdx
            }
        }
        if (found != null) {
            selectedSlot = found
        } else {
            // Find first empty slot on page 0 or page 1 and place it, then select it
            var emptyTarget: Pair<Int, Int>? = null
            slotPages.forEachIndexed { pIdx, list ->
                val eIdx = list.indexOfFirst { it.isBlank() }
                if (eIdx >= 0 && emptyTarget == null) emptyTarget = pIdx to eIdx
            }
            val target = emptyTarget ?: (0 to (slotPages.firstOrNull()?.lastIndex ?: 0))
            onPlaceAppInHomeSlot(target.first, target.second, pkg, slotPages)
            selectedSlot = target
        }
        onClearExternalMovePackage()
    }

    LaunchedEffect(editHomeMode) {
        if (!editHomeMode) {
            selectedSlot = null
            addAppTargetSlot = null
        }
    }

    val pinnedFolders = remember(folders, extras.pinnedFolderIds) {
        val idSet = extras.pinnedFolderIds.toSet()
        folders.filter { it.id in idSet }
    }

    val recommendedApps = remember(insight, focusFilteredApps, visibleApps) {
        val fromInsight = insight?.recommendedPackages?.mapNotNull { appsByPackage[it] }.orEmpty()
        if (fromInsight.isNotEmpty()) fromInsight.take(4) else focusFilteredApps.sortedByDescending { it.habitScore }.take(4)
    }

    val dockApps = remember(settings.dockPackages, focusFilteredApps, visibleApps) {
        val docked = settings.dockPackages.mapNotNull { appsByPackage[it] }
        if (docked.isNotEmpty()) docked.take(5) else focusFilteredApps.sortedByDescending { it.habitScore }.take(4)
    }

    val visibleHomeBlocks = remember(
        extras.homeBlockOrder,
        settings.showSmartWidgets,
        extras.nativeWidgetIdsOnHome,
        pinnedFolders
    ) {
        extras.homeBlockOrder.filter { blockId ->
            when (blockId) {
                "CLOCK" -> true
                "SMART_WIDGET" -> settings.showSmartWidgets
                "NATIVE_WIDGETS" -> extras.nativeWidgetIdsOnHome.isNotEmpty()
                "PINNED_FOLDERS" -> pinnedFolders.isNotEmpty()
                "APP_GRID" -> true
                else -> false
            }
        }
    }

    val totalPagerPages = 1 + homePageCount // Page 0 = Glass Feed, Page 1+ = Free-Position Home pages
    val pagerState = rememberPagerState(initialPage = 1, pageCount = { totalPagerPages })

    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    var homeRootBounds by remember { mutableStateOf<Rect?>(null) }
    var activeDrag by remember { mutableStateOf<HomeDragState?>(null) }
    val slotRootBounds = remember(cols, rowsPageOne, homePageCount) { mutableStateMapOf<Pair<Int, Int>, Rect>() }

    val edgeThresholdPx = with(density) { 54.dp.toPx() }
    val tolerancePx = with(density) { 22.dp.toPx() }
    val dragEdgeDirection by remember {
        derivedStateOf {
            val drag = activeDrag
            val root = homeRootBounds
            if (drag == null || root == null) 0
            else {
                val relX = drag.fingerRoot.x - root.left
                when {
                    relX < edgeThresholdPx && pagerState.currentPage > 1 -> -1
                    relX > root.width - edgeThresholdPx && pagerState.currentPage < totalPagerPages - 1 -> 1
                    else -> 0
                }
            }
        }
    }

    LaunchedEffect(dragEdgeDirection, pagerState.currentPage) {
        if (dragEdgeDirection != 0) {
            delay(400L)
            val targetPage = (pagerState.currentPage + dragEdgeDirection).coerceIn(1, (totalPagerPages - 1).coerceAtLeast(1))
            if (targetPage != pagerState.currentPage) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                pagerState.animateScrollToPage(targetPage)
            }
        }
    }

    val hoverTargetSlot by remember {
        derivedStateOf {
            val drag = activeDrag ?: return@derivedStateOf null
            val activeHomeIdx = (pagerState.currentPage - 1).coerceAtLeast(0)
            val entriesOnPage = slotRootBounds.entries.filter { it.key.first == activeHomeIdx }
            val exact = entriesOnPage.firstOrNull { (_, r) -> r.contains(drag.fingerRoot) }?.key
            if (exact != null) return@derivedStateOf exact
            entriesOnPage
                .mapNotNull { (k, r) ->
                    val cx = drag.fingerRoot.x.coerceIn(r.left, r.right)
                    val cy = drag.fingerRoot.y.coerceIn(r.top, r.bottom)
                    val dist = hypot(drag.fingerRoot.x - cx, drag.fingerRoot.y - cy)
                    if (dist <= tolerancePx) k to dist else null
                }
                .minByOrNull { it.second }
                ?.first
        }
    }

    var verticalDragAccum by remember { mutableFloatStateOf(0f) }
    val contentAlpha by animateFloatAsState(
        targetValue = if (wallpaperPeek) 0f else 1f,
        label = "wallpaper_peek_alpha"
    )

    val selectedAppLabel = selectedSlot?.let { (p, s) ->
        slotPages.getOrNull(p)?.getOrNull(s)?.let { pkg -> appsByPackage[pkg]?.label }
    }

    val handleSlotTapInEdit: (Int, Int) -> Unit = { pageIdx, slotIdx ->
        val curSel = selectedSlot
        if (curSel != null) {
            if (curSel == (pageIdx to slotIdx)) {
                selectedSlot = null
            } else {
                onMoveOrSwapHomeSlot(curSel.first, curSel.second, pageIdx, slotIdx, slotPages)
                selectedSlot = null
            }
        } else {
            val existingPkg = slotPages.getOrNull(pageIdx)?.getOrNull(slotIdx).orEmpty()
            if (existingPkg.isNotBlank()) {
                selectedSlot = pageIdx to slotIdx
            } else {
                addAppTargetSlot = pageIdx to slotIdx
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { homeRootBounds = it.boundsInRoot() }
            .combinedClickable(
                interactionSource = null,
                indication = null,
                onClick = {
                    if (wallpaperPeek) wallpaperPeek = false
                    if (pillExpanded) pillExpanded = false
                },
                onDoubleClick = {
                    if (!wallpaperPeek) onGesture(GestureTrigger.DOUBLE_TAP)
                },
                onLongClick = {
                    if (!wallpaperPeek && !extras.homeLayoutLocked) {
                        editHomeMode = !editHomeMode
                    }
                }
            )
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    var multiStartY = 0f
                    var multiHandled = false
                    while (true) {
                        val event = awaitPointerEvent()
                        val pressed = event.changes.filter { it.pressed }
                        if (pressed.isEmpty()) break
                        if (pressed.size >= 2 && !multiHandled) {
                            val avgY = pressed.map { it.position.y }.average().toFloat()
                            if (multiStartY == 0f) multiStartY = avgY
                            val deltaY = multiStartY - avgY
                            val zoom = event.calculateZoom()
                            if (deltaY > 120f) {
                                multiHandled = true
                                onGesture(GestureTrigger.TWO_FINGER_SWIPE_UP)
                            } else if (zoom < 0.80f) {
                                multiHandled = true
                                onGesture(GestureTrigger.PINCH_IN)
                            }
                        }
                    }
                }
            }
            .pointerInput(pagerState.currentPage, editHomeMode, wallpaperPeek) {
                if (pagerState.currentPage > 0 && !editHomeMode && !wallpaperPeek) {
                    detectVerticalDragGestures(
                        onDragStart = { verticalDragAccum = 0f },
                        onDragEnd = {
                            when {
                                verticalDragAccum < -110f -> onGesture(GestureTrigger.SWIPE_UP)
                                verticalDragAccum > 110f -> onGesture(GestureTrigger.SWIPE_DOWN)
                            }
                            verticalDragAccum = 0f
                        },
                        onVerticalDrag = { _, dragAmount ->
                            verticalDragAccum += dragAmount
                        }
                    )
                }
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(start = 10.dp, end = 10.dp, top = 2.dp, bottom = 8.dp)
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter)
                .alpha(contentAlpha)
        ) {
            // Non-overlapping Top Bar: Left Vault | Center Notification Pill | Right Peek + Edit + Settings
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!vaultDisguised) {
                    GlassSurface(
                        modifier = Modifier
                            .clickable(onClick = onOpenVault)
                            .testTag("home_vault_button"),
                        shape = RoundedCornerShape(50),
                        elevatedAlphaBoost = 0.08f
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Fingerprint,
                                contentDescription = "Seif Privat",
                                tint = glass.accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "Seif",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                } else if (extras.focusProfile != FocusProfile.ALL) {
                    GlassSurface(
                        shape = RoundedCornerShape(50),
                        tintColor = glass.accent.copy(alpha = 0.22f)
                    ) {
                        Text(
                            text = extras.focusProfile.labelRo,
                            style = MaterialTheme.typography.labelMedium,
                            color = glass.accent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (extras.showGlassPill && pillHasActivity) {
                        GlassPillBar(
                            mediaState = mediaState,
                            deviceStatus = deviceStatus,
                            notifications = notifications,
                            liveTimers = liveTimers,
                            torchOn = torchOn,
                            onMediaPlayPause = onMediaPlayPause,
                            onMediaNext = onMediaNext,
                            onToggleTorch = onToggleTorch,
                            expanded = pillExpanded,
                            onToggleExpanded = { pillExpanded = !pillExpanded }
                        )
                    }
                }

                val topActionBg = if (glass.isDarkGlass) {
                    GlassFillNight.copy(alpha = 0.72f)
                } else {
                    Color.White.copy(alpha = if (glass.useLightTextOnWallpaper) 0.56f else 0.42f)
                }
                val topActionBorder = if (glass.isDarkGlass) {
                    Color.White.copy(alpha = 0.22f)
                } else {
                    Color.White.copy(alpha = 0.88f)
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { wallpaperPeek = !wallpaperPeek },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(topActionBg)
                            .border(1.dp, topActionBorder, CircleShape)
                            .testTag("home_wallpaper_peek_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VisibilityOff,
                            contentDescription = "Admiră fundalul",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            if (extras.homeLayoutLocked && !editHomeMode) {
                                editHomeMode = true
                            } else {
                                editHomeMode = !editHomeMode
                            }
                        },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                if (editHomeMode) glass.accent.copy(alpha = 0.28f)
                                else topActionBg
                            )
                            .border(1.dp, topActionBorder, CircleShape)
                            .testTag("home_edit_button")
                    ) {
                        Icon(
                            imageVector = when {
                                editHomeMode -> Icons.Rounded.Check
                                extras.homeLayoutLocked -> Icons.Rounded.Lock
                                else -> Icons.Rounded.DashboardCustomize
                            },
                            contentDescription = if (editHomeMode) "Termină editarea Home" else "Editează ecranul Home",
                            tint = glass.accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(topActionBg)
                            .border(1.dp, topActionBorder, CircleShape)
                            .testTag("home_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Setări și teme",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            AnimatedVisibility(visible = editHomeMode && pagerState.currentPage > 0, enter = fadeIn(), exit = fadeOut()) {
                HomeEditToolbar(
                    gridColumns = cols,
                    homeRowsPageOne = rowsPageOne,
                    homePageCount = homePageCount,
                    layoutLocked = extras.homeLayoutLocked,
                    selectedAppLabel = selectedAppLabel,
                    onAdjustColumns = onAdjustGridColumns,
                    onAdjustRows = onAdjustRowsPageOne,
                    onAdjustPages = onAdjustHomePageCount,
                    onToggleLock = onToggleHomeLayoutLocked,
                    onCancelSelection = { selectedSlot = null },
                    onResetLayout = onResetHomeLayout,
                    onDone = { editHomeMode = false },
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            AnimatedVisibility(visible = !statusBanner.isNullOrBlank(), enter = fadeIn(), exit = fadeOut()) {
                if (!statusBanner.isNullOrBlank()) {
                    GlassSurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                            .clickable(onClick = onDismissBanner),
                        shape = RoundedCornerShape(16.dp),
                        tintColor = glass.accent.copy(alpha = 0.24f),
                        elevatedAlphaBoost = 0.14f
                    ) {
                        Text(
                            text = statusBanner,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            // Multi-page HorizontalPager: Page 0 = Glass Feed, Page 1+ = Free-Position Home pages
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = activeDrag == null,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { page ->
                if (page == 0) {
                    GlassFeedPage(
                        activeProfile = extras.focusProfile,
                        mediaState = mediaState,
                        notes = extras.notes,
                        notifications = notifications,
                        topApps = visibleApps.sortedByDescending { it.habitScore }.take(4),
                        nativeWidgetIds = extras.nativeWidgetIds,
                        nativeWidgetHeights = extras.nativeWidgetHeights,
                        homeWidgetIds = extras.nativeWidgetIdsOnHome,
                        usageItems = usageItems,
                        hasUsageAccess = deviceStatus.hasUsageStatsAccess,
                        calendarEvents = calendarEvents,
                        countdowns = extras.countdowns,
                        torchOn = torchOn,
                        iconStyle = iconStyle,
                        hasNotificationAccess = deviceStatus.hasNotificationAccess,
                        onSelectProfile = onSelectFocusProfile,
                        onToggleTorch = onToggleTorch,
                        onOpenCamera = onOpenCamera,
                        onOpenSearch = onOpenSearch,
                        onOpenSettings = onOpenSettings,
                        onGrantUsageAccess = onGrantUsageAccess,
                        onRefreshCalendar = onRefreshCalendar,
                        onAddCountdown = onAddCountdown,
                        onDeleteCountdown = onDeleteCountdown,
                        onMediaPlayPause = onMediaPlayPause,
                        onMediaPrev = onMediaPrev,
                        onMediaNext = onMediaNext,
                        onAddNote = onAddNote,
                        onToggleNote = onToggleNote,
                        onDeleteNote = onDeleteNote,
                        onGrantNotifications = onGrantNotifications,
                        onLaunchApp = onLaunchApp,
                        onWidgetAdded = onWidgetAdded,
                        onWidgetRemoved = onWidgetRemoved,
                        onResizeWidget = onResizeWidget,
                        onToggleWidgetHome = onToggleWidgetHome
                    )
                } else {
                    val homeIdx = page - 1
                    val pageSlots = slotPages.getOrElse(homeIdx) { emptyList() }

                    if (homeIdx == 0) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(top = 4.dp, bottom = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val pageTitle = extras.pageTitles[0].orEmpty()
                            if (pageTitle.isNotBlank()) {
                                Text(
                                    text = pageTitle,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = glass.accent,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                            }
                            if (extras.oneHandMode) {
                                Spacer(Modifier.height(52.dp))
                            }

                            visibleHomeBlocks.forEachIndexed { bIdx, blockId ->
                                val canMoveUp = bIdx > 0
                                val canMoveDown = bIdx < visibleHomeBlocks.lastIndex
                                when (blockId) {
                                    "CLOCK" -> {
                                        val clockScale = extras.homeBlockScales["CLOCK"] ?: 1.0f
                                        EditableHomeBlockWrapper(
                                            title = "Ceas",
                                            editMode = editHomeMode,
                                            canMoveUp = canMoveUp,
                                            canMoveDown = canMoveDown,
                                            scalePercent = (clockScale * 100).toInt(),
                                            alignmentValue = extras.clockAlignment,
                                            onMoveUp = { onMoveHomeBlock("CLOCK", -1, visibleHomeBlocks) },
                                            onMoveDown = { onMoveHomeBlock("CLOCK", +1, visibleHomeBlocks) },
                                            onResizeMinus = { onResizeHomeBlock("CLOCK", -0.08f) },
                                            onResizePlus = { onResizeHomeBlock("CLOCK", +0.08f) },
                                            onCycleAlignment = onCycleClockAlignment
                                        ) {
                                            GlassClockHeader(
                                                todayTheme = todayTheme,
                                                deviceStatus = deviceStatus,
                                                batterySaverGlass = settings.batterySaverGlass,
                                                weatherState = weatherState,
                                                onRefreshWeather = onRefreshWeather,
                                                onToggleBatterySaver = onToggleBatterySaver,
                                                onClockLongClick = onOpenVault,
                                                clockScale = clockScale,
                                                clockAlignment = extras.clockAlignment
                                            )
                                        }
                                    }

                                    "SMART_WIDGET" -> {
                                        val widgetScale = extras.homeBlockScales["SMART_WIDGET"] ?: 1.0f
                                        EditableHomeBlockWrapper(
                                            title = "Widget AI",
                                            editMode = editHomeMode,
                                            canMoveUp = canMoveUp,
                                            canMoveDown = canMoveDown,
                                            scalePercent = (widgetScale * 100).toInt(),
                                            onMoveUp = { onMoveHomeBlock("SMART_WIDGET", -1, visibleHomeBlocks) },
                                            onMoveDown = { onMoveHomeBlock("SMART_WIDGET", +1, visibleHomeBlocks) },
                                            onResizeMinus = { onResizeHomeBlock("SMART_WIDGET", -0.08f) },
                                            onResizePlus = { onResizeHomeBlock("SMART_WIDGET", +0.08f) }
                                        ) {
                                            SmartWidgetStack(
                                                insight = insight,
                                                recommendedApps = recommendedApps,
                                                iconStyle = iconStyle,
                                                aiLoading = aiLoading,
                                                aiError = aiError,
                                                notifications = notifications,
                                                hasNotificationAccess = deviceStatus.hasNotificationAccess,
                                                deviceStatus = deviceStatus,
                                                onRefreshAi = onRefreshAi,
                                                onLocalSort = onLocalSort,
                                                onLaunchApp = onLaunchApp,
                                                onOpenNotificationApp = { pkg ->
                                                    appsByPackage[pkg]?.let(onLaunchApp)
                                                },
                                                onGrantNotificationAccess = onGrantNotifications,
                                                compactScale = widgetScale
                                            )
                                        }
                                    }

                                    "NATIVE_WIDGETS" -> {
                                        val firstWidgetId = extras.nativeWidgetIdsOnHome.firstOrNull()
                                        EditableHomeBlockWrapper(
                                            title = "Widgeturi Android",
                                            editMode = editHomeMode,
                                            canMoveUp = canMoveUp,
                                            canMoveDown = canMoveDown,
                                            scalePercent = firstWidgetId?.let { extras.nativeWidgetHeights[it] ?: 140 },
                                            onMoveUp = { onMoveHomeBlock("NATIVE_WIDGETS", -1, visibleHomeBlocks) },
                                            onMoveDown = { onMoveHomeBlock("NATIVE_WIDGETS", +1, visibleHomeBlocks) },
                                            onResizeMinus = firstWidgetId?.let { { onResizeWidget(it, -24) } },
                                            onResizePlus = firstWidgetId?.let { { onResizeWidget(it, +24) } }
                                        ) {
                                            NativeAppWidgetCard(
                                                widgetIds = extras.nativeWidgetIdsOnHome,
                                                onWidgetAdded = onWidgetAdded,
                                                onWidgetRemoved = onWidgetRemoved,
                                                widgetHeights = extras.nativeWidgetHeights,
                                                homeWidgetIds = extras.nativeWidgetIdsOnHome,
                                                onResizeWidget = onResizeWidget,
                                                onTogglePinHome = onToggleWidgetHome,
                                                showHeader = editHomeMode
                                            )
                                        }
                                    }

                                    "PINNED_FOLDERS" -> {
                                        EditableHomeBlockWrapper(
                                            title = "Foldere inteligente",
                                            editMode = editHomeMode,
                                            canMoveUp = canMoveUp,
                                            canMoveDown = canMoveDown,
                                            onMoveUp = { onMoveHomeBlock("PINNED_FOLDERS", -1, visibleHomeBlocks) },
                                            onMoveDown = { onMoveHomeBlock("PINNED_FOLDERS", +1, visibleHomeBlocks) }
                                        ) {
                                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                items(pinnedFolders, key = { it.id }) { folder ->
                                                    val folderTint = extras.folderAccentHexes[folder.id]
                                                        ?.let { parseHexColor(it) } ?: glass.accent
                                                    val primaryApp = folder.packages.firstNotNullOfOrNull { appsByPackage[it] }
                                                    var folderDragY by remember(folder.id) { mutableFloatStateOf(0f) }
                                                    var folderSwipeHandled by remember(folder.id) { mutableStateOf(false) }

                                                    GlassSurface(
                                                        shape = RoundedCornerShape(20.dp),
                                                        tintColor = folderTint.copy(alpha = 0.16f),
                                                        modifier = Modifier
                                                            .minimumInteractiveComponentSize()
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
                                                            .testTag("smart_folder_stack_${folder.id}")
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            if (primaryApp != null) {
                                                    StyledAppIcon(
                                                        drawable = primaryApp.icon,
                                                        label = primaryApp.label,
                                                        iconStyle = iconStyle,
                                                        size = 34.dp,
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
                                                        modifier = Modifier.size(22.dp)
                                                    )
                                                }
                                                Spacer(Modifier.width(9.dp))
                                                Column {
                                                    Text(
                                                        text = folder.name,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = if (primaryApp != null) {
                                                            "↑ ${folder.packages.size} apl."
                                                        } else {
                                                            "Folder gol"
                                                        },
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = folderTint,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        "APP_GRID" -> {
                            EditableHomeBlockWrapper(
                                title = "Aplicații",
                                editMode = editHomeMode,
                                canMoveUp = canMoveUp,
                                canMoveDown = canMoveDown,
                                scalePercent = (settings.iconScale * 100).toInt(),
                                onMoveUp = { onMoveHomeBlock("APP_GRID", -1, visibleHomeBlocks) },
                                onMoveDown = { onMoveHomeBlock("APP_GRID", +1, visibleHomeBlocks) },
                                onResizeMinus = { onResizeHomeBlock("APP_GRID", -0.08f) },
                                onResizePlus = { onResizeHomeBlock("APP_GRID", +0.08f) }
                            ) {
                                if (visibleApps.isEmpty()) {
                                    GlassSurface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(20.dp)
                                    ) {
                                        Box(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                                            Text(
                                                text = "Aplicațiile instalate vor apărea aici imediat ce se finalizează indexarea.",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                } else {
                                    FreeHomeGrid(
                                        pageIndex = 0,
                                        slots = pageSlots,
                                        appsByPackage = appsByPackage,
                                        cols = cols,
                                        rows = rowsPageOne,
                                        iconStyle = iconStyle,
                                        iconSize = iconSize,
                                        showLabels = settings.showHomeLabels,
                                        showBadges = settings.showNotificationBadges,
                                        lockedPackages = lockedPackages,
                                        editMode = editHomeMode,
                                        selectedSlot = selectedSlot,
                                        activeDrag = activeDrag,
                                        hoverTargetSlot = hoverTargetSlot,
                                        onRegisterSlotBounds = { pIdx, sIdx, rect ->
                                            slotRootBounds[pIdx to sIdx] = rect
                                        },
                                        onStartDrag = { pIdx, sIdx, app, fingerRoot ->
                                            activeDrag = HomeDragState(pIdx, sIdx, app, fingerRoot)
                                        },
                                        onUpdateDrag = { fingerRoot ->
                                            activeDrag = activeDrag?.copy(fingerRoot = fingerRoot)
                                        },
                                        onEndDrag = {
                                            val drag = activeDrag
                                            val target = hoverTargetSlot
                                            if (drag != null && target != null && (target.first != drag.fromPage || target.second != drag.fromSlot)) {
                                                onMoveOrSwapHomeSlot(drag.fromPage, drag.fromSlot, target.first, target.second, slotPages)
                                            }
                                            activeDrag = null
                                        },
                                        onCancelDrag = { activeDrag = null },
                                        onTapSlotInEdit = handleSlotTapInEdit,
                                        onClearSlot = { p, s ->
                                            if (selectedSlot == (p to s)) selectedSlot = null
                                            onClearHomeSlot(p, s, slotPages)
                                        },
                                        onLaunchApp = onLaunchApp,
                                        onAppLongClick = onAppLongClick
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(top = 8.dp, bottom = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val pageTitle = extras.pageTitles[homeIdx].orEmpty()
                if (pageTitle.isNotBlank()) {
                    Text(
                        text = pageTitle,
                        style = MaterialTheme.typography.labelLarge,
                        color = glass.accent,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
                FreeHomeGrid(
                    pageIndex = homeIdx,
                    slots = pageSlots,
                    appsByPackage = appsByPackage,
                    cols = cols,
                    rows = rowsOtherPages,
                    iconStyle = iconStyle,
                    iconSize = iconSize,
                    showLabels = settings.showHomeLabels,
                    showBadges = settings.showNotificationBadges,
                    lockedPackages = lockedPackages,
                    editMode = editHomeMode,
                    selectedSlot = selectedSlot,
                    activeDrag = activeDrag,
                    hoverTargetSlot = hoverTargetSlot,
                    onRegisterSlotBounds = { pIdx, sIdx, rect ->
                        slotRootBounds[pIdx to sIdx] = rect
                    },
                    onStartDrag = { pIdx, sIdx, app, fingerRoot ->
                        activeDrag = HomeDragState(pIdx, sIdx, app, fingerRoot)
                    },
                    onUpdateDrag = { fingerRoot ->
                        activeDrag = activeDrag?.copy(fingerRoot = fingerRoot)
                    },
                    onEndDrag = {
                        val drag = activeDrag
                        val target = hoverTargetSlot
                        if (drag != null && target != null && (target.first != drag.fromPage || target.second != drag.fromSlot)) {
                            onMoveOrSwapHomeSlot(drag.fromPage, drag.fromSlot, target.first, target.second, slotPages)
                        }
                        activeDrag = null
                    },
                    onCancelDrag = { activeDrag = null },
                    onTapSlotInEdit = handleSlotTapInEdit,
                    onClearSlot = { p, s ->
                        if (selectedSlot == (p to s)) selectedSlot = null
                        onClearHomeSlot(p, s, slotPages)
                    },
                    onLaunchApp = onLaunchApp,
                    onAppLongClick = onAppLongClick
                )
            }
        }
                }
            }

            // Sleek pager dots indicator (Feed dot + Home page dots)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (i in 0 until totalPagerPages) {
                    val active = pagerState.currentPage == i
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .height(6.dp)
                            .width(if (active) 20.dp else 6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (active) glass.accent
                                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.28f)
                            )
                    )
                }
            }

            // Floating Liquid Glass Dock (no drawer button; swipe up from bottom of dock opens App Drawer)
            var dockDragY by remember { mutableFloatStateOf(0f) }
            var dockSwipeHandled by remember { mutableStateOf(false) }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(wallpaperPeek, editHomeMode) {
                        if (!wallpaperPeek) {
                            detectVerticalDragGestures(
                                onDragStart = {
                                    dockDragY = 0f
                                    dockSwipeHandled = false
                                },
                                onDragEnd = {
                                    if (!dockSwipeHandled && dockDragY < -40f) {
                                        onOpenDrawer()
                                    }
                                    dockDragY = 0f
                                    dockSwipeHandled = false
                                },
                                onDragCancel = {
                                    dockDragY = 0f
                                    dockSwipeHandled = false
                                },
                                onVerticalDrag = { change, dragAmount ->
                                    if (dragAmount < 0f || dockDragY < 0f) {
                                        dockDragY += dragAmount
                                        change.consume()
                                        if (!dockSwipeHandled && dockDragY < -72f) {
                                            dockSwipeHandled = true
                                            onOpenDrawer()
                                        }
                                    }
                                }
                            )
                        }
                    },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                GlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_dock_surface"),
                    shape = RoundedCornerShape(26.dp),
                    elevatedAlphaBoost = 0.14f
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        dockApps.forEach { app ->
                            AppIconItem(
                                app = app,
                                iconStyle = iconStyle,
                                iconSize = (iconSize.value * 0.90f).dp,
                                showLabel = false,
                                showBadge = settings.showNotificationBadges,
                                locked = app.packageName in lockedPackages,
                                onClick = { onLaunchApp(app) },
                                onLongClick = { onAppLongClick(app) }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(5.dp))
                Box(
                    modifier = Modifier
                        .width(40.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.28f))
                        .testTag("dock_swipe_handle")
                )
            }
        }

        // Floating expanded Live Island card rendered cleanly BELOW top bar buttons with dim backdrop scrim
        if (pillExpanded && pillHasActivity && !wallpaperPeek) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(25f)
                    .background(Color.Black.copy(alpha = if (glass.isDarkGlass) 0.56f else 0.42f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { pillExpanded = false }
            ) {
                GlassPillExpandedCard(
                    notifications = notifications,
                    liveTimers = liveTimers,
                    mediaState = mediaState,
                    onMediaPlayPause = onMediaPlayPause,
                    onMediaPrev = onMediaPrev,
                    onMediaNext = onMediaNext,
                    onOpenNotificationApp = { pkg ->
                        appsByPackage[pkg]?.let(onLaunchApp)
                    },
                    onDismissNotification = onDismissNotification,
                    onClearAllNotifications = onClearAllNotifications,
                    onDismiss = { pillExpanded = false },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 56.dp, start = 10.dp, end = 10.dp)
                        .widthIn(max = 640.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {}
                )
            }
        }

        // Wallpaper Peek restore chip at the bottom
        AnimatedVisibility(
            visible = wallpaperPeek,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 18.dp)
                .zIndex(30f)
        ) {
            GlassSurface(
                shape = RoundedCornerShape(50),
                elevatedAlphaBoost = 0.22f,
                modifier = Modifier
                    .clickable { wallpaperPeek = false }
                    .testTag("home_wallpaper_restore_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Visibility,
                        contentDescription = "Afișează launcherul",
                        tint = glass.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Arată ecranul Home",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Edge page-turn guides & full-screen floating drag icon (One UI style across Home pages)
        val curDrag = activeDrag
        val rootRect = homeRootBounds
        if (curDrag != null && rootRect != null) {
            if (pagerState.currentPage > 1) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .fillMaxHeight(0.42f)
                        .width(28.dp)
                        .clip(RoundedCornerShape(topEnd = 20.dp, bottomEnd = 20.dp))
                        .background(
                            if (dragEdgeDirection == -1) glass.accent.copy(alpha = 0.42f)
                            else glass.accent.copy(alpha = 0.14f)
                        )
                        .zIndex(55f),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "Pagina anterioară",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            if (pagerState.currentPage < totalPagerPages - 1) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight(0.42f)
                        .width(28.dp)
                        .clip(RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp))
                        .background(
                            if (dragEdgeDirection == 1) glass.accent.copy(alpha = 0.42f)
                            else glass.accent.copy(alpha = 0.14f)
                        )
                        .zIndex(55f),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Pagina următoare",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            val iconHalfPx = with(density) { (iconSize / 2).toPx() }
            val localX = (curDrag.fingerRoot.x - rootRect.left - iconHalfPx).roundToInt()
            val localY = (curDrag.fingerRoot.y - rootRect.top - iconHalfPx * 1.15f).roundToInt()
            Box(
                modifier = Modifier
                    .zIndex(75f)
                    .offset { IntOffset(localX, localY) }
                    .scale(1.16f)
                    .alpha(0.95f)
            ) {
                StyledAppIcon(
                    drawable = curDrag.app.icon,
                    label = curDrag.app.label,
                    iconStyle = iconStyle,
                    size = iconSize,
                    preRendered = curDrag.app.iconBitmap,
                    foregroundBitmap = curDrag.app.foregroundBitmap,
                    monochromeBitmap = curDrag.app.monochromeBitmap,
                    isLightForeground = curDrag.app.isLightForeground
                )
            }
        }

        addAppTargetSlot?.let { (pIdx, sIdx) ->
            AddAppToSlotSheet(
                apps = visibleApps,
                iconStyle = iconStyle,
                onPickApp = { pickedApp ->
                    onPlaceAppInHomeSlot(pIdx, sIdx, pickedApp.packageName, slotPages)
                },
                onDismiss = { addAppTargetSlot = null }
            )
        }
    }
}
