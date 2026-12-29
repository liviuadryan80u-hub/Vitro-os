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
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import com.example.launcher.FreeHomeItem
import com.example.launcher.HomeItemKind
import com.example.launcher.InstalledApp
import com.example.launcher.LiveNotificationItem
import com.example.launcher.LiveTimerItem
import com.example.launcher.MediaTrackState
import com.example.launcher.UsageSummaryItem
import com.example.launcher.VitroExtrasState
import com.example.launcher.WeatherState
import com.example.ui.components.AddAppToSlotSheet
import com.example.ui.components.AppIconItem
import com.example.ui.components.DiyDragSession
import com.example.ui.components.DiyItemContent
import com.example.ui.components.FreeDiyHomeCanvas
import com.example.ui.components.GlassPillBar
import com.example.ui.components.GlassPillExpandedCard
import com.example.ui.components.HomeEditToolbar
import com.example.ui.components.resolveDiyHomeItems
import com.example.ui.theme.GlassFillNight
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.LocalGlassConfig
import kotlinx.coroutines.delay
import kotlin.math.abs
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
    onSaveFreeHomeItems: (List<FreeHomeItem>) -> Unit = {},
    onCycleClockAlignment: () -> Unit = {},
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

    var editHomeMode by remember { mutableStateOf(false) }
    var pillExpanded by remember { mutableStateOf(false) }
    var wallpaperPeek by remember { mutableStateOf(false) }
    var selectedItemId by remember { mutableStateOf<String?>(null) }
    var showAddAppSheet by remember { mutableStateOf(false) }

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
    val foldersById = remember(folders) { folders.associateBy { it.id } }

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

    val diyItems = remember(extras, settings, allHomeApps, pinnedFolders, appsByPackage) {
        resolveDiyHomeItems(
            extras = extras,
            settings = settings,
            allHomeApps = allHomeApps,
            pinnedFolders = pinnedFolders,
            appsByPackage = appsByPackage
        )
    }

    val effectiveHomePageCount = max(
        extras.homePageCount,
        (diyItems.maxOfOrNull { it.page } ?: 0) + 1
    ).coerceIn(1, 5)
    val totalPagerPages = 1 + effectiveHomePageCount // Page 0 = Glass Feed, Page 1+ = Free 2D DIY Home pages
    val pagerState = rememberPagerState(initialPage = 1, pageCount = { totalPagerPages })

    // Support entering DIY free-move directly from AppContextMenuSheet ("Mută liber pe ecranul Home")
    LaunchedEffect(externalMovePackage, diyItems) {
        val pkg = externalMovePackage ?: return@LaunchedEffect
        editHomeMode = true
        wallpaperPeek = false
        val existing = diyItems.firstOrNull { it.kind == HomeItemKind.APP && it.key == pkg }
        if (existing != null) {
            selectedItemId = existing.id
            val targetPagerPage = (existing.page + 1).coerceIn(1, (totalPagerPages - 1).coerceAtLeast(1))
            if (pagerState.currentPage != targetPagerPage) {
                pagerState.animateScrollToPage(targetPagerPage)
            }
        } else {
            val activeHomePage = (pagerState.currentPage - 1).coerceAtLeast(0)
            val newItem = FreeHomeItem(
                id = "app:$pkg",
                kind = HomeItemKind.APP,
                key = pkg,
                page = activeHomePage,
                xFrac = 0.38f,
                yFrac = 0.56f,
                widthFrac = 0.22f,
                scale = settings.iconScale.toFloat().coerceIn(0.75f, 1.35f)
            )
            onSaveFreeHomeItems(diyItems + newItem)
            selectedItemId = newItem.id
        }
        onClearExternalMovePackage()
    }

    LaunchedEffect(editHomeMode) {
        if (!editHomeMode) {
            selectedItemId = null
            showAddAppSheet = false
        }
    }

    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    var homeRootBounds by remember { mutableStateOf<Rect?>(null) }
    var activeDrag by remember { mutableStateOf<DiyDragSession?>(null) }
    val canvasBoundsByPage = remember { mutableStateMapOf<Int, Rect>() }

    val edgeThresholdPx = with(density) { 46.dp.toPx() }
    val dragEdgeDirection by remember {
        derivedStateOf {
            val drag = activeDrag
            val root = homeRootBounds
            if (drag == null || root == null) 0
            else {
                val relX = drag.fingerRoot.x - root.left
                when {
                    relX < edgeThresholdPx && pagerState.currentPage > 1 -> -1
                    relX > root.width - edgeThresholdPx && (pagerState.currentPage < totalPagerPages - 1 || effectiveHomePageCount < 5) -> 1
                    else -> 0
                }
            }
        }
    }

    LaunchedEffect(dragEdgeDirection, pagerState.currentPage, totalPagerPages, effectiveHomePageCount) {
        if (dragEdgeDirection != 0) {
            delay(420L)
            if (dragEdgeDirection == 1 && pagerState.currentPage == totalPagerPages - 1 && effectiveHomePageCount < 5) {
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

    val commitDragDrop: () -> Unit = {
        val drag = activeDrag
        if (drag != null) {
            val dropHomePage = (pagerState.currentPage - 1).coerceIn(0, 4)
            val canvasRect = canvasBoundsByPage[dropHomePage]
            if (canvasRect != null && canvasRect.width > 10f && canvasRect.height > 10f) {
                val maxLeft = (canvasRect.width - drag.itemSizePx.width).coerceAtLeast(1f)
                val maxTop = (canvasRect.height - drag.itemSizePx.height).coerceAtLeast(1f)
                var leftPx = (drag.fingerRoot.x - canvasRect.left - drag.grabOffsetPx.x).coerceIn(0f, maxLeft)
                var topPx = (drag.fingerRoot.y - canvasRect.top - drag.grabOffsetPx.y).coerceIn(0f, maxTop)

                // Subtle magnetic snap (~8.dp) ONLY when near center or neighbor alignment; completely free everywhere else
                val snapTolPx = with(density) { 8.dp.toPx() }
                val centerX = leftPx + drag.itemSizePx.width / 2f
                if (abs(centerX - canvasRect.width / 2f) <= snapTolPx) {
                    leftPx = (canvasRect.width / 2f - drag.itemSizePx.width / 2f).coerceIn(0f, maxLeft)
                }

                val newXFrac = (leftPx / canvasRect.width).coerceIn(0f, 0.96f)
                val newYFrac = (topPx / canvasRect.height).coerceIn(0f, 0.96f)

                val topZ = (diyItems.maxOfOrNull { it.zOrder } ?: 0) + 1
                val updated = diyItems.map { item ->
                    if (item.id == drag.item.id) {
                        item.copy(
                            page = dropHomePage,
                            xFrac = newXFrac,
                            yFrac = newYFrac,
                            zOrder = topZ
                        )
                    } else item
                }
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSaveFreeHomeItems(updated)
            }
        }
        activeDrag = null
    }

    var verticalDragAccum by remember { mutableFloatStateOf(0f) }
    val contentAlpha by animateFloatAsState(
        targetValue = if (wallpaperPeek) 0f else 1f,
        label = "wallpaper_peek_alpha"
    )

    val selectedItem = remember(selectedItemId, diyItems) {
        selectedItemId?.let { id -> diyItems.firstOrNull { it.id == id } }
    }
    val selectedItemLabel = remember(selectedItem, appsByPackage, foldersById) {
        when (selectedItem?.kind) {
            HomeItemKind.CLOCK -> "Ceas"
            HomeItemKind.SMART_WIDGET -> "Widget AI"
            HomeItemKind.NATIVE_WIDGET -> "Widget Android"
            HomeItemKind.PINNED_FOLDER -> foldersById[selectedItem.key]?.name ?: "Folder"
            HomeItemKind.APP -> appsByPackage[selectedItem.key]?.label ?: "Aplicație"
            null -> null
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
                            editHomeMode = !editHomeMode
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
                    layoutLocked = extras.homeLayoutLocked,
                    selectedItemLabel = selectedItemLabel,
                    selectedScalePercent = selectedItem?.let { (it.scale * 100f).roundToInt() },
                    isClockSelected = selectedItem?.kind == HomeItemKind.CLOCK,
                    clockAlignment = extras.clockAlignment,
                    onCycleClockAlignment = onCycleClockAlignment,
                    onOpenAddApp = { showAddAppSheet = true },
                    onToggleLock = onToggleHomeLayoutLocked,
                    onResetLayout = {
                        selectedItemId = null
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

            // Multi-page HorizontalPager: Page 0 = Glass Feed, Page 1+ = Full-screen 2D DIY Home pages
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = activeDrag == null && selectedItemId == null,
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
                        onSetWidgetHeight = onSetWidgetHeight,
                        onToggleWidgetHome = onToggleWidgetHome
                    )
                } else {
                    val homeIdx = page - 1
                    val pageItems = remember(diyItems, homeIdx) {
                        diyItems.filter { it.page == homeIdx }
                    }
                    FreeDiyHomeCanvas(
                        pageIndex = homeIdx,
                        pageItems = pageItems,
                        allItems = diyItems,
                        appsByPackage = appsByPackage,
                        foldersById = foldersById,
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
                        editMode = editHomeMode,
                        selectedItemId = selectedItemId,
                        activeDrag = activeDrag,
                        onRegisterCanvasBounds = { pIdx, rect ->
                            canvasBoundsByPage[pIdx] = rect
                        },
                        onSelectItem = { id -> selectedItemId = id },
                        onStartDrag = { session ->
                            activeDrag = session
                        },
                        onUpdateDrag = { fingerRoot ->
                            activeDrag = activeDrag?.copy(fingerRoot = fingerRoot)
                        },
                        onEndDrag = commitDragDrop,
                        onCancelDrag = { activeDrag = null },
                        onCommitResize = { itemId, nx, ny, nw, ns, nativeH ->
                            val updated = diyItems.map { item ->
                                if (item.id == itemId) {
                                    item.copy(
                                        xFrac = nx.coerceIn(0f, 0.96f),
                                        yFrac = ny.coerceIn(0f, 0.96f),
                                        widthFrac = nw.coerceIn(0.38f, 1.0f),
                                        scale = ns.coerceIn(0.68f, 1.80f)
                                    )
                                } else item
                            }
                            onSaveFreeHomeItems(updated)
                            if (nativeH != null) {
                                diyItems.firstOrNull { it.id == itemId }?.key?.toIntOrNull()?.let { wId ->
                                    onSetWidgetHeight(wId, nativeH)
                                }
                            }
                        },
                        onRemoveItem = { removed ->
                            if (selectedItemId == removed.id) selectedItemId = null
                            when (removed.kind) {
                                HomeItemKind.NATIVE_WIDGET -> {
                                    removed.key.toIntOrNull()?.let(onToggleWidgetHome)
                                    onSaveFreeHomeItems(diyItems.filterNot { it.id == removed.id })
                                }
                                else -> onSaveFreeHomeItems(diyItems.filterNot { it.id == removed.id })
                            }
                        },
                        onRefreshWeather = onRefreshWeather,
                        onToggleBatterySaver = onToggleBatterySaver,
                        onOpenVault = onOpenVault,
                        onRefreshAi = onRefreshAi,
                        onLocalSort = onLocalSort,
                        onOpenFolder = onOpenFolder,
                        onGrantNotifications = onGrantNotifications,
                        onLaunchApp = onLaunchApp,
                        onAppLongClick = onAppLongClick
                    )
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

        // Edge page-turn guides & live floating DIY item overlay while dragging across the screen/pages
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
            if (pagerState.currentPage < totalPagerPages - 1 || effectiveHomePageCount < 5) {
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

            val localX = (curDrag.fingerRoot.x - rootRect.left - curDrag.grabOffsetPx.x).roundToInt()
            val localY = (curDrag.fingerRoot.y - rootRect.top - curDrag.grabOffsetPx.y).roundToInt()
            val dragWidthDp = with(density) { curDrag.itemSizePx.width.toDp() }
            Box(
                modifier = Modifier
                    .zIndex(75f)
                    .offset { IntOffset(localX, localY) }
                    .width(dragWidthDp.coerceAtLeast(48.dp))
                    .scale(1.06f)
                    .alpha(0.92f)
            ) {
                val appObj = if (curDrag.item.kind == HomeItemKind.APP) appsByPackage[curDrag.item.key] else null
                val folderObj = if (curDrag.item.kind == HomeItemKind.PINNED_FOLDER) foldersById[curDrag.item.key] else null
                val nativeH = if (curDrag.item.kind == HomeItemKind.NATIVE_WIDGET) {
                    extras.nativeWidgetHeights[curDrag.item.key.toIntOrNull() ?: -1] ?: 140
                } else 140
                DiyItemContent(
                    item = curDrag.item,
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
                    nativeHeightDp = nativeH,
                    interactive = false,
                    onRefreshWeather = {},
                    onToggleBatterySaver = {},
                    onOpenVault = {},
                    onRefreshAi = {},
                    onLocalSort = {},
                    onOpenFolder = {},
                    onGrantNotifications = {},
                    onLaunchApp = {}
                )
            }
        }

        if (showAddAppSheet) {
            AddAppToSlotSheet(
                apps = visibleApps,
                iconStyle = iconStyle,
                onPickApp = { pickedApp ->
                    val currentHomeIdx = (pagerState.currentPage - 1).coerceAtLeast(0)
                    val samePkg = diyItems.firstOrNull { it.kind == HomeItemKind.APP && it.key == pickedApp.packageName }
                    val targetId = samePkg?.id ?: "app:${pickedApp.packageName}"
                    val newList = if (samePkg != null) {
                        diyItems.map {
                            if (it.id == targetId) it.copy(page = currentHomeIdx, xFrac = 0.38f, yFrac = 0.56f)
                            else it
                        }
                    } else {
                        diyItems + FreeHomeItem(
                            id = targetId,
                            kind = HomeItemKind.APP,
                            key = pickedApp.packageName,
                            page = currentHomeIdx,
                            xFrac = 0.38f,
                            yFrac = 0.56f,
                            widthFrac = 0.22f,
                            scale = settings.iconScale.toFloat().coerceIn(0.75f, 1.35f)
                        )
                    }
                    onSaveFreeHomeItems(newList)
                    selectedItemId = targetId
                    showAddAppSheet = false
                },
                onDismiss = { showAddAppSheet = false }
            )
        }
    }
}
