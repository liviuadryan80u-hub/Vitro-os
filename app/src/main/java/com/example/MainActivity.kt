package com.example

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.credentials.CredentialManager
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AppFolder
import com.example.data.GeminiAiService
import com.example.data.IconStyle
import com.example.data.LocalUsageStore
import com.example.data.ThemeMode
import com.example.data.VitroCloudRepository
import com.example.data.configureAppCheck
import com.example.launcher.AppDiscoveryManager
import com.example.launcher.BiometricAuthHelper
import com.example.launcher.FocusProfile
import com.example.launcher.InstalledApp
import com.example.launcher.signOutGoogle
import com.example.ui.components.AppContextMenuSheet
import com.example.ui.components.FolderDetailSheet
import com.example.ui.screens.AppDrawerOverlay
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.GlobalSearchOverlay
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OnboardingSheet
import com.example.ui.screens.PrivateVaultScreen
import com.example.ui.screens.SettingsSheet
import com.example.ui.theme.LiquidGlassBackdrop
import com.example.ui.theme.LocalGlassConfig
import com.example.ui.theme.LocalVitroStrings
import com.example.ui.theme.VitroOSTheme
import com.example.ui.theme.parseHexColor
import com.example.ui.theme.resolveVitroStrings
import com.example.viewmodel.ActiveOverlay
import com.example.viewmodel.LauncherViewModel
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure App Check with launch intent before setContent, ViewModels, or Firebase calls.
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        preferHighestRefreshRate()

        setContent {
            VitroOSAppRoot()
        }
    }

    private fun preferHighestRefreshRate() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val bestMode = display?.supportedModes?.maxByOrNull { it.refreshRate }
                if (bestMode != null && bestMode.refreshRate > 60f) {
                    val attrs = window.attributes
                    attrs.preferredDisplayModeId = bestMode.modeId
                    window.attributes = attrs
                }
            }
        } catch (_: Exception) {
        }
    }
}

@Composable
private fun VitroOSAppRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val systemDark = isSystemInDarkTheme()

    if (currentUser == null) {
        VitroOSTheme(darkTheme = systemDark) {
            AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
        }
    } else {
        val uid = currentUser!!.uid
        val email = currentUser!!.email.orEmpty().ifBlank { "Cont Google conectat" }
        val appContext = LocalContext.current.applicationContext

        key(uid) {
            val vm: LauncherViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        LauncherViewModel(
                            appContext = appContext,
                            cloudRepo = VitroCloudRepository(appContext),
                            localUsage = LocalUsageStore(appContext),
                            appManager = AppDiscoveryManager(appContext),
                            aiService = GeminiAiService()
                        )
                    }
                }
            )
            VitroLauncherHost(vm = vm, userEmail = email, systemDark = systemDark)
        }
    }
}

