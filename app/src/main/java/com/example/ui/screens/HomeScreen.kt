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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import kotlin.math.max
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
    onSetWidgetHeight: (Int, Int) -> Unit = { _, _ -> },
    onToggleWidgetHome: (Int) -> Unit = {},
    onMoveHomeBlock: (String, Int, List<String>) -> Unit = { _, _, _ -> },
    onResizeHomeBlock: (String, Float) -> Unit = { _, _ -> },
    onCycleClockAlignment: () -> Unit = {},
    onMoveOrSwapHomeSlot: (Int, Int, Int, Int, List<List<String>>) -> Unit = { _, _, _, _, _ -> },
    onPlaceAppInHomeSlot: (Int, Int, String, List<List<String>>) -> Unit = { _, _, _, _ -> },
    onClearHomeSlot: (Int, Int, List<List<String>>) -> Unit = { _, _, _ -> },
    onAdjustHomePageCount: (Int) -> Unit = {},
    onToggleHomeLayoutLocked: () -> Unit = {},
    onResetHomeLayout: () -> Unit = {},
    externalMovePackage: String? = null,
    onClearExternalMovePackage: () -> Unit = {},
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
    val baseIconSize = (48f * settings.iconScale.toFloat()).coerceIn(36f, 66f).dp
    val cols = settings.gridColumns.toInt().coerceIn(3, 6)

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

    // Build cleanly aligned Home grid pages:
    // Page 0 holds up to 5 rows (20+ slots) so apps can drop anywhere down to the Dock.
    // Page 1+ holds up to 6 rows (24+ slots) spanning the full screen height.
    val page0Capacity = cols * 5
    val extraPageCapacity = cols * 6

    val slotPages = remember(extras.homeGridSlots, extras.homePageCount, allHomeApps, appsByPackage, cols) {
        val saved = extras.homeGridSlots
        val highestSavedPage = (saved.keys.maxOrNull() ?: 0) + 1
        val desiredPages = max(extras.homePageCount, highestSavedPage).coerceIn(1, 5)

        if (saved.isNotEmpty()) {
            val built = (0 until desiredPages).map { p ->
                val cap = if (p == 0) page0Capacity else extraPageCapacity
                val existing = saved[p].orEmpty()
                MutableList(max(cap, existing.size)) { idx ->
                    val pkg = existing.getOrNull(idx).orEmpty()
                    if (pkg in appsByPackage) pkg else ""
                }.toList()
            }
            // If new pinned apps were added outside saved slots, append them to first free cell
            val alreadyPlaced = built.flatten().filter { it.isNotBlank() }.toMutableSet()
            val missing = allHomeApps.filter { it.packageName !in alreadyPlaced }
            if (missing.isEmpty()) built
            else {
                val mutable = built.map { it.toMutableList() }.toMutableList()
                missing.forEach { app ->
                    var placed = false
                    for (p in mutable.indices) {
                        val emptyIdx = mutable[p].indexOfFirst { it.isBlank() }
                        if (emptyIdx >= 0) {
                            mutable[p][emptyIdx] = app.packageName
                            placed = true
                            break
                        }
                    }
                    if (!placed && mutable.size < 5) {
                        val newPage = MutableList(extraPageCapacity) { "" }
                        newPage[0] = app.packageName
                        mutable.add(newPage)
                    }
                }
                mutable.map { it.toList() }
            }
        } else {
            val firstPageSeedCount = (cols * 2).coerceAtLeast(8)
            val page0Apps = allHomeApps.take(firstPageSeedCount)
            val remainingApps = allHomeApps.drop(firstPageSeedCount)
            val pageCountNeeded = max(
                desiredPages,
                if (remainingApps.isEmpty()) 1 else 1 + ((remainingApps.size + extraPageCapacity - 1) / extraPageCapacity)
            ).coerceIn(1, 5)

            (0 until pageCountNeeded).map { p ->
                val cap = if (p == 0) page0Capacity else extraPageCapacity
                val list = MutableList(cap) { "" }
                if (p == 0) {
                    page0Apps.forEachIndexed { idx, app ->
                        if (idx < cap) list[idx] = app.packageName
                    }
                } else {
                    val start = (p - 1) * extraPageCapacity
                    remainingApps.drop(start).take(cap).forEachIndexed { idx, app ->
                        list[idx] = app.packageName
                    }
                }
                list.toList()
            }
        }
    }

    val totalPagerPages = 1 + slotPages.size // Page 0 = Glass Feed, Page 1+ = Aligned Home Pages
    val pagerState = rememberPagerState(initialPage = 1, pageCount = { totalPagerPages })

    // Support moving an app from Drawer / Folder directly onto an aligned Home slot
    LaunchedEffect(externalMovePackage, slotPages) {
        val pkg = externalMovePackage ?: return@LaunchedEffect
        editHomeMode = true
        wallpaperPeek = false
        var found: Pair<Int, Int>? = null
        slotPages.forEachIndexed { pIdx, list ->
            if (found == null) {
                val sIdx = list.indexOf(pkg)
                if (sIdx >= 0) found = pIdx to sIdx
            }
        }
        if (found != null) {
            selectedSlot = found
            val targetPager = (found!!.first + 1).coerceIn(1, (totalPagerPages - 1).coerceAtLeast(1))
            if (pagerState.currentPage != targetPager) pagerState.animateScrollToPage(targetPager)
        } else {
            val activeHomePage = (pagerState.currentPage - 1).coerceIn(0, slotPages.lastIndex)
            val emptyIdx = slotPages[activeHomePage].indexOfFirst { it.isBlank() }
            if (emptyIdx >= 0) {
                onPlaceAppInHomeSlot(activeHomePage, emptyIdx, pkg, slotPages)
                selectedSlot = activeHomePage to emptyIdx
            } else {
                var targetSlot: Pair<Int, Int>? = null
                for (p in slotPages.indices) {
                    val idx = slotPages[p].indexOfFirst { it.isBlank() }
                    if (idx >= 0) {
                        targetSlot = p to idx
                        break
                    }
                }
                targetSlot?.let { (p, s) ->
                    onPlaceAppInHomeSlot(p, s, pkg, slotPages)
                    selectedSlot = p to s
                    val targetPager = (p + 1).coerceIn(1, (totalPagerPages - 1).coerceAtLeast(1))
                    if (pagerState.currentPage != targetPager) pagerState.animateScrollToPage(targetPager)
                }
            }
        }
        onClearExternalMovePackage()
    }

    LaunchedEffect(editHomeMode) {
        if (!editHomeMode) {
            selectedSlot = null
            addAppTargetSlot = null
        }
    }

    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    var homeRootBounds by remember { mutableStateOf<Rect?>(null) }
    var activeDrag by remember { mutableStateOf<HomeDragState?>(null) }
    val slotBoundsByPage = remember { mutableStateMapOf<Int, MutableMap<Int, Rect>>() }

    val activeHomePageIndex = (pagerState.currentPage - 1).coerceIn(0, (slotPages.size - 1).coerceAtLeast(0))

    val hoverTargetSlot by remember(activeHomePageIndex) {
        derivedStateOf {
            val drag = activeDrag ?: return@derivedStateOf null
            val pageSlots = slotBoundsByPage[activeHomePageIndex] ?: return@derivedStateOf null
            val exact = pageSlots.entries.firstOrNull { (_, rect) -> rect.contains(drag.fingerRoot) }
            if (exact != null) {
                activeHomePageIndex to exact.key
            } else {
                // Snap to nearest cell center within generous touch radius so full-height dragging never misses
                val nearest = pageSlots.entries.minByOrNull { (_, rect) ->
                    (rect.center - drag.fingerRoot).getDistance()
                }
                val maxSnapDist = with(density) { 54.dp.toPx() }
                if (nearest != null && (nearest.value.center - drag.fingerRoot).getDistance() <= maxSnapDist) {
                    activeHomePageIndex to nearest.key
                } else null
            }
        }
    }

    val edgeThresholdPx = with(density) { 42.dp.toPx() }
    val dragEdgeDirection by remember {
        derivedStateOf {
            val drag = activeDrag
            val root = homeRootBounds
            if (drag == null || root == null) 0
            else {
                val relX = drag.fingerRoot.x - root.left
                when {
                    relX < edgeThresholdPx && pagerState.currentPage > 1 -> -1
                    relX > root.width - edgeThresholdPx && (pagerState.currentPage < totalPagerPages - 1 || slotPages.size < 5) -> 1
                    else -> 0
                }
            }
        }
    }

    LaunchedEffect(dragEdgeDirection, pagerState.currentPage, totalPagerPages, slotPages.size) {
        if (dragEdgeDirection != 0) {
            delay(430L)
            if (dragEdgeDirection == 1 && pagerState.currentPage == totalPagerPages - 1 && slotPages.size < 5) {
                onAdjustHomePageCount(+1)
                delay(120L)
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                pagerState.animateScrollToPage((pagerState.currentPage + 1).coerceAtMost(5))
            } else {
                val targetPage = (pagerState.currentPage + dragEdgeDirection).coerceIn(1, (totalPagerPages - 1).coerceAtLeast(1))
                if (targetPage != pagerState.currentPage) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    pagerState.animateScrollToPage(targetPage)
                }
            }
        }
    }

    val commitSlotDrag: () -> Unit = {
        val drag = activeDrag
        val target = hoverTargetSlot
        if (drag != null && target != null) {
            onMoveOrSwapHomeSlot(drag.fromPage, drag.fromSlot, target.first, target.second, slotPages)
        }
        activeDrag = null
    }

    var verticalDragAccum by remember { mutableFloatStateOf(0f) }
    val contentAlpha by animateFloatAsState(
        targetValue = if (wallpaperPeek) 0f else 1f,
        label = "wallpaper_peek_alpha"
    )

    val selectedAppLabel = remember(selectedSlot, slotPages, appsByPackage) {
        selectedSlot?.let { (p, s) ->
            val pkg = slotPages.getOrNull(p)?.getOrNull(s).orEmpty()
            appsByPackage[pkg]?.label
        }
    }

    val visibleHomeBlocks = remember(extras.homeBlockOrder, extras.nativeWidgetIdsOnHome, pinnedFolders) {
        extras.homeBlockOrder.filter { blockId ->
            when (blockId) {
                "NATIVE_WIDGETS" -> extras.nativeWidgetIdsOnHome.isNotEmpty()
                "PINNED_FOLDERS" -> pinnedFolders.isNotEmpty()
                else -> true
            }
        }
    }

    val stepDragThresholdPx = with(density) { 20.dp.toPx() }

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
                    if (!wallpaperPeek && activeDrag == null) onGesture(GestureTrigger.DOUBLE_TAP)
                },
                onLongClick = {
                    if (!wallpaperPeek && !extras.homeLayoutLocked && activeDrag == null) {
                        editHomeMode = !editHomeMode
                    }
                }
            )
            .pointerInput(editHomeMode) {
                if (!editHomeMode) {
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
            }
            .pointerInput(pagerState.currentPage, editHomeMode, wallpaperPeek, activeDrag == null) {
                if (pagerState.currentPage > 0 && !editHomeMode && !wallpaperPeek && activeDrag == null) {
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
                .padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 8.dp)
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter)
                .alpha(contentAlpha)
        ) {
            // Aligned Top Bar: Left Vault | Center Live Pill | Right Peek + Edit + Settings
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
                    GlassFillNight.copy(alpha = 0.68f)
                } else {
                    Color.White.copy(alpha = if (glass.useLightTextOnWallpaper) 0.36f else 0.24f)
                }
                val topActionBorder = if (glass.isDarkGlass) {
                    Color.White.copy(alpha = 0.22f)
                } else {
                    Color.White.copy(alpha = 0.78f)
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
                        onClick = { editHomeMode = !editHomeMode },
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
                    layoutLocked = extras.homeLayoutLocked,
                    selectedAppLabel = selectedAppLabel,
                    onToggleLock = onToggleHomeLayoutLocked,
                    onCancelSelection = { selectedSlot = null },
                    onResetLayout = {
                        selectedSlot = null
                        onResetHomeLayout()
                    },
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

            // Clean One UI-aligned Multi-page HorizontalPager: Page 0 = Glass Feed, Page 1+ = Aligned Home Pages
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = activeDrag == null,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(top = 6.dp)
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
                        onSetWidgetHeight = onSetWidgetHeight,
                        onToggleWidgetHome = onToggleWidgetHome
                    )
                } else {
                    val homeIdx = page - 1
                    val pageSlots = slotPages.getOrNull(homeIdx).orEmpty()

                    val handleSlotTapInEdit: (Int, Int) -> Unit = { p, s ->
                        val cur = selectedSlot
                        val tappedPkg = slotPages.getOrNull(p)?.getOrNull(s).orEmpty()
                        if (cur != null) {
                            if (cur == (p to s)) {
                                selectedSlot = null
                            } else {
                                onMoveOrSwapHomeSlot(cur.first, cur.second, p, s, slotPages)
                                selectedSlot = null
                            }
                        } else if (tappedPkg.isNotBlank()) {
                            selectedSlot = p to s
                        } else {
                            addAppTargetSlot = p to s
                        }
                    }

                    if (homeIdx == 0) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            visibleHomeBlocks.forEachIndexed { idx, blockId ->
                                val canUp = idx > 0
                                val canDown = idx < visibleHomeBlocks.lastIndex

                                when (blockId) {
                                    "CLOCK" -> {
                                        val scale = extras.homeBlockScales["CLOCK"] ?: 1.0f
                                        var clockDragAccum by remember { mutableFloatStateOf(0f) }
                                        EditableHomeBlockWrapper(
                                            title = "Ceas",
                                            editMode = editHomeMode,
                                            canMoveUp = canUp,
                                            canMoveDown = canDown,
                                            scalePercent = (scale * 100f).roundToInt(),
                                            alignmentValue = extras.clockAlignment,
                                            onMoveUp = { onMoveHomeBlock("CLOCK", -1, visibleHomeBlocks) },
                                            onMoveDown = { onMoveHomeBlock("CLOCK", +1, visibleHomeBlocks) },
                                            onDragResizeDeltaPx = { dy ->
                                                clockDragAccum += dy
                                                if (clockDragAccum >= stepDragThresholdPx) {
                                                    clockDragAccum -= stepDragThresholdPx
                                                    onResizeHomeBlock("CLOCK", +0.05f)
                                                } else if (clockDragAccum <= -stepDragThresholdPx) {
                                                    clockDragAccum += stepDragThresholdPx
                                                    onResizeHomeBlock("CLOCK", -0.05f)
                                                }
                                            },
                                            onCycleAlignment = onCycleClockAlignment
                                        ) {
                                            GlassClockHeader(
                                                todayTheme = todayTheme,
                                                deviceStatus = deviceStatus,
                                                batterySaverGlass = settings.batterySaverGlass,
                                                weatherState = weatherState,
                                                onRefreshWeather = onRefreshWeather,
                                                onToggleBatterySaver = onToggleBatterySaver,
                                                onClockLongClick = { if (!extras.homeLayoutLocked) editHomeMode = true },
                                                clockScale = scale,
                                                clockAlignment = extras.clockAlignment
                                            )
                                        }
                                    }

                                    "SMART_WIDGET" -> {
                                        val scale = extras.homeBlockScales["SMART_WIDGET"] ?: 1.0f
                                        var smartDragAccum by remember { mutableFloatStateOf(0f) }
                                        EditableHomeBlockWrapper(
                                            title = "Widget AI",
                                            editMode = editHomeMode,
                                            canMoveUp = canUp,
                                            canMoveDown = canDown,
                                            scalePercent = (scale * 100f).roundToInt(),
                                            onMoveUp = { onMoveHomeBlock("SMART_WIDGET", -1, visibleHomeBlocks) },
                                            onMoveDown = { onMoveHomeBlock("SMART_WIDGET", +1, visibleHomeBlocks) },
                                            onDragResizeDeltaPx = { dy ->
                                                smartDragAccum += dy
                                                if (smartDragAccum >= stepDragThresholdPx) {
                                                    smartDragAccum -= stepDragThresholdPx
                                                    onResizeHomeBlock("SMART_WIDGET", +0.05f)
                                                } else if (smartDragAccum <= -stepDragThresholdPx) {
                                                    smartDragAccum += stepDragThresholdPx
                                                    onResizeHomeBlock("SMART_WIDGET", -0.05f)
                                                }
                                            }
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
                                                onOpenNotificationApp = { pkg -> appsByPackage[pkg]?.let(onLaunchApp) },
                                                onGrantNotificationAccess = onGrantNotifications,
                                                compactScale = scale
                                            )
                                        }
                                    }

                                    "NATIVE_WIDGETS" -> {
                                        val homeWidgets = extras.nativeWidgetIdsOnHome.filter { it in extras.nativeWidgetIds }
                                        val firstWidgetId = homeWidgets.firstOrNull()
                                        var nativeDragAccum by remember { mutableFloatStateOf(0f) }
                                        EditableHomeBlockWrapper(
                                            title = "Widget Android",
                                            editMode = editHomeMode,
                                            canMoveUp = canUp,
                                            canMoveDown = canDown,
                                            scalePercent = firstWidgetId?.let { extras.nativeWidgetHeights[it] ?: 140 },
                                            onMoveUp = { onMoveHomeBlock("NATIVE_WIDGETS", -1, visibleHomeBlocks) },
                                            onMoveDown = { onMoveHomeBlock("NATIVE_WIDGETS", +1, visibleHomeBlocks) },
                                            onDragResizeDeltaPx = if (firstWidgetId != null) {
                                                { dy ->
                                                    nativeDragAccum += dy
                                                    val curH = extras.nativeWidgetHeights[firstWidgetId] ?: 140
                                                    if (nativeDragAccum >= stepDragThresholdPx) {
                                                        nativeDragAccum -= stepDragThresholdPx
                                                        onSetWidgetHeight(firstWidgetId, (curH + 16).coerceIn(84, 380))
                                                    } else if (nativeDragAccum <= -stepDragThresholdPx) {
                                                        nativeDragAccum += stepDragThresholdPx
                                                        onSetWidgetHeight(firstWidgetId, (curH - 16).coerceIn(84, 380))
                                                    }
                                                }
                                            } else null
                                        ) {
                                            NativeAppWidgetCard(
                                                widgetIds = homeWidgets,
                                                onWidgetAdded = onWidgetAdded,
                                                onWidgetRemoved = onWidgetRemoved,
                                                widgetHeights = extras.nativeWidgetHeights,
                                                homeWidgetIds = extras.nativeWidgetIdsOnHome,
                                                onSetWidgetHeight = onSetWidgetHeight,
                                                onTogglePinHome = onToggleWidgetHome,
                                                showHeader = editHomeMode
                                            )
                                        }
                                    }

                                    "PINNED_FOLDERS" -> {
                                        EditableHomeBlockWrapper(
                                            title = "Foldere fixate",
                                            editMode = editHomeMode,
                                            canMoveUp = canUp,
                                            canMoveDown = canDown,
                                            onMoveUp = { onMoveHomeBlock("PINNED_FOLDERS", -1, visibleHomeBlocks) },
                                            onMoveDown = { onMoveHomeBlock("PINNED_FOLDERS", +1, visibleHomeBlocks) }
                                        ) {
                                            PinnedFoldersAlignedRow(
                                                pinnedFolders = pinnedFolders,
                                                appsByPackage = appsByPackage,
                                                folderAccentHexes = extras.folderAccentHexes,
                                                iconStyle = iconStyle,
                                                onLaunchApp = onLaunchApp,
                                                onOpenFolder = onOpenFolder
                                            )
                                        }
                                    }

                                    "APP_GRID" -> {
                                        var gridDragAccum by remember { mutableFloatStateOf(0f) }
                                        EditableHomeBlockWrapper(
                                            title = "Grilă aplicații",
                                            editMode = editHomeMode,
                                            canMoveUp = canUp,
                                            canMoveDown = canDown,
                                            scalePercent = (settings.iconScale * 100.0).roundToInt(),
                                            fillAvailableHeight = true,
                                            onMoveUp = { onMoveHomeBlock("APP_GRID", -1, visibleHomeBlocks) },
                                            onMoveDown = { onMoveHomeBlock("APP_GRID", +1, visibleHomeBlocks) },
                                            onDragResizeDeltaPx = { dy ->
                                                gridDragAccum += dy
                                                if (gridDragAccum >= stepDragThresholdPx) {
                                                    gridDragAccum -= stepDragThresholdPx
                                                    onResizeHomeBlock("APP_GRID", +0.05f)
                                                } else if (gridDragAccum <= -stepDragThresholdPx) {
                                                    gridDragAccum += stepDragThresholdPx
                                                    onResizeHomeBlock("APP_GRID", -0.05f)
                                                }
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            FreeHomeGrid(
                                                pageIndex = homeIdx,
                                                slots = pageSlots,
                                                appsByPackage = appsByPackage,
                                                cols = cols,
                                                maxRows = 5,
                                                iconStyle = iconStyle,
                                                iconSize = baseIconSize,
                                                showLabels = settings.showHomeLabels,
                                                showBadges = settings.showNotificationBadges,
                                                lockedPackages = lockedPackages,
                                                editMode = editHomeMode,
                                                selectedSlot = selectedSlot,
                                                activeDrag = activeDrag,
                                                hoverTargetSlot = hoverTargetSlot,
                                                onRegisterSlotBounds = { p, s, rect ->
                                                    slotBoundsByPage.getOrPut(p) { mutableStateMapOf() }[s] = rect
                                                },
                                                onStartDrag = { p, s, app, finger ->
                                                    activeDrag = HomeDragState(p, s, app, finger)
                                                },
                                                onUpdateDrag = { finger ->
                                                    activeDrag = activeDrag?.copy(fingerRoot = finger)
                                                },
                                                onEndDrag = commitSlotDrag,
                                                onCancelDrag = { activeDrag = null },
                                                onTapSlotInEdit = handleSlotTapInEdit,
                                                onClearSlot = { p, s -> onClearHomeSlot(p, s, slotPages) },
                                                onLaunchApp = onLaunchApp,
                                                onAppLongClick = onAppLongClick,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // Full-screen aligned One UI grid on Page 2+
                        Column(modifier = Modifier.fillMaxSize()) {
                            FreeHomeGrid(
                                pageIndex = homeIdx,
                                slots = pageSlots,
                                appsByPackage = appsByPackage,
                                cols = cols,
                                maxRows = 6,
                                iconStyle = iconStyle,
                                iconSize = baseIconSize,
                                showLabels = settings.showHomeLabels,
                                showBadges = settings.showNotificationBadges,
                                lockedPackages = lockedPackages,
                                editMode = editHomeMode,
                                selectedSlot = selectedSlot,
                                activeDrag = activeDrag,
                                hoverTargetSlot = hoverTargetSlot,
                                onRegisterSlotBounds = { p, s, rect ->
                                    slotBoundsByPage.getOrPut(p) { mutableStateMapOf() }[s] = rect
                                },
                                onStartDrag = { p, s, app, finger ->
                                    activeDrag = HomeDragState(p, s, app, finger)
                                },
                                onUpdateDrag = { finger ->
                                    activeDrag = activeDrag?.copy(fingerRoot = finger)
                                },
                                onEndDrag = commitSlotDrag,
                                onCancelDrag = { activeDrag = null },
                                onTapSlotInEdit = handleSlotTapInEdit,
                                onClearSlot = { p, s -> onClearHomeSlot(p, s, slotPages) },
                                onLaunchApp = onLaunchApp,
                                onAppLongClick = onAppLongClick,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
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
                    elevatedAlphaBoost = if (glass.isDarkGlass) 0.14f else 0.04f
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
                                iconSize = (baseIconSize.value * 0.90f).dp,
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

        // Floating expanded Live Island card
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
                    onOpenNotificationApp = { pkg -> appsByPackage[pkg]?.let(onLaunchApp) },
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

        // Edge page-turn guides & live floating app preview while dragging into any aligned grid slot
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
            if (pagerState.currentPage < totalPagerPages - 1 || slotPages.size < 5) {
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

            val iconOffsetPx = with(density) { (baseIconSize * 0.65f).toPx() }
            val localX = (curDrag.fingerRoot.x - rootRect.left - iconOffsetPx).roundToInt()
            val localY = (curDrag.fingerRoot.y - rootRect.top - iconOffsetPx).roundToInt()
            Box(
                modifier = Modifier
                    .zIndex(75f)
                    .offset { IntOffset(localX, localY) }
                    .scale(1.12f)
                    .alpha(0.92f)
            ) {
                AppIconItem(
                    app = curDrag.app,
                    iconStyle = iconStyle,
                    iconSize = baseIconSize,
                    showLabel = settings.showHomeLabels,
                    showBadge = false,
                    locked = false,
                    enablePointerClick = false,
                    onClick = {},
                    onLongClick = {}
                )
            }
        }

        addAppTargetSlot?.let { (targetPage, targetSlot) ->
            AddAppToSlotSheet(
                apps = visibleApps,
                iconStyle = iconStyle,
                onPickApp = { pickedApp ->
                    onPlaceAppInHomeSlot(targetPage, targetSlot, pickedApp.packageName, slotPages)
                    addAppTargetSlot = null
                },
                onDismiss = { addAppTargetSlot = null }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PinnedFoldersAlignedRow(
    pinnedFolders: List<AppFolder>,
    appsByPackage: Map<String, InstalledApp>,
    folderAccentHexes: Map<String, String>,
    iconStyle: IconStyle,
    onLaunchApp: (InstalledApp) -> Unit,
    onOpenFolder: (AppFolder) -> Unit
) {
    val glass = LocalGlassConfig.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        pinnedFolders.take(3).forEach { folder ->
            val folderTint = folderAccentHexes[folder.id]?.let { parseHexColor(it) } ?: glass.accent
            val primaryApp = folder.packages.firstNotNullOfOrNull { appsByPackage[it] }
            var folderDragY by remember(folder.id) { mutableFloatStateOf(0f) }
            var folderSwipeHandled by remember(folder.id) { mutableStateOf(false) }

            GlassSurface(
                shape = RoundedCornerShape(20.dp),
                tintColor = folderTint.copy(alpha = 0.16f),
                modifier = Modifier
                    .weight(1f)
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
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (primaryApp != null) {
                        StyledAppIcon(
                            drawable = primaryApp.icon,
                            label = primaryApp.label,
                            iconStyle = iconStyle,
                            size = 32.dp,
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
                    Spacer(Modifier.width(8.dp))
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
    }
}
