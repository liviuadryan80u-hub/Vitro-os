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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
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
import com.example.ui.components.GlassClockHeader
import com.example.ui.components.GlassPillBar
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
    val iconSize = (54f * settings.iconScale.toFloat()).coerceIn(38f, 70f).dp
    val appsPerPage = (cols * 3).coerceIn(9, 18)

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

    val homePages = remember(allHomeApps, appsPerPage) {
        val chunks = allHomeApps.chunked(appsPerPage)
        if (chunks.isEmpty()) listOf(emptyList()) else chunks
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
                onLongClick = onOpenSettings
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
            .pointerInput(pagerState.currentPage) {
                if (pagerState.currentPage > 0) {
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
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter)
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!vaultDisguised) {
                    GlassSurface(
                        modifier = Modifier
                            .clickable(onClick = onOpenVault)
                            .testTag("home_vault_button"),
                        shape = RoundedCornerShape(50),
                        elevatedAlphaBoost = 0.04f
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Fingerprint,
                                contentDescription = "Seif Privat",
                                tint = glass.accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Seif",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                } else {
                    Spacer(Modifier.width(48.dp))
                }

                // Dynamic Glass Pill or Active Focus Profile badge
                if (extras.showGlassPill) {
                    GlassPillBar(
                        mediaState = mediaState,
                        deviceStatus = deviceStatus,
                        notifications = notifications,
                        torchOn = torchOn,
                        onMediaPlayPause = onMediaPlayPause,
                        onMediaNext = onMediaNext,
                        onToggleTorch = onToggleTorch,
                        modifier = Modifier.weight(1f, fill = false).padding(horizontal = 6.dp)
                    )
                } else if (extras.focusProfile != FocusProfile.ALL) {
                    GlassSurface(
                        shape = RoundedCornerShape(50),
                        tintColor = glass.accent.copy(alpha = 0.20f)
                    ) {
                        Text(
                            text = extras.focusProfile.labelRo,
                            style = MaterialTheme.typography.labelMedium,
                            color = glass.accent,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(
                        onClick = onRefreshAi,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.28f))
                            .testTag("home_ai_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = "Organizare Gemini AI",
                            tint = glass.accent,
                            modifier = Modifier.size(20.dp)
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
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            AnimatedVisibility(visible = !statusBanner.isNullOrBlank(), enter = fadeIn(), exit = fadeOut()) {
                if (!statusBanner.isNullOrBlank()) {
                    GlassSurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                            .clickable(onClick = onDismissBanner),
                        shape = RoundedCornerShape(16.dp),
                        tintColor = glass.accent.copy(alpha = 0.22f)
                    ) {
                        Text(
                            text = statusBanner,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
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
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = 10.dp)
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
                        if (extras.oneHandMode && homeIdx == 0) {
                            Spacer(Modifier.height(64.dp))
                        }
                        if (homeIdx == 0) {
                            GlassClockHeader(
                                todayTheme = todayTheme,
                                deviceStatus = deviceStatus,
                                batterySaverGlass = settings.batterySaverGlass,
                                onToggleBatterySaver = onToggleBatterySaver,
                                onClockLongClick = onOpenVault
                            )

                            if (extras.nativeWidgetIdsOnHome.isNotEmpty()) {
                                Spacer(Modifier.height(10.dp))
                                NativeAppWidgetCard(
                                    widgetIds = extras.nativeWidgetIdsOnHome,
                                    onWidgetAdded = onWidgetAdded,
                                    onWidgetRemoved = onWidgetRemoved,
                                    widgetHeights = extras.nativeWidgetHeights,
                                    homeWidgetIds = extras.nativeWidgetIdsOnHome,
                                    onResizeWidget = onResizeWidget,
                                    onTogglePinHome = onToggleWidgetHome,
                                    showHeader = false
                                )
                            }

                            if (settings.showSmartWidgets) {
                                Spacer(Modifier.height(12.dp))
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
                                    onGrantNotificationAccess = onGrantNotifications
                                )
                            }

                            if (pinnedFolders.isNotEmpty()) {
                                Spacer(Modifier.height(10.dp))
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
                            Spacer(Modifier.height(12.dp))
                        }

                        if (pageApps.isEmpty()) {
                            GlassSurface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                shape = RoundedCornerShape(24.dp)
                            ) {
                                Box(Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "Aplicațiile instalate vor apărea aici imediat ce se finalizează indexarea.",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(cols),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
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
                                        onClick = { onLaunchApp(app) },
                                        onLongClick = { onAppLongClick(app) }
                                    )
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
                    .padding(vertical = 6.dp),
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
                            .padding(horizontal = 16.dp, vertical = 10.dp),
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
                Spacer(Modifier.height(8.dp))
            }

            // Floating Liquid Glass Dock
            GlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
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