@Composable
private fun VitroLauncherHost(
    vm: LauncherViewModel,
    userEmail: String,
    systemDark: Boolean
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Live auto-refresh whenever apps are installed, updated, or uninstalled
    DisposableEffect(context, vm) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                vm.refreshInstalledAppsOnly()
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(
            context,
            receiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        onDispose {
            try {
                context.unregisterReceiver(receiver)
            } catch (_: Exception) {
            }
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, vm) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                vm.refreshLiveTelemetry()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val settingsState by vm.settingsState.collectAsStateWithLifecycle()
    val dailyThemesState by vm.dailyThemesState.collectAsStateWithLifecycle()
    val gesturesState by vm.gesturesState.collectAsStateWithLifecycle()
    val foldersState by vm.foldersState.collectAsStateWithLifecycle()
    val vaultState by vm.vaultState.collectAsStateWithLifecycle()
    val insightState by vm.smartInsightState.collectAsStateWithLifecycle()
    val extras by vm.extrasState.collectAsStateWithLifecycle()
    val mediaState by vm.mediaState.collectAsStateWithLifecycle()
    val torchOn by vm.torchOn.collectAsStateWithLifecycle()
    val usageSummary by vm.usageSummary.collectAsStateWithLifecycle()
    val calendarEvents by vm.calendarEvents.collectAsStateWithLifecycle()
    val allApps by vm.enrichedApps.collectAsStateWithLifecycle()
    val iconPacks by vm.iconPacks.collectAsStateWithLifecycle()
    val deviceStatus by vm.deviceStatus.collectAsStateWithLifecycle()
    val notifications by vm.liveNotifications.collectAsStateWithLifecycle()
    val liveTimers by vm.liveTimers.collectAsStateWithLifecycle()
    val weatherState by vm.weatherState.collectAsStateWithLifecycle()
    val overlay by vm.activeOverlay.collectAsStateWithLifecycle()
    val vaultUnlocked by vm.vaultUnlocked.collectAsStateWithLifecycle()
    val banner by vm.statusBanner.collectAsStateWithLifecycle()
    val aiLoading by vm.aiLoading.collectAsStateWithLifecycle()
    val aiError by vm.aiError.collectAsStateWithLifecycle()
    val aiPersonalizing by vm.aiPersonalizing.collectAsStateWithLifecycle()
    val aiPersonalizationProposal by vm.aiPersonalizationProposal.collectAsStateWithLifecycle()
    val aiPersonalizationError by vm.aiPersonalizationError.collectAsStateWithLifecycle()
    val keyVerificationLoading by vm.keyVerificationLoading.collectAsStateWithLifecycle()
    val keyVerificationMessage by vm.keyVerificationMessage.collectAsStateWithLifecycle()
    val searchAiLoading by vm.searchAiLoading.collectAsStateWithLifecycle()
    val searchAiAnswer by vm.searchAiAnswer.collectAsStateWithLifecycle()
    val searchAiError by vm.searchAiError.collectAsStateWithLifecycle()
    var settingsInitialTab by remember { mutableStateOf(0) }
    var pendingFreeMovePkg by remember { mutableStateOf<String?>(null) }
    var showOnboardingReplay by remember { mutableStateOf(false) }

    val settings = (settingsState as? UiState.Success)?.data ?: vm.effectiveSettings()
    val vault = (vaultState as? UiState.Success)?.data ?: vm.effectiveVault()
    val insight = (insightState as? UiState.Success)?.data
    val folders = (foldersState as? UiState.Success)?.data.orEmpty()
    val dailyThemes = remember(dailyThemesState) { vm.effectiveDailyThemes() }
    val todayTheme = remember(dailyThemes) { vm.todayTheme() }
    val gestures = remember(gesturesState) { vm.effectiveGestures() }

    val darkTheme = when (ThemeMode.fromRaw(settings.themeMode)) {
        ThemeMode.DAY -> false
        ThemeMode.NIGHT -> true
        ThemeMode.ADAPTIVE -> systemDark
    }
    val accentColor = remember(
        extras.focusProfile,
        extras.useDynamicWallpaperPalette,
        extras.dynamicAccentHex,
        settings.autoDailyTheme,
        todayTheme.accentHex,
        darkTheme
    ) {
        when {
            extras.focusProfile != FocusProfile.ALL -> parseHexColor(extras.focusProfile.accentHex)
            extras.useDynamicWallpaperPalette && extras.dynamicAccentHex.isNotBlank() -> parseHexColor(extras.dynamicAccentHex)
            settings.autoDailyTheme -> parseHexColor(todayTheme.accentHex)
            else -> parseHexColor(if (darkTheme) "#38BDF8" else "#2563EB")
        }
    }

    val hiddenSet = remember(vault.hiddenPackages) { vault.hiddenPackages.toSet() }
    val lockedSet = remember(vault.lockedPackages) { vault.lockedPackages.toSet() }
    val visibleApps = remember(allApps, hiddenSet) { allApps.filter { it.packageName !in hiddenSet } }

    var contextMenuApp by remember { mutableStateOf<InstalledApp?>(null) }
    var activeFolder by remember { mutableStateOf<AppFolder?>(null) }

    val safeLaunchApp: (InstalledApp) -> Unit = { app ->
        if (app.packageName in lockedSet && vault.requireBiometric && !vaultUnlocked) {
            BiometricAuthHelper.authenticate(
                context = context,
                title = "Deblochează ${app.label}",
                subtitle = "Aplicație protejată biometric",
                onSuccess = { vm.launchApp(app.packageName) },
                onError = {}
            )
        } else {
            vm.launchApp(app.packageName)
        }
    }

    val isPowerSaveActive = remember(context, deviceStatus.batteryPercent, deviceStatus.charging) {
        try {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? android.os.PowerManager
            pm?.isPowerSaveMode == true
        } catch (_: Exception) {
            false
        }
    }
    val isLowRamDevice = remember(context) {
        try {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? android.app.ActivityManager
            am?.isLowRamDevice == true
        } catch (_: Exception) {
            false
        }
    }
    val autoEcoTriggered = extras.autoEcoOnBatterySaver && (isPowerSaveActive || isLowRamDevice)
    val effectiveBatterySaverGlass = settings.batterySaverGlass || autoEcoTriggered
    val vitroStrings = remember(extras.appLanguage) { resolveVitroStrings(extras.appLanguage) }

    VitroOSTheme(
        darkTheme = darkTheme,
        accentColor = accentColor,
        glassOpacity = todayTheme.glassOpacity.toFloat(),
        blurIntensity = todayTheme.blurIntensity.toInt(),
        batterySaverGlass = effectiveBatterySaverGlass,
        backdropPreset = if (settings.customWallpaperUri.isNotBlank()) "CUSTOM" else todayTheme.backdropPreset,
        customWallpaperUri = settings.customWallpaperUri,
        customWallpaperIsDark = extras.customWallpaperIsDark,
        wallpaperDimAlpha = extras.wallpaperDimAlpha
    ) {
        androidx.compose.runtime.CompositionLocalProvider(LocalVitroStrings provides vitroStrings) {
        val glass = LocalGlassConfig.current
        val view = LocalView.current
        val lightSystemBars = when (overlay) {
            ActiveOverlay.NONE -> !glass.useLightTextOnWallpaper
            else -> !darkTheme
        }
        if (!view.isInEditMode) {
            SideEffect {
                val window = (view.context as? Activity)?.window ?: return@SideEffect
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = lightSystemBars
                controller.isAppearanceLightNavigationBars = lightSystemBars
            }
        }
        Box(modifier = Modifier.fillMaxSize()) {
            LiquidGlassBackdrop()

            AnimatedContent(
                targetState = overlay,
                transitionSpec = {
                    (fadeIn(spring(stiffness = 500f)) + scaleIn(initialScale = 0.96f, animationSpec = spring(stiffness = 420f))) togetherWith
                        (fadeOut(spring(stiffness = 500f)) + scaleOut(targetScale = 1.03f, animationSpec = spring(stiffness = 420f)))
                },
                label = "vitro_overlay_switch"
            ) { currentOverlay ->
                when (currentOverlay) {
                    ActiveOverlay.NONE -> HomeScreen(
                        settings = settings,
                        todayTheme = todayTheme,
                        visibleApps = visibleApps,
                        folders = folders,
                        extras = extras,
                        mediaState = mediaState,
                        torchOn = torchOn,
                        usageItems = usageSummary,
                        calendarEvents = calendarEvents,
                        lockedPackages = lockedSet,
                        insight = insight,
                        aiLoading = aiLoading,
                        aiError = aiError,
                        notifications = notifications,
                        liveTimers = liveTimers,
                        weatherState = weatherState,
                        deviceStatus = deviceStatus,
                        statusBanner = banner,
                        vaultDisguised = vault.disguiseIcon,
                        onDismissBanner = vm::clearBanner,
                        onRefreshWeather = { vm.refreshWeather(force = true) },
                        onGesture = vm::handleGesture,
                        onOpenDrawer = { vm.openOverlay(ActiveOverlay.DRAWER) },
                        onOpenSearch = { vm.openOverlay(ActiveOverlay.SEARCH) },
                        onOpenVault = { vm.openOverlay(ActiveOverlay.VAULT) },
                        onOpenSettings = {
                            settingsInitialTab = 0
                            vm.openOverlay(ActiveOverlay.SETTINGS)
                        },
                        onRefreshAi = vm::triggerGeminiOrganization,
                        onLocalSort = vm::runLocalSmartSort,
                        onSelectFocusProfile = vm::setFocusProfile,
                        onToggleTorch = vm::toggleTorch,
                        onOpenCamera = vm::openCamera,
                        onGrantUsageAccess = vm::openUsageSettings,
                        onRefreshCalendar = vm::refreshUsageAndCalendar,
                        onAddCountdown = vm::addCountdown,
                        onDeleteCountdown = vm::deleteCountdown,
                        onMediaPlayPause = vm::mediaPlayPause,
                        onMediaPrev = vm::mediaSkipPrev,
                        onMediaNext = vm::mediaSkipNext,
                        onAddNote = vm::addQuickNote,
                        onToggleNote = vm::toggleQuickNote,
                        onDeleteNote = vm::deleteQuickNote,
                        onWidgetAdded = vm::addNativeWidgetId,
                        onWidgetRemoved = vm::removeNativeWidgetId,
                        onSetWidgetHeight = vm::setNativeWidgetHeight,
                        onToggleWidgetHome = vm::toggleWidgetOnHome,
                        onMoveHomeBlock = vm::moveHomeBlock,
                        onResizeHomeBlock = vm::resizeHomeBlock,
                        onCycleClockAlignment = vm::cycleClockAlignment,
                        onMoveOrSwapHomeSlot = vm::moveOrSwapHomeSlot,
                        onPlaceAppInHomeSlot = vm::placeAppInHomeSlot,
                        onClearHomeSlot = { p, s, pages ->
                            vm.clearHomeSlot(p, s, pages, vitroStrings.removedFromHomeMsg)
                        },
                        onAdjustHomePageCount = vm::adjustHomePageCount,
                        onToggleHomeLayoutLocked = vm::toggleHomeLayoutLocked,
                        onResetHomeLayout = vm::resetHomeLayout,
                        externalMovePackage = pendingFreeMovePkg,
                        onClearExternalMovePackage = { pendingFreeMovePkg = null },
                        onOpenFolder = { activeFolder = it },
                        onToggleBatterySaver = {
                            vm.updateSettings(settings.copy(batterySaverGlass = !settings.batterySaverGlass))
                        },
                        onGrantNotifications = vm::openNotificationSettings,
                        onDismissNotification = vm::dismissNotification,
                        onClearAllNotifications = vm::clearAllNotifications,
                        onLaunchApp = safeLaunchApp,
                        onAppLongClick = { contextMenuApp = it }
                    )

                    ActiveOverlay.DRAWER -> AppDrawerOverlay(
                        settings = settings,
                        visibleApps = visibleApps,
                        folders = folders,
                        lockedPackages = lockedSet,
                        aiLoading = aiLoading,
                        aiError = aiError,
                        onClose = vm::closeOverlay,
                        onOpenSearch = { vm.openOverlay(ActiveOverlay.SEARCH) },
                        onOpenSettings = {
                            settingsInitialTab = 0
                            vm.openOverlay(ActiveOverlay.SETTINGS)
                        },
                        onOrganizeAi = vm::triggerGeminiOrganization,
                        onLocalSort = vm::runLocalSmartSort,
                        onCreateFolder = vm::createManualFolder,
                        onOpenFolder = { activeFolder = it },
                        onDeleteFolder = vm::deleteFolder,
                        onLaunchApp = safeLaunchApp,
                        onAppLongClick = { contextMenuApp = it },
                        onOpenAiKeySettings = {
                            settingsInitialTab = 3
                            vm.openOverlay(ActiveOverlay.SETTINGS)
                        }
                    )

                    ActiveOverlay.SEARCH -> GlobalSearchOverlay(
                        visibleApps = visibleApps,
                        notifications = notifications,
                        secretVaultCode = extras.secretVaultCode,
                        iconStyle = IconStyle.fromRaw(settings.activeIconStyle),
                        searchAiLoading = searchAiLoading,
                        searchAiAnswer = searchAiAnswer,
                        searchAiError = searchAiError,
                        onAskGemini = vm::askGeminiSearch,
                        onClearGemini = vm::clearSearchAi,
                        onClose = vm::closeOverlay,
                        onLaunchApp = safeLaunchApp,
                        onWebSearch = vm::openWebSearch,
                        onOpenSettings = {
                            settingsInitialTab = 0
                            vm.openOverlay(ActiveOverlay.SETTINGS)
                        },
                        onOpenVault = { vm.openOverlay(ActiveOverlay.VAULT) },
                        onSecretVaultUnlock = vm::trySecretVaultUnlock
                    )

                    ActiveOverlay.VAULT -> PrivateVaultScreen(
                        allApps = allApps,
                        vaultConfig = vault,
                        biometricLabel = deviceStatus.biometricCapabilityLabel,
                        unlocked = vaultUnlocked,
                        iconStyle = IconStyle.fromRaw(settings.activeIconStyle),
                        secretVaultCode = extras.secretVaultCode,
                        failedAttempts = extras.failedVaultAttempts,
                        onUnlockSuccess = vm::unlockVaultAndOpen,
                        onLockNow = vm::lockVaultNow,
                        onClose = vm::closeOverlay,
                        onToggleHidden = vm::toggleHiddenApp,
                        onToggleLocked = vm::toggleLockedApp,
                        onUpdateVaultConfig = vm::updateVaultConfig,
                        onSetSecretCode = vm::setSecretVaultCode,
                        onVerifySecretCode = vm::trySecretVaultUnlock,
                        onLaunchApp = { vm.launchApp(it.packageName) }
                    )

                    ActiveOverlay.SETTINGS -> SettingsSheet(
                        settings = settings,
                        todayTheme = todayTheme,
                        dailyThemes = dailyThemes,
                        gestures = gestures,
                        iconPacks = iconPacks,
                        previewApps = visibleApps.sortedByDescending { it.habitScore }.take(4),
                        deviceStatus = deviceStatus,
                        userEmail = userEmail,
                        useDynamicPalette = extras.useDynamicWallpaperPalette,
                        dynamicAccentHex = extras.dynamicAccentHex,
                        oneHandMode = extras.oneHandMode,
                        showGlassPill = extras.showGlassPill,
                        hapticsEnabled = extras.hapticsEnabled,
                        autoDriveBluetooth = extras.autoDriveBluetooth,
                        homePageTitle = extras.pageTitles[0].orEmpty(),
                        onToggleOneHandMode = vm::setOneHandMode,
                        onToggleShowGlassPill = vm::setShowGlassPill,
                        onToggleHaptics = vm::setHapticsEnabled,
                        onToggleAutoDriveBluetooth = vm::setAutoDriveBluetooth,
                        onChangeHomePageTitle = { vm.setPageTitle(0, it) },
                        aiPersonalizing = aiPersonalizing,
                        aiPersonalizationProposal = aiPersonalizationProposal,
                        aiPersonalizationError = aiPersonalizationError,
                        onRequestAiPersonalization = vm::requestAiPersonalization,
                        onBuildLocalPreset = vm::buildLocalPersonalizationPreset,
                        onApplyPersonalization = vm::applyPersonalization,
                        onDismissPersonalization = vm::dismissPersonalizationProposal,
                        onClose = {
                            settingsInitialTab = 0
                            vm.closeOverlay()
                        },
                        onUpdateSettings = vm::updateSettings,
                        onUpdateDailyTheme = vm::updateDailyTheme,
                        onUpdateGesture = vm::updateGesture,
                        onPickWallpaper = vm::pickAndApplyWallpaper,
                        wallpaperPlaylistUris = extras.wallpaperPlaylistUris,
                        wallpaperRotationIntervalHours = extras.wallpaperRotationIntervalHours,
                        autoThemeFromWallpaper = extras.autoThemeFromWallpaper,
                        onAddWallpapersToPlaylist = vm::addWallpapersToPlaylist,
                        onRemoveWallpaperFromPlaylist = vm::removeWallpaperFromPlaylist,
                        onSelectPlaylistWallpaper = vm::selectPlaylistWallpaperNow,
                        onRotateNextWallpaper = { vm.rotateNextWallpaper(force = true) },
                        onChangeWallpaperRotationHours = vm::setWallpaperRotationIntervalHours,
                        onToggleAutoThemeFromWallpaper = vm::setAutoThemeFromWallpaper,
                        onApplyVisualPreset = vm::applyVisualPreset,
                        onToggleDynamicPalette = vm::setDynamicPaletteEnabled,
                        onExportBackup = vm::exportBackup,
                        onImportBackup = vm::importBackup,
                        onBackupNow = vm::backupNow,
                        onOpenDefaultLauncher = vm::openDefaultLauncherSettings,
                        onOpenNotificationAccess = vm::openNotificationSettings,
                        onOpenUsageAccess = vm::openUsageSettings,
                        onRefreshDeviceStatus = vm::refreshLiveTelemetry,
                        onResetDefaults = vm::resetAllToDefaults,
                        onSignOut = {
                            signOutGoogle(CredentialManager.create(context), scope)
                        },
                        initialTab = settingsInitialTab,
                        personalGeminiApiKey = extras.personalGeminiApiKey,
                        keyVerificationLoading = keyVerificationLoading,
                        keyVerificationMessage = keyVerificationMessage,
                        onSavePersonalGeminiKey = vm::setPersonalGeminiApiKey,
                        onVerifyPersonalGeminiKey = vm::verifyAndSavePersonalGeminiApiKey,
                        wallpaperDimAlpha = extras.wallpaperDimAlpha,
                        onChangeWallpaperDimAlpha = vm::setWallpaperDimAlpha,
                        appLanguage = extras.appLanguage,
                        autoEcoOnBatterySaver = extras.autoEcoOnBatterySaver,
                        autoEcoTriggered = autoEcoTriggered,
                        onSelectLanguage = vm::setAppLanguage,
                        onToggleAutoEcoOnBatterySaver = vm::setAutoEcoOnBatterySaver,
                        onOpenOnboarding = { showOnboardingReplay = true }
                    )
                }
            }

            contextMenuApp?.let { app ->
                val appsByPkg = remember(visibleApps) { visibleApps.associateBy { it.packageName } }
                val homeAppsForMenu = remember(settings.pinnedPackages, visibleApps) {
                    val pinned = settings.pinnedPackages.mapNotNull { appsByPkg[it] }
                    if (pinned.isNotEmpty()) pinned else visibleApps.sortedByDescending { it.habitScore }.take(24)
                }
                val menuSlotPages = remember(extras.homeGridSlots, extras.homePageCount, homeAppsForMenu, appsByPkg, settings.gridColumns) {
                    com.example.ui.screens.computeHomeSlotPages(
                        savedSlots = extras.homeGridSlots,
                        homePageCount = extras.homePageCount,
                        allHomeApps = homeAppsForMenu,
                        appsByPackage = appsByPkg,
                        cols = settings.gridColumns.toInt().coerceIn(3, 6)
                    )
                }
                val currentHomePage = remember(app.packageName, menuSlotPages) {
                    val idx = menuSlotPages.indexOfFirst { app.packageName in it }
                    if (idx >= 0) idx else null
                }
                AppContextMenuSheet(
                    app = app,
                    iconStyle = IconStyle.fromRaw(settings.activeIconStyle),
                    pinnedHome = currentHomePage != null,
                    currentHomePage = currentHomePage,
                    homePageCount = menuSlotPages.size,
                    inDock = app.packageName in settings.dockPackages,
                    hidden = app.packageName in hiddenSet,
                    locked = app.packageName in lockedSet,
                    isDefaultLauncher = deviceStatus.isDefaultLauncher,
                    customLabel = extras.customAppLabels[app.packageName].orEmpty(),
                    onRenameApp = { vm.setCustomAppLabel(app.packageName, it) },
                    onDismiss = { contextMenuApp = null },
                    onTogglePinHome = {
                        if (currentHomePage != null) {
                            vm.removeAppFromHome(app.packageName, menuSlotPages, vitroStrings.removedFromHomeMsg)
                        } else {
                            vm.addAppToHome(app.packageName, menuSlotPages, vitroStrings.pinnedToHomeMsg)
                        }
                    },
                    onMoveToHomePage = { targetPage ->
                        vm.moveAppToHomePage(app.packageName, targetPage, menuSlotPages, vitroStrings.movedToPagePrefix)
                    },
                    onToggleDock = { vm.toggleDock(app.packageName) },
                    onToggleHidden = { vm.toggleHiddenApp(app.packageName) },
                    onToggleLocked = { vm.toggleLockedApp(app.packageName) },
                    onMoveHomeLeft = { vm.moveHomeAppOrder(app.packageName, -1, menuSlotPages) },
                    onMoveHomeRight = { vm.moveHomeAppOrder(app.packageName, +1, menuSlotPages) },
                    onStartFreeMove = {
                        pendingFreeMovePkg = app.packageName
                        activeFolder = null
                        vm.closeOverlay()
                    },
                    onOpenInfo = { vm.openAppInfo(app.packageName) },
                    onUninstall = { vm.uninstallApp(app.packageName) }
                )
            }

            activeFolder?.let { folder ->
                val latestFolder = folders.firstOrNull { it.id == folder.id } ?: folder
                FolderDetailSheet(
                    folder = latestFolder,
                    allApps = visibleApps,
                    iconStyle = IconStyle.fromRaw(settings.activeIconStyle),
                    pinnedOnHome = latestFolder.id in extras.pinnedFolderIds,
                    lockedPackages = lockedSet,
                    accentHex = extras.folderAccentHexes[latestFolder.id].orEmpty(),
                    onChangeAccentColor = { hex -> vm.setFolderAccentHex(latestFolder.id, hex) },
                    onDismiss = { activeFolder = null },
                    onLaunchApp = safeLaunchApp,
                    onAppLongClick = { contextMenuApp = it },
                    onSaveFolder = { name, pkgs -> vm.updateFolder(latestFolder.id, name, pkgs) },
                    onTogglePinHome = { vm.togglePinFolderToHome(latestFolder.id) },
                    onDeleteFolder = { vm.deleteFolder(latestFolder.id) }
                )
            }

            if (!extras.onboardingCompleted || showOnboardingReplay) {
                OnboardingSheet(
                    appLanguage = extras.appLanguage,
                    deviceStatus = deviceStatus,
                    onSelectLanguage = vm::setAppLanguage,
                    onApplyVisualPreset = vm::applyVisualPreset,
                    onOpenNotificationAccess = vm::openNotificationSettings,
                    onOpenUsageAccess = vm::openUsageSettings,
                    onOpenDefaultLauncherFallback = vm::openDefaultLauncherSettings,
                    onComplete = {
                        showOnboardingReplay = false
                        vm.completeOnboarding()
                    }
                )
            }
        }
        }
    }
}
