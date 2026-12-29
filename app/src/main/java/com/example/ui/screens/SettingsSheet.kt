package com.example.ui.screens

import android.app.role.RoleManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.geometry.Offset
import coil.compose.AsyncImage
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AiPersonalizationResult
import com.example.data.BackdropPreset
import com.example.data.DailyThemeConfig
import com.example.data.GestureAction
import com.example.data.GestureMapping
import com.example.data.GestureTrigger
import com.example.data.IconStyle
import com.example.data.LauncherSettings
import com.example.data.ThemeMode
import com.example.data.VitroDefaults
import com.example.data.getAppCheckDebugToken
import com.example.launcher.DeviceStatus
import com.example.launcher.IconPackInfo
import androidx.compose.material3.minimumInteractiveComponentSize
import com.example.launcher.InstalledApp
import com.example.ui.components.AppIconItem
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.LiquidGlassBackdrop
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.LocalGlassConfig
import com.example.ui.theme.LocalVitroStrings
import com.example.ui.theme.parseHexColor
import kotlin.math.abs

private val accentChoices = listOf("#38BDF8", "#60A5FA", "#818CF8", "#34D399", "#FB7185", "#FBBF24", "#22D3EE")

@Composable
fun SettingsSheet(
    settings: LauncherSettings,
    todayTheme: DailyThemeConfig,
    dailyThemes: List<DailyThemeConfig>,
    gestures: List<GestureMapping>,
    iconPacks: List<IconPackInfo>,
    previewApps: List<InstalledApp>,
    deviceStatus: DeviceStatus,
    userEmail: String,
    useDynamicPalette: Boolean = false,
    dynamicAccentHex: String = "",
    oneHandMode: Boolean = false,
    showGlassPill: Boolean = true,
    hapticsEnabled: Boolean = true,
    autoDriveBluetooth: Boolean = false,
    homePageTitle: String = "",
    onToggleOneHandMode: (Boolean) -> Unit = {},
    onToggleShowGlassPill: (Boolean) -> Unit = {},
    onToggleHaptics: (Boolean) -> Unit = {},
    onToggleAutoDriveBluetooth: (Boolean) -> Unit = {},
    onChangeHomePageTitle: (String) -> Unit = {},
    aiPersonalizing: Boolean = false,
    aiPersonalizationProposal: AiPersonalizationResult? = null,
    aiPersonalizationError: String? = null,
    onRequestAiPersonalization: (String) -> Unit = {},
    onBuildLocalPreset: (String) -> Unit = {},
    onApplyPersonalization: (AiPersonalizationResult) -> Unit = {},
    onDismissPersonalization: () -> Unit = {},
    onClose: () -> Unit,
    onUpdateSettings: (LauncherSettings) -> Unit,
    onUpdateDailyTheme: (DailyThemeConfig) -> Unit,
    onUpdateGesture: (GestureMapping) -> Unit,
    onPickWallpaper: (android.net.Uri) -> Unit = {},
    wallpaperPlaylistUris: List<String> = emptyList(),
    wallpaperRotationIntervalHours: Int = 2,
    autoThemeFromWallpaper: Boolean = true,
    onAddWallpapersToPlaylist: (List<android.net.Uri>) -> Unit = {},
    onRemoveWallpaperFromPlaylist: (String) -> Unit = {},
    onSelectPlaylistWallpaper: (String) -> Unit = {},
    onRotateNextWallpaper: () -> Unit = {},
    onChangeWallpaperRotationHours: (Int) -> Unit = {},
    onToggleAutoThemeFromWallpaper: (Boolean) -> Unit = {},
    onApplyVisualPreset: (String) -> Unit = {},
    onToggleDynamicPalette: (Boolean) -> Unit = {},
    onExportBackup: (android.net.Uri) -> Unit = {},
    onImportBackup: (android.net.Uri) -> Unit = {},
    onBackupNow: () -> Unit,
    onOpenDefaultLauncher: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onOpenUsageAccess: () -> Unit,
    onRefreshDeviceStatus: () -> Unit = {},
    onResetDefaults: () -> Unit = {},
    onSignOut: () -> Unit,
    initialTab: Int = 0,
    personalGeminiApiKey: String = "",
    keyVerificationLoading: Boolean = false,
    keyVerificationMessage: Pair<Boolean, String>? = null,
    onSavePersonalGeminiKey: (String) -> Unit = {},
    onVerifyPersonalGeminiKey: (String) -> Unit = {},
    wallpaperDimAlpha: Float = 0.24f,
    onChangeWallpaperDimAlpha: (Float) -> Unit = {},
    appLanguage: String = "SYSTEM",
    autoEcoOnBatterySaver: Boolean = true,
    autoEcoTriggered: Boolean = false,
    onSelectLanguage: (String) -> Unit = {},
    onToggleAutoEcoOnBatterySaver: (Boolean) -> Unit = {},
    onOpenOnboarding: () -> Unit = {}
) {
    BackHandler(onBack = onClose)
    val context = LocalContext.current
    val strings = LocalVitroStrings.current
    val density = LocalDensity.current
    val uriHandler = LocalUriHandler.current
    val glass = LocalGlassConfig.current
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) } // 0=Teme, 1=Iconite, 2=Gesturi, 3=Sistem
    var preferenceInput by remember { mutableStateOf("") }
    var appCheckCopied by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    val appCheckToken = remember(context) { getAppCheckDebugToken(context) }

    var dragDismissY by remember { mutableFloatStateOf(0f) }
    val animatedDismissY by animateFloatAsState(targetValue = dragDismissY, label = "settings_drag_y")
    val dismissThresholdPx = with(density) { 82.dp.toPx() }
    val edgeSwipeZonePx = with(density) { 24.dp.toPx() }
    val edgeSwipeDismissPx = with(density) { 68.dp.toPx() }
    val listState = rememberLazyListState()

    val nestedScrollDismiss = remember(dismissThresholdPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (dragDismissY > 0f && available.y < 0f && source == NestedScrollSource.UserInput) {
                    val next = (dragDismissY + available.y).coerceAtLeast(0f)
                    val consumedY = next - dragDismissY
                    dragDismissY = next
                    return Offset(0f, consumedY)
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                val atTop = listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
                if (atTop && available.y > 0f && source == NestedScrollSource.UserInput) {
                    dragDismissY = (dragDismissY + available.y * 0.72f).coerceAtMost(dismissThresholdPx * 2.2f)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (dragDismissY >= dismissThresholdPx || (dragDismissY > 18f && available.y > 900f)) {
                    dragDismissY = 0f
                    onClose()
                    return available
                }
                dragDismissY = 0f
                return Velocity.Zero
            }
        }
    }

    val roleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        onRefreshDeviceStatus()
    }

    val requestSetDefaultLauncher = {
        var launchedRole = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val rm = context.getSystemService(RoleManager::class.java)
                if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME) && !rm.isRoleHeld(RoleManager.ROLE_HOME)) {
                    roleLauncher.launch(rm.createRequestRoleIntent(RoleManager.ROLE_HOME))
                    launchedRole = true
                }
            } catch (_: Exception) {
            }
        }
        if (!launchedRole) {
            onOpenDefaultLauncher()
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPickWallpaper(uri)
        }
    }

    val multiPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 12)
    ) { uris ->
        if (uris.isNotEmpty()) {
            onAddWallpapersToPlaylist(uris)
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onExportBackup(uri)
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportBackup(uri)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(edgeSwipeZonePx, edgeSwipeDismissPx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (down.position.x > edgeSwipeZonePx) return@awaitEachGesture
                    var dx = 0f
                    var dy = 0f
                    var triggered = false
                    while (true) {
                        val event = awaitPointerEvent()
                        val ch = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                        if (ch == null || !ch.pressed) break
                        val delta = ch.positionChange()
                        dx += delta.x
                        dy += delta.y
                        if (dx > 24f && abs(dx) > abs(dy) * 1.3f) {
                            ch.consume()
                            if (!triggered && dx >= edgeSwipeDismissPx) {
                                triggered = true
                                onClose()
                                break
                            }
                        }
                    }
                }
            }
    ) {
        LiquidGlassBackdrop(darkenForOverlay = true)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationY = animatedDismissY
                    alpha = (1f - (animatedDismissY / (dismissThresholdPx * 3.2f))).coerceIn(0.45f, 1f)
                }
                .nestedScroll(nestedScrollDismiss)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(dismissThresholdPx) {
                        detectVerticalDragGestures(
                            onDragEnd = {
                                if (dragDismissY >= dismissThresholdPx) {
                                    dragDismissY = 0f
                                    onClose()
                                } else {
                                    dragDismissY = 0f
                                }
                            },
                            onDragCancel = { dragDismissY = 0f },
                            onVerticalDrag = { change, dragAmount ->
                                if (dragAmount > 0f || dragDismissY > 0f) {
                                    change.consume()
                                    dragDismissY = (dragDismissY + dragAmount * 0.85f)
                                        .coerceIn(0f, dismissThresholdPx * 2.2f)
                                }
                            }
                        )
                    }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(42.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.28f))
                            .testTag("settings_drag_handle")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.settingsTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = strings.swipeHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(Modifier.height(10.dp))

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val tabs = listOf(strings.tabThemes, strings.tabIcons, strings.tabGestures, strings.tabSystem)
                    items(tabs.indices.toList()) { idx ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (activeTab == idx) glass.accent.copy(alpha = if (glass.isDarkGlass) 0.34f else 0.24f)
                                    else MaterialTheme.colorScheme.surface.copy(alpha = if (glass.isDarkGlass) 0.56f else 0.72f)
                                )
                                .clickable { activeTab = idx }
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                .testTag("settings_tab_$idx")
                        ) {
                            Text(
                                text = tabs[idx],
                                style = MaterialTheme.typography.labelLarge,
                                color = if (activeTab == idx) glass.accentText else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 28.dp),
                modifier = Modifier.weight(1f)
            ) {
                when (activeTab) {
                    0 -> {
                        if (!deviceStatus.isDefaultLauncher) {
                            item {
                                GlassSurface(
                                    Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(20.dp),
                                    tintColor = glass.accent.copy(alpha = 0.16f)
                                ) {
                                    PermissionActionRow(
                                        icon = Icons.Rounded.Home,
                                        title = stringResource(R.string.set_default_launcher),
                                        active = false,
                                        onClick = requestSetDefaultLauncher
                                    )
                                }
                            }
                        }

                        item {
                            GlassSurface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("Presetări vizuale 1-tap", style = MaterialTheme.typography.titleMedium)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        VisualPresetCard(
                                            title = "Ultra Minimal",
                                            subtitle = "Aerisit, curat",
                                            icon = Icons.Rounded.Tune,
                                            colors = listOf(Color(0xFF93C5FD), Color(0xFFE2E8F0)),
                                            tag = "preset_ultra_minimal",
                                            onClick = { onApplyVisualPreset("ULTRA_MINIMAL") },
                                            modifier = Modifier.weight(1f)
                                        )
                                        VisualPresetCard(
                                            title = "Neon Night",
                                            subtitle = "Contrast ridicat",
                                            icon = Icons.Rounded.DarkMode,
                                            colors = listOf(Color(0xFF0F172A), Color(0xFF06B6D4)),
                                            tag = "preset_neon_night",
                                            onClick = { onApplyVisualPreset("NEON_NIGHT") },
                                            modifier = Modifier.weight(1f)
                                        )
                                        VisualPresetCard(
                                            title = "Crystal Day",
                                            subtitle = "Luminos, clar",
                                            icon = Icons.Rounded.LightMode,
                                            colors = listOf(Color(0xFFFFFFFF), Color(0xFF38BDF8)),
                                            tag = "preset_crystal_day",
                                            onClick = { onApplyVisualPreset("CRYSTAL_DAY") },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            GlassSurface(
                                Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(22.dp),
                                tintColor = glass.accent.copy(alpha = 0.14f)
                            ) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = glass.accent, modifier = Modifier.size(20.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Configurează automat după stilul tău", style = MaterialTheme.typography.titleMedium)
                                    }
                                    Text(
                                        text = "Descrie cum vrei să arate și să funcționeze VitroOS, iar Gemini AI ajustează tema, grila, iconițele și dock-ul după aplicațiile tale folosite.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    OutlinedTextField(
                                        value = preferenceInput,
                                        onValueChange = { preferenceInput = it.take(180) },
                                        placeholder = { Text("Preferințele tale…") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth().testTag("ai_preference_input")
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = { onRequestAiPersonalization(preferenceInput) },
                                            enabled = !aiPersonalizing,
                                            colors = ButtonDefaults.buttonColors(containerColor = glass.accent),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.weight(1f).testTag("ai_personalize_button")
                                        ) {
                                            if (aiPersonalizing) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(16.dp),
                                                    strokeWidth = 2.dp,
                                                    color = MaterialTheme.colorScheme.onPrimary
                                                )
                                            } else {
                                                Text("Gemini AI", style = MaterialTheme.typography.labelLarge)
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = { onBuildLocalPreset(preferenceInput) },
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.weight(1f).testTag("local_preset_button")
                                        ) {
                                            Text("Preset local", style = MaterialTheme.typography.labelLarge)
                                        }
                                    }
                                    if (!aiPersonalizationError.isNullOrBlank()) {
                                        Text(
                                            text = aiPersonalizationError,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                        if ("app check" in aiPersonalizationError.lowercase() || "cheia" in aiPersonalizationError.lowercase()) {
                                            Button(
                                                onClick = { activeTab = 3 },
                                                colors = ButtonDefaults.buttonColors(containerColor = glass.accent),
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.fillMaxWidth().testTag("open_ai_key_from_themes")
                                            ) {
                                                Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Adaugă cheie Google AI Studio")
                                            }
                                        }
                                        if ("app check" in aiPersonalizationError.lowercase() && appCheckToken.isNotBlank()) {
                                            OutlinedButton(
                                                onClick = {
                                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                    cm?.setPrimaryClip(ClipData.newPlainText("AppCheckDebugToken", appCheckToken))
                                                    appCheckCopied = true
                                                },
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(if (appCheckCopied) "Token App Check copiat!" else "Copiază token App Check")
                                            }
                                        }
                                    }
                                    aiPersonalizationProposal?.let { prop ->
                                        GlassSurface(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(16.dp),
                                            elevatedAlphaBoost = 0.08f
                                        ) {
                                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text(
                                                    text = if (prop.isLocalPreset) "Propunere locală" else "Propunere Gemini AI",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = glass.accent
                                                )
                                                Text(prop.explanationRo, style = MaterialTheme.typography.bodySmall)
                                                Text(
                                                    text = "Mod: ${ThemeMode.fromRaw(prop.themeMode).labelRo} • Stil: ${IconStyle.fromRaw(prop.activeIconStyle).labelRo} • Grilă: ${prop.gridColumns} col • Dock: ${prop.dockPackages.size} aplicații",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.End
                                                ) {
                                                    TextButton(onClick = onDismissPersonalization) {
                                                        Text("Renunță")
                                                    }
                                                    Spacer(Modifier.width(6.dp))
                                                    Button(
                                                        onClick = { onApplyPersonalization(prop) },
                                                        colors = ButtonDefaults.buttonColors(containerColor = glass.accent),
                                                        modifier = Modifier.testTag("apply_personalization_button")
                                                    ) {
                                                        Text("Aplică")
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            GlassSurface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("Mod Liquid Glass", style = MaterialTheme.typography.titleMedium)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        ThemeMode.entries.forEach { mode ->
                                            val sel = settings.themeMode == mode.name
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(
                                                        if (sel) glass.accent.copy(alpha = 0.28f)
                                                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)
                                                    )
                                                    .clickable { onUpdateSettings(settings.copy(themeMode = mode.name)) }
                                                    .padding(vertical = 10.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(mode.labelRo, style = MaterialTheme.typography.labelMedium)
                                            }
                                        }
                                    }
                                    SettingSwitchRow(
                                        title = "Mod Economic (baterie redusă)",
                                        subtitle = "Dezactivează blur-ul continuu și reflexia animată",
                                        checked = settings.batterySaverGlass,
                                        onCheckedChange = { onUpdateSettings(settings.copy(batterySaverGlass = it)) }
                                    )
                                    SettingSwitchRow(
                                        title = "Teme zilnice automate",
                                        subtitle = "Schimbă automat paleta Liquid Glass Luni–Duminică",
                                        checked = settings.autoDailyTheme,
                                        onCheckedChange = { onUpdateSettings(settings.copy(autoDailyTheme = it)) }
                                    )
                                    Text(
                                        text = "Transparență sticlă: ${(todayTheme.glassOpacity * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    Slider(
                                        value = todayTheme.glassOpacity.toFloat(),
                                        onValueChange = {
                                            onUpdateDailyTheme(todayTheme.copy(glassOpacity = it.toDouble()))
                                        },
                                        valueRange = 0.15f..0.85f
                                    )
                                    Text(
                                        text = "Intensitate blur: ${todayTheme.blurIntensity} dp",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    Slider(
                                        value = todayTheme.blurIntensity.toFloat(),
                                        onValueChange = {
                                            onUpdateDailyTheme(todayTheme.copy(blurIntensity = it.toLong()))
                                        },
                                        valueRange = 0f..32f
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            photoPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Alege fundal din galerie")
                                    }
                                    if (settings.customWallpaperUri.isNotBlank()) {
                                        Text(
                                            text = "Contrast / întunecare fundal: ${(wallpaperDimAlpha * 100).toInt()}%",
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                        Slider(
                                            value = wallpaperDimAlpha,
                                            onValueChange = onChangeWallpaperDimAlpha,
                                            valueRange = 0f..0.60f
                                        )
                                    }
                                    SettingSwitchRow(
                                        title = "Mod Zi / Noapte automat după wallpaper",
                                        subtitle = "Fundal întunecat → Noapte • Fundal luminos → Zi",
                                        checked = autoThemeFromWallpaper,
                                        onCheckedChange = onToggleAutoThemeFromWallpaper
                                    )
                                    SettingSwitchRow(
                                        title = "Paletă dinamică din wallpaper",
                                        subtitle = if (dynamicAccentHex.isNotBlank()) "Nuanță detectată: $dynamicAccentHex" else "Extrage automat culoarea dominantă a fundalului",
                                        checked = useDynamicPalette,
                                        onCheckedChange = onToggleDynamicPalette
                                    )
                                }
                            }
                        }

                        item {
                            GlassSurface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.Collections, contentDescription = null, tint = glass.accent, modifier = Modifier.size(20.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text("Galerie wallpaper automată", style = MaterialTheme.typography.titleMedium)
                                        }
                                        Text(
                                            text = "${wallpaperPlaylistUris.size} img.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = glass.accent
                                        )
                                    }
                                    Text(
                                        text = "Alege mai multe imagini din galerie, iar VitroOS le schimbă automat la intervalul ales și adaptează modul Zi / Noapte.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = {
                                                multiPhotoPicker.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = glass.accent),
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.weight(1f).testTag("pick_multiple_wallpapers_button")
                                        ) {
                                            Icon(Icons.Rounded.Collections, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Adaugă mai multe", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        if (wallpaperPlaylistUris.size >= 2) {
                                            OutlinedButton(
                                                onClick = onRotateNextWallpaper,
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier.testTag("rotate_wallpaper_now_button")
                                            ) {
                                                Icon(Icons.Rounded.Shuffle, contentDescription = "Schimbă acum", modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Următorul")
                                            }
                                        }
                                    }
                                    Text("Interval schimbare automată:", style = MaterialTheme.typography.labelLarge)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        listOf(0 to "Oprit", 1 to "1h", 2 to "2h", 3 to "3h", 6 to "6h", 12 to "12h").forEach { (hours, label) ->
                                            val sel = wallpaperRotationIntervalHours == hours
                                            Box(
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(
                                                        if (sel) glass.accent.copy(alpha = 0.28f)
                                                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                                                    )
                                                    .clickable { onChangeWallpaperRotationHours(hours) }
                                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                                    .testTag("wallpaper_interval_$hours"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = if (sel) glass.accent else MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                    if (wallpaperPlaylistUris.isNotEmpty()) {
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            items(wallpaperPlaylistUris, key = { it }) { uriStr ->
                                                val isActive = settings.customWallpaperUri == uriStr
                                                Box(
                                                    modifier = Modifier
                                                        .size(width = 76.dp, height = 112.dp)
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .border(
                                                            width = if (isActive) 2.5.dp else 1.dp,
                                                            color = if (isActive) glass.accent else Color.White.copy(alpha = 0.35f),
                                                            shape = RoundedCornerShape(14.dp)
                                                        )
                                                        .clickable { onSelectPlaylistWallpaper(uriStr) }
                                                ) {
                                                    AsyncImage(
                                                        model = android.net.Uri.parse(uriStr),
                                                        contentDescription = "Wallpaper salvat",
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                    Box(
                                                        modifier = Modifier
                                                            .align(Alignment.TopEnd)
                                                            .minimumInteractiveComponentSize()
                                                            .size(22.dp)
                                                            .clip(CircleShape)
                                                            .background(Color.Black.copy(alpha = 0.62f))
                                                            .clickable { onRemoveWallpaperFromPlaylist(uriStr) },
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Close,
                                                            contentDescription = "Șterge wallpaper",
                                                            tint = Color.White,
                                                            modifier = Modifier.size(13.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        items(dailyThemes, key = { it.dayOfWeek }) { day ->
                            GlassSurface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${VitroDefaults.dayLabelsRo[day.dayOfWeek] ?: day.dayOfWeek} • ${day.title}",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(parseHexColor(day.accentHex))
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        accentChoices.forEach { hex ->
                                            val chosen = day.accentHex.equals(hex, ignoreCase = true)
                                            Box(
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .size(if (chosen) 30.dp else 24.dp)
                                                    .clip(CircleShape)
                                                    .background(parseHexColor(hex))
                                                    .clickable { onUpdateDailyTheme(day.copy(accentHex = hex)) }
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        BackdropPreset.entries.forEach { preset ->
                                            val sel = day.backdropPreset == preset.name
                                            Box(
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(
                                                        if (sel) glass.accent.copy(alpha = 0.24f)
                                                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                                                    )
                                                    .clickable { onUpdateDailyTheme(day.copy(backdropPreset = preset.name)) }
                                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = preset.labelRo,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = if (sel) glass.accent else MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        if (previewApps.isNotEmpty()) {
                            item {
                                val currentStyle = IconStyle.fromRaw(settings.activeIconStyle)
                                val previewSize = (50f * settings.iconScale.toFloat()).coerceIn(38f, 64f).dp
                                GlassSurface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
                                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text("Previzualizare live", style = MaterialTheme.typography.titleMedium)
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceEvenly
                                        ) {
                                            previewApps.take(4).forEach { app ->
                                                AppIconItem(
                                                    app = app,
                                                    iconStyle = currentStyle,
                                                    iconSize = previewSize,
                                                    showLabel = settings.showHomeLabels,
                                                    showBadge = settings.showNotificationBadges,
                                                    locked = false,
                                                    onClick = {},
                                                    onLongClick = {}
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            GlassSurface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text("Stil iconițe integrate", style = MaterialTheme.typography.titleMedium)
                                    IconStyle.entries.forEach { style ->
                                        val sel = settings.activeIconStyle == style.name
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(if (sel) glass.accent.copy(alpha = 0.22f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                                                .clickable { onUpdateSettings(settings.copy(activeIconStyle = style.name)) }
                                                .padding(12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(style.labelRo, style = MaterialTheme.typography.bodyLarge)
                                            if (sel) Text("ACTIV", style = MaterialTheme.typography.labelSmall, color = glass.accent)
                                        }
                                    }

                                    Text("Dimensiune iconițe: ${(settings.iconScale * 100).toInt()}%", style = MaterialTheme.typography.labelLarge)
                                    Slider(
                                        value = settings.iconScale.toFloat(),
                                        onValueChange = { onUpdateSettings(settings.copy(iconScale = it.toDouble())) },
                                        valueRange = 0.75f..1.30f
                                    )

                                    Text("Coloane grilă (Home & Sertar)", style = MaterialTheme.typography.labelLarge)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf(3L, 4L, 5L, 6L).forEach { cols ->
                                            val sel = settings.gridColumns == cols
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .minimumInteractiveComponentSize()
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(if (sel) glass.accent.copy(alpha = 0.25f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
                                                    .clickable { onUpdateSettings(settings.copy(gridColumns = cols)) }
                                                    .padding(vertical = 10.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text("$cols col.", style = MaterialTheme.typography.labelLarge)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            GlassSurface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Pachete de iconițe instalate (ADW/Nova)", style = MaterialTheme.typography.titleMedium)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(if (settings.iconPackPackage.isBlank()) glass.accent.copy(alpha = 0.22f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                                            .clickable { onUpdateSettings(settings.copy(iconPackPackage = "")) }
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("VitroOS Implicit", style = MaterialTheme.typography.bodyLarge)
                                        if (settings.iconPackPackage.isBlank()) Text("ACTIV", style = MaterialTheme.typography.labelSmall, color = glass.accent)
                                    }
                                    if (iconPacks.isEmpty()) {
                                        Text(
                                            text = "Instalează orice pachet ADW/Nova/Lawnchair pentru a-l activa aici instant.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    } else {
                                        iconPacks.forEach { pack ->
                                            val sel = settings.iconPackPackage == pack.packageName
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(if (sel) glass.accent.copy(alpha = 0.22f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                                                    .clickable { onUpdateSettings(settings.copy(iconPackPackage = pack.packageName)) }
                                                    .padding(12.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(pack.label, style = MaterialTheme.typography.bodyLarge)
                                                if (sel) Text("ACTIV", style = MaterialTheme.typography.labelSmall, color = glass.accent)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        items(gestures, key = { it.trigger }) { g ->
                            val triggerEnum = GestureTrigger.fromRaw(g.trigger)
                            val actionEnum = GestureAction.fromRaw(g.action)
                            GlassSurface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(triggerEnum.labelRo, style = MaterialTheme.typography.titleMedium)
                                            Text(actionEnum.labelRo, style = MaterialTheme.typography.bodyMedium, color = glass.accent)
                                        }
                                        Switch(
                                            checked = g.enabled,
                                            onCheckedChange = { onUpdateGesture(g.copy(enabled = it)) }
                                        )
                                    }
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(GestureAction.entries) { act ->
                                            val sel = g.action == act.name
                                            Box(
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(if (sel) glass.accent.copy(alpha = 0.25f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
                                                    .clickable { onUpdateGesture(g.copy(action = act.name)) }
                                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(act.labelRo, style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        item {
                            GlassSurface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("Widgeturi & Notificări", style = MaterialTheme.typography.titleMedium)
                                    SettingSwitchRow(
                                        title = "Widgeturi inteligente pe Home",
                                        subtitle = "Afișează AI Focus, Notificări Live și Stare Sistem",
                                        checked = settings.showSmartWidgets,
                                        onCheckedChange = { onUpdateSettings(settings.copy(showSmartWidgets = it)) }
                                    )
                                    SettingSwitchRow(
                                        title = "Badge-uri notificări pe iconițe",
                                        subtitle = "Afișează numărul alertelor necitite în timp real",
                                        checked = settings.showNotificationBadges,
                                        onCheckedChange = { onUpdateSettings(settings.copy(showNotificationBadges = it)) }
                                    )
                                    SettingSwitchRow(
                                        title = "Etichete aplicații pe Home",
                                        subtitle = "Ascunde numele pentru un aspect minimalist curat",
                                        checked = settings.showHomeLabels,
                                        onCheckedChange = { onUpdateSettings(settings.copy(showHomeLabels = it)) }
                                    )
                                    SettingSwitchRow(
                                        title = "Bară căutare pe Home",
                                        subtitle = "Afișează bara de căutare rapidă deasupra dock-ului",
                                        checked = settings.showSearchBar,
                                        onCheckedChange = { onUpdateSettings(settings.copy(showSearchBar = it)) }
                                    )
                                }
                            }
                        }

                        item {
                            var pageTitleDraft by remember(homePageTitle) { mutableStateOf(homePageTitle) }
                            GlassSurface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("Experiență VitroOS v1.9 Beta", style = MaterialTheme.typography.titleMedium)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Language, contentDescription = null, tint = glass.accentText, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(strings.languageTitle, style = MaterialTheme.typography.bodyLarge)
                                            Text(strings.languageSubtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        AppLanguage.entries.forEach { lang ->
                                            val sel = AppLanguage.fromCode(appLanguage) == lang
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(
                                                        if (sel) glass.accent.copy(alpha = if (glass.isDarkGlass) 0.34f else 0.22f)
                                                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                                                    )
                                                    .border(
                                                        width = if (sel) 1.dp else 0.dp,
                                                        color = if (sel) glass.accent else Color.Transparent,
                                                        shape = RoundedCornerShape(12.dp)
                                                    )
                                                    .clickable { onSelectLanguage(lang.code) }
                                                    .padding(vertical = 10.dp)
                                                    .testTag("settings_lang_${lang.code.lowercase()}"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = lang.label,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = if (sel) glass.accentText else MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                    SettingSwitchRow(
                                        title = strings.ecoAutoTitle,
                                        subtitle = if (autoEcoTriggered) "${strings.ecoAutoSubtitle} • (${strings.activeBadge})" else strings.ecoAutoSubtitle,
                                        checked = autoEcoOnBatterySaver,
                                        onCheckedChange = onToggleAutoEcoOnBatterySaver
                                    )
                                    SettingSwitchRow(
                                        title = strings.oneHandTitle,
                                        subtitle = strings.oneHandSubtitle,
                                        checked = oneHandMode,
                                        onCheckedChange = onToggleOneHandMode
                                    )
                                    SettingSwitchRow(
                                        title = "Glass Pill live sus (central)",
                                        subtitle = "Pastilă compactă sus-centru care apare doar când ai notificări",
                                        checked = showGlassPill,
                                        onCheckedChange = onToggleShowGlassPill
                                    )
                                    SettingSwitchRow(
                                        title = "Feedback haptic rafinat",
                                        subtitle = "Micro-vibrații discrete pentru sertar, seif și mod Focus",
                                        checked = hapticsEnabled,
                                        onCheckedChange = onToggleHaptics
                                    )
                                    SettingSwitchRow(
                                        title = "Mod Condus auto (Bluetooth / Mașină)",
                                        subtitle = "Activează profilul Condus la conectarea audio Bluetooth",
                                        checked = autoDriveBluetooth,
                                        onCheckedChange = onToggleAutoDriveBluetooth
                                    )
                                    OutlinedTextField(
                                        value = pageTitleDraft,
                                        onValueChange = {
                                            val clean = it.take(28)
                                            pageTitleDraft = clean
                                            onChangeHomePageTitle(clean)
                                        },
                                        label = { Text("Titlu pagină principală") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth().testTag("home_page_title_input")
                                    )
                                }
                            }
                        }

                        item {
                            GlassSurface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("Permisiuni sistem Android", style = MaterialTheme.typography.titleMedium)
                                    PermissionActionRow(
                                        icon = Icons.Rounded.Home,
                                        title = stringResource(R.string.set_default_launcher),
                                        active = deviceStatus.isDefaultLauncher,
                                        onClick = requestSetDefaultLauncher
                                    )
                                    PermissionActionRow(
                                        icon = Icons.Rounded.NotificationsActive,
                                        title = stringResource(R.string.enable_notifications),
                                        active = deviceStatus.hasNotificationAccess,
                                        onClick = onOpenNotificationAccess
                                    )
                                    PermissionActionRow(
                                        icon = Icons.Rounded.QueryStats,
                                        title = stringResource(R.string.enable_usage_stats),
                                        active = deviceStatus.hasUsageStatsAccess,
                                        onClick = onOpenUsageAccess
                                    )
                                }
                            }
                        }

                        item {
                            GlassSurface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = glass.accent)
                                        Spacer(Modifier.width(10.dp))
                                        Column {
                                            Text("Backup Cloud Firestore", style = MaterialTheme.typography.titleMedium)
                                            Text(userEmail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    Button(
                                        onClick = onBackupNow,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = glass.accent),
                                        modifier = Modifier.fillMaxWidth().testTag("backup_now_button")
                                    ) {
                                        Text("Sincronizează acum în cloud", style = MaterialTheme.typography.labelLarge)
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { exportBackupLauncher.launch("vitroos-backup-v1.9.json") },
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.weight(1f).testTag("export_backup_button")
                                        ) {
                                            Text("Export JSON", style = MaterialTheme.typography.labelLarge)
                                        }
                                        OutlinedButton(
                                            onClick = { importBackupLauncher.launch(arrayOf("application/json")) },
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier.weight(1f).testTag("import_backup_button")
                                        ) {
                                            Text("Import JSON", style = MaterialTheme.typography.labelLarge)
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = onSignOut,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth().testTag("sign_out_button")
                                    ) {
                                        Icon(Icons.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(stringResource(R.string.sign_out))
                                    }
                                    var keyDraft by remember(personalGeminiApiKey) { mutableStateOf(personalGeminiApiKey) }
                                    var showKeyPlain by remember { mutableStateOf(false) }
                                    val hasSavedKey = personalGeminiApiKey.isNotBlank()

                                    GlassSurface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(16.dp),
                                        tintColor = glass.accent.copy(alpha = 0.14f)
                                    ) {
                                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                                    Icon(Icons.Rounded.Key, contentDescription = null, tint = glass.accent, modifier = Modifier.size(18.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    Text("Cheie personală Gemini AI", style = MaterialTheme.typography.titleMedium)
                                                }
                                                Text(
                                                    text = if (hasSavedKey) "DIRECT ACTIV" else "APP CHECK",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (hasSavedKey) MaterialTheme.colorScheme.tertiary else glass.accent
                                                )
                                            }
                                            Text(
                                                text = "Lipește o cheie gratuită din Google AI Studio (salvată exclusiv local pe telefon, niciodată în cloud/backup) ca Gemini AI să meargă direct în APK.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            OutlinedTextField(
                                                value = keyDraft,
                                                onValueChange = { keyDraft = it.trim().take(256) },
                                                label = { Text("Cheie API Google AI Studio") },
                                                placeholder = { Text("AIzaSy...") },
                                                singleLine = true,
                                                visualTransformation = if (showKeyPlain) VisualTransformation.None else PasswordVisualTransformation(),
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                                                trailingIcon = {
                                                    IconButton(onClick = { showKeyPlain = !showKeyPlain }) {
                                                        Icon(
                                                            imageVector = if (showKeyPlain) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                            contentDescription = if (showKeyPlain) "Ascunde cheia" else "Afișează cheia"
                                                        )
                                                    }
                                                },
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier.fillMaxWidth().testTag("personal_gemini_key_input")
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Button(
                                                    onClick = { onVerifyPersonalGeminiKey(keyDraft) },
                                                    enabled = !keyVerificationLoading && keyDraft.isNotBlank(),
                                                    colors = ButtonDefaults.buttonColors(containerColor = glass.accent),
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier.weight(1f).testTag("verify_gemini_key_button")
                                                ) {
                                                    if (keyVerificationLoading) {
                                                        CircularProgressIndicator(
                                                            modifier = Modifier.size(16.dp),
                                                            strokeWidth = 2.dp,
                                                            color = MaterialTheme.colorScheme.onPrimary
                                                        )
                                                    } else {
                                                        Text("Testează & Salvează", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    }
                                                }
                                                OutlinedButton(
                                                    onClick = { onSavePersonalGeminiKey(keyDraft) },
                                                    enabled = keyDraft.isNotBlank(),
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier.testTag("save_gemini_key_button")
                                                ) {
                                                    Text("Salvează")
                                                }
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                TextButton(
                                                    onClick = { uriHandler.openUri("https://aistudio.google.com/apikey") },
                                                    modifier = Modifier.testTag("open_aistudio_apikey_link")
                                                ) {
                                                    Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Obține cheie gratuită")
                                                }
                                                if (hasSavedKey) {
                                                    TextButton(
                                                        onClick = {
                                                            keyDraft = ""
                                                            onSavePersonalGeminiKey("")
                                                        },
                                                        modifier = Modifier.testTag("clear_gemini_key_button")
                                                    ) {
                                                        Text("Șterge cheia", color = MaterialTheme.colorScheme.error)
                                                    }
                                                }
                                            }
                                            keyVerificationMessage?.let { (ok, msg) ->
                                                val isQuotaWarning = ok && ("cot" in msg.lowercase() || "limit" in msg.lowercase() || "0" in msg)
                                                Text(
                                                    text = msg,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = when {
                                                        !ok -> MaterialTheme.colorScheme.error
                                                        isQuotaWarning -> MaterialTheme.colorScheme.primary
                                                        else -> MaterialTheme.colorScheme.tertiary
                                                    }
                                                )
                                            }
                                        }
                                    }

                                    if (appCheckToken.isNotBlank()) {
                                        GlassSurface(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(16.dp),
                                            tintColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f)
                                        ) {
                                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text("Alternativ: Firebase App Check (fără cheie)", style = MaterialTheme.typography.labelLarge, color = glass.accent)
                                                Text(
                                                    text = "Token: ${appCheckToken.take(8)}…${appCheckToken.takeLast(6)} • Adaugă-l în Firebase Console → App Check → Manage debug tokens.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                OutlinedButton(
                                                    onClick = {
                                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                        cm?.setPrimaryClip(ClipData.newPlainText("AppCheckDebugToken", appCheckToken))
                                                        appCheckCopied = true
                                                    },
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier.fillMaxWidth().testTag("copy_app_check_token_button")
                                                ) {
                                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(if (appCheckCopied) "Token copiat în clipboard!" else "Copiază token App Check")
                                                }
                                            }
                                        }
                                    }
                                    var diagCopied by remember { mutableStateOf(false) }
                                    GlassSurface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(16.dp),
                                        tintColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
                                    ) {
                                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, tint = glass.accentText, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(strings.betaCardTitle, style = MaterialTheme.typography.titleMedium)
                                            }
                                            Text(
                                                text = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL} • Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            OutlinedButton(
                                                onClick = onOpenOnboarding,
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.fillMaxWidth().testTag("replay_onboarding_button")
                                            ) {
                                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(strings.onboardingReplay)
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    val report = buildString {
                                                        appendLine("VitroOS v1.9.0 Beta (code 21)")
                                                        appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
                                                        appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
                                                        appendLine("Language: $appLanguage")
                                                        appendLine("DefaultLauncher: ${deviceStatus.isDefaultLauncher}")
                                                        appendLine("NotifAccess: ${deviceStatus.hasNotificationAccess}")
                                                        appendLine("UsageAccess: ${deviceStatus.hasUsageStatsAccess}")
                                                        appendLine("AutoEcoActive: $autoEcoTriggered")
                                                    }
                                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                    cm?.setPrimaryClip(ClipData.newPlainText("VitroOSBetaReport", report))
                                                    diagCopied = true
                                                },
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier.fillMaxWidth().testTag("copy_beta_diagnostics_button")
                                            ) {
                                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(if (diagCopied) strings.diagnosticsCopied else strings.copyDiagnostics)
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Rounded.Info, contentDescription = null, tint = glass.accentText, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(strings.whatsNewTitle, style = MaterialTheme.typography.labelLarge, color = glass.accentText)
                                            }
                                            Text(
                                                text = strings.whatsNewBody,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(strings.privacyTitle, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                                            Text(
                                                text = strings.privacyBody,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = { showResetConfirm = true },
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth().testTag("reset_defaults_button")
                                    ) {
                                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Resetează la setările implicite")
                                    }
                                    Text(
                                        text = "VitroOS v1.9.0 Beta • Liquid Glass Launcher",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showResetConfirm) {
            AlertDialog(
                onDismissRequest = { showResetConfirm = false },
                title = { Text("Resetezi la setările implicite?") },
                text = { Text("Temele, stilul sticlei, grila și aspectul ecranului Home revin la valorile implicite. Aplicațiile ascunse și cheia Gemini rămân intacte.") },
                confirmButton = {
                    Button(
                        onClick = {
                            showResetConfirm = false
                            onResetDefaults()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = glass.accent)
                    ) {
                        Text("Resetează")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showResetConfirm = false }) {
                        Text("Anulează")
                    }
                }
            )
        }
    }
}

@Composable
private fun VisualPresetCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    colors: List<Color>,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
            .clickable(onClick = onClick)
            .padding(8.dp)
            .testTag(tag),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Brush.linearGradient(colors)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (colors.first() == Color(0xFF0F172A)) Color.White else Color(0xFF0F172A),
                modifier = Modifier.size(18.dp)
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun PermissionActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val glass = LocalGlassConfig.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = glass.accent, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text(title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(
            text = if (active) "ACTIV" else "SETEAZĂ",
            style = MaterialTheme.typography.labelSmall,
            color = if (active) MaterialTheme.colorScheme.tertiary else glass.accent
        )
    }
}
