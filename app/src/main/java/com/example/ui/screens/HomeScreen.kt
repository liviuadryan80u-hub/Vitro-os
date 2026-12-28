package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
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
import com.example.launcher.MediaTrackState
import com.example.launcher.UsageSummaryItem
import com.example.launcher.VitroExtrasState
import com.example.ui.components.AppIconItem
import com.example.ui.components.EditableHomeBlockWrapper
import com.example.ui.components.GlassClockHeader
import com.example.ui.components.GlassPillBar
import com.example.ui.components.HomeEditToolbar
import com.example.ui.components.NativeAppWidgetCard
import com.example.ui.components.SmartWidgetStack
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.LocalGlassConfig
import com.example.ui.theme.parseHexColor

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
    deviceStatus: DeviceStatus,
    statusBanner: String?,
    vaultDisguised: Boolean = false,
    onDismissBanner: () -> Unit,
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
    onResetHomeLayout: () -> Unit = {},
    onOpenFolder: (AppFolder) -> Unit,
    onToggleBatterySaver: () -> Unit,
    onGrantNotifications: () -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onAppLongClick: (InstalledApp) -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassConfig.current
    val iconStyle = IconStyle.fromRaw(settings.activeIconStyle)
    val cols = settings.gridColumns.toInt().coerceIn(3, 6)
    val iconSize = (50f * settings.iconScale.toFloat()).coerceIn(36f, 68f).dp
    val page1Count = (cols * extras.homeRowsPageOne).coerceIn(3, 24)
    val restPageCount = (cols * 4).coerceIn(12, 24)

    var editHomeMode by remember { mutableStateOf(false) }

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

    val allHomeApps = remember(settings.pinnedPackages, focusFilteredApps, visibleApps) {
        val byPkg = visibleApps.associateBy { it.packageName }
        val pinned = settings.pinnedPackages.mapNotNull { byPkg[it] }
        if (pinned.isNotEmpty()) pinned else focusFilteredApps.sortedByDescending { it.habitScore }.take(24)
    }

    val homePages = remember(allHomeApps, page1Count, restPageCount) {
        if (allHomeApps.isEmpty()) {
            listOf(emptyList())
        } else {
            val first = allHomeApps.take(page1Count)
            val remainder = allHomeApps.drop(page1Count).chunked(restPageCount)
            listOf(first) + remainder
        }
    }

    val pinnedFolders = remember(folders, extras.pinnedFolderIds) {
        val idSet = extras.pinnedFolderIds.toSet()
        folders.filter { it.id in idSet }
    }

    val recommendedApps = remember(insight, focusFilteredApps, visibleApps) {
        val byPkg = visibleApps.associateBy { it.packageName }
        val fromInsight = insight?.recommendedPackages?.mapNotNull { byPkg[it] }.orEmpty()
        if (fromInsight.isNotEmpty()) fromInsight.take(4) else focusFilteredApps.sortedByDescending { it.habitScore }.take(4)
    }

    val dockApps = remember(settings.dockPackages, focusFilteredApps, visibleApps) {
        val byPkg = visibleApps.associateBy { it.packageName }
        val docked = settings.dockPackages.mapNotNull { byPkg[it] }
        if (docked.isNotEmpty()) docked.take(4) else focusFilteredApps.sortedByDescending { it.habitScore }.take(4)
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

    val totalPagerPages = 1 + homePages.size // Page 0 = Glass Feed, Page 1+ = Home pages
    val pagerState = rememberPagerState(initialPage = 1, pageCount = { totalPagerPages })

    var verticalDragAccum by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .combinedClickable(
                interactionSource = null,
                indication = null,
                onClick = {},
                onDoubleClick = { onGesture(GestureTrigger.DOUBLE_TAP) },
                onLongClick = { editHomeMode = !editHomeMode }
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
            .pointerInput(pagerState.currentPage, editHomeMode) {
                if (pagerState.currentPage > 0 && !editHomeMode) {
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
                .padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 8.dp)
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter)
        ) {
            // Top bar with centered, higher notification-only Glass Pill
            Box(
                modifier = Modifier.fillMaxWidth()
            ) {
                // Left: Seif or Focus Profile badge
                Box(modifier = Modifier.align(Alignment.CenterStart)) {
                    if (!vaultDisguised) {
                        GlassSurface(
                            modifier = Modifier
                                .clickable(onClick = onOpenVault)
                                .testTag("home_vault_button"),
                            shape = RoundedCornerShape(50),
                            elevatedAlphaBoost = 0.04f
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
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
                            tintColor = glass.accent.copy(alpha = 0.20f)
                        ) {
                            Text(
                                text = extras.focusProfile.labelRo,
                                style = MaterialTheme.typography.labelMedium,
                                color = glass.accent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                // Dead-center top notification pill (appears ONLY when notifications exist)
                if (extras.showGlassPill && notifications.isNotEmpty()) {
                    GlassPillBar(
                        mediaState = mediaState,
                        deviceStatus = deviceStatus,
                        notifications = notifications,
                        torchOn = torchOn,
                        onMediaPlayPause = onMediaPlayPause,
                        onMediaNext = onMediaNext,
                        onToggleTorch = onToggleTorch,
                        onOpenNotificationApp = { pkg ->
                            visibleApps.firstOrNull { it.packageName == pkg }?.let(onLaunchApp)
                        },
                        modifier = Modifier.align(Alignment.TopCenter)
                    )
                }

                // Right: Edit Home layout toggle + Settings
                Row(
                    modifier = Modifier.align(Alignment.CenterEnd),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = { editHomeMode = !editHomeMode },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(
                                if (editHomeMode) glass.accent.copy(alpha = 0.30f)
                                else MaterialTheme.colorScheme.surface.copy(alpha = 0.28f)
                            )
                            .testTag("home_edit_button")
                    ) {
                        Icon(
                            imageVector = if (editHomeMode) Icons.Rounded.Check else Icons.Rounded.DashboardCustomize,
                            contentDescription = if (editHomeMode) "Termină editarea Home" else "Editează ecranul Home",
                            tint = glass.accent,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.28f))
                            .testTag("home_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Setări și teme",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            AnimatedVisibility(visible = editHomeMode && pagerState.currentPage > 0, enter = fadeIn(), exit = fadeOut()) {
                HomeEditToolbar(
                    gridColumns = cols,
                    homeRowsPageOne = extras.homeRowsPageOne,
                    onAdjustColumns = onAdjustGridColumns,
                    onAdjustRows = onAdjustRowsPageOne,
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
                        tintColor = glass.accent.copy(alpha = 0.22f)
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

            // Multi-page HorizontalPager: Page 0 = Glass Feed, Page 1+ = Home pages
            HorizontalPager(
                state = pagerState,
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
                    val pageApps = homePages.getOrElse(homeIdx) { emptyList() }

                    if (homeIdx == 0) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(top = 4.dp, bottom = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                                    visibleApps.firstOrNull { it.packageName == pkg }?.let(onLaunchApp)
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
                                            title = "Foldere Home",
                                            editMode = editHomeMode,
                                            canMoveUp = canMoveUp,
                                            canMoveDown = canMoveDown,
                                            onMoveUp = { onMoveHomeBlock("PINNED_FOLDERS", -1, visibleHomeBlocks) },
                                            onMoveDown = { onMoveHomeBlock("PINNED_FOLDERS", +1, visibleHomeBlocks) }
                                        ) {
                                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                items(pinnedFolders, key = { it.id }) { folder ->
                                                    val folderTint = extras.folderAccentHexes[folder.id]
                                                        ?.let { parseHexColor(it) } ?: glass.accent
                                                    GlassSurface(
                                                        shape = RoundedCornerShape(16.dp),
                                                        modifier = Modifier
                                                            .minimumInteractiveComponentSize()
                                                            .clickable { onOpenFolder(folder) }
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Rounded.Folder,
                                                                contentDescription = null,
                                                                tint = folderTint,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                            Spacer(Modifier.width(6.dp))
                                                            Text(
                                                                text = folder.name,
                                                                style = MaterialTheme.typography.labelLarge,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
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
                                            if (pageApps.isEmpty()) {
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
                                                Column(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    pageApps.chunked(cols).forEach { rowApps ->
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                        ) {
                                                            rowApps.forEach { app ->
                                                                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.TopCenter) {
                                                                    AppIconItem(
                                                                        app = app,
                                                                        iconStyle = iconStyle,
                                                                        iconSize = iconSize,
                                                                        showLabel = settings.showHomeLabels,
                                                                        showBadge = settings.showNotificationBadges,
                                                                        locked = app.packageName in lockedPackages,
                                                                        onClick = {
                                                                            if (editHomeMode) onAppLongClick(app)
                                                                            else onLaunchApp(app)
                                                                        },
                                                                        onLongClick = { onAppLongClick(app) }
                                                                    )
                                                                }
                                                            }
                                                            repeat(cols - rowApps.size) {
                                                                Spacer(Modifier.weight(1f))
                                                            }
                                                        }
                                                    }
                                                }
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
                                .padding(top = 8.dp)
                        ) {
                            val pageTitle = extras.pageTitles[homeIdx].orEmpty()
                            if (pageTitle.isNotBlank()) {
                                Text(
                                    text = pageTitle,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = glass.accent,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                                )
                            }
                            if (pageApps.isEmpty()) {
                                GlassSurface(
                                    modifier = Modifier.fillMaxWidth().weight(1f),
                                    shape = RoundedCornerShape(24.dp)
                                ) {
                                    Box(Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "Fixează mai multe aplicații pe Home din Sertar.",
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            } else {
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(cols),
                                    modifier = Modifier.fillMaxWidth().weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    items(pageApps, key = { it.packageName }) { app ->
                                        AppIconItem(
                                            app = app,
                                            iconStyle = iconStyle,
                                            iconSize = iconSize,
                                            showLabel = settings.showHomeLabels,
                                            showBadge = settings.showNotificationBadges,
                                            locked = app.packageName in lockedPackages,
                                            onClick = {
                                                if (editHomeMode) onAppLongClick(app)
                                                else onLaunchApp(app)
                                            },
                                            onLongClick = { onAppLongClick(app) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Sleek pager dots indicator (Feed dot + Home page dots)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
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

            if (settings.showSearchBar && pagerState.currentPage > 0) {
                GlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenSearch)
                        .testTag("home_search_pill"),
                    shape = RoundedCornerShape(50),
                    elevatedAlphaBoost = 0.08f
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Căutare globală",
                            tint = glass.accent,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.search_placeholder),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onOpenDrawer) {
                            Icon(
                                imageVector = Icons.Rounded.Apps,
                                contentDescription = "Deschide sertarul",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
            }

            // Floating Liquid Glass Dock
            GlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                elevatedAlphaBoost = 0.10f
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    dockApps.forEach { app ->
                        AppIconItem(
                            app = app,
                            iconStyle = iconStyle,
                            iconSize = (iconSize.value * 0.92f).dp,
                            showLabel = false,
                            showBadge = settings.showNotificationBadges,
                            locked = app.packageName in lockedPackages,
                            onClick = { onLaunchApp(app) },
                            onLongClick = { onAppLongClick(app) }
                        )
                    }
                    IconButton(
                        onClick = onOpenDrawer,
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(glass.accent.copy(alpha = 0.22f))
                            .testTag("home_drawer_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Apps,
                            contentDescription = "Sertar aplicații",
                            tint = glass.accent,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }
}
