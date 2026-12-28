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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import com.example.data.DailyThemeConfig
import com.example.data.GestureTrigger
import com.example.data.IconStyle
import com.example.data.LauncherSettings
import com.example.data.SmartInsight
import com.example.launcher.DeviceStatus
import com.example.launcher.InstalledApp
import com.example.launcher.LiveNotificationItem
import com.example.ui.components.AppIconItem
import com.example.ui.components.GlassClockHeader
import com.example.ui.components.SmartWidgetStack
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.LocalGlassConfig

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    settings: LauncherSettings,
    todayTheme: DailyThemeConfig,
    visibleApps: List<InstalledApp>,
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
    onToggleBatterySaver: () -> Unit,
    onGrantNotifications: () -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onAppLongClick: (InstalledApp) -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassConfig.current
    val iconStyle = IconStyle.fromRaw(settings.activeIconStyle)
    val cols = settings.gridColumns.toInt().coerceIn(4, 5)
    val iconSize = (54f * settings.iconScale.toFloat()).coerceIn(44f, 68f).dp

    val pinnedApps = remember(settings.pinnedPackages, visibleApps) {
        val byPkg = visibleApps.associateBy { it.packageName }
        val pinned = settings.pinnedPackages.mapNotNull { byPkg[it] }
        if (pinned.isNotEmpty()) pinned else visibleApps.sortedByDescending { it.habitScore }.take(cols * 2)
    }

    val dockApps = remember(settings.dockPackages, visibleApps) {
        val byPkg = visibleApps.associateBy { it.packageName }
        val docked = settings.dockPackages.mapNotNull { byPkg[it] }
        if (docked.isNotEmpty()) docked.take(5) else visibleApps.sortedByDescending { it.habitScore }.take(4)
    }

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
            // Multi-touch gesture detector: Pinch-in & Two-finger swipe up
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
            // Single-finger vertical drag for Drawer (swipe up) & Global Search (swipe down)
            .pointerInput(Unit) {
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
            // Top bar: Quick Settings / Vault / Theme actions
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

            Spacer(Modifier.height(10.dp))

            GlassClockHeader(
                todayTheme = todayTheme,
                deviceStatus = deviceStatus,
                batterySaverGlass = settings.batterySaverGlass,
                onToggleBatterySaver = onToggleBatterySaver
            )

            AnimatedVisibility(visible = !statusBanner.isNullOrBlank(), enter = fadeIn(), exit = fadeOut()) {
                if (!statusBanner.isNullOrBlank()) {
                    GlassSurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp)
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

            if (settings.showSmartWidgets) {
                Spacer(Modifier.height(14.dp))
                SmartWidgetStack(
                    insight = insight,
                    aiLoading = aiLoading,
                    aiError = aiError,
                    notifications = notifications,
                    hasNotificationAccess = deviceStatus.hasNotificationAccess,
                    deviceStatus = deviceStatus,
                    onRefreshAi = onRefreshAi,
                    onOpenNotificationApp = { pkg ->
                        visibleApps.firstOrNull { it.packageName == pkg }?.let(onLaunchApp)
                    },
                    onGrantNotificationAccess = onGrantNotifications
                )
            }

            Spacer(Modifier.height(14.dp))

            // Home Grid (smart habit-ordered or user-pinned apps)
            if (pinnedApps.isEmpty()) {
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
                    items(pinnedApps, key = { it.packageName }) { app ->
                        AppIconItem(
                            app = app,
                            iconStyle = iconStyle,
                            iconSize = iconSize,
                            showLabel = true,
                            showBadge = settings.showNotificationBadges,
                            locked = app.packageName in lockedPackages,
                            onClick = { onLaunchApp(app) },
                            onLongClick = { onAppLongClick(app) }
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Ultra-fast Global Search Glass Pill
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
                        .padding(horizontal = 16.dp, vertical = 12.dp),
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
                    Icon(
                        imageVector = Icons.Rounded.Apps,
                        contentDescription = "Deschide sertarul",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .size(20.dp)
                            .clickable(onClick = onOpenDrawer)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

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
                    // Dedicated Drawer Handle Pill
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
