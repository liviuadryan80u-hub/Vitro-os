package com.example

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.GeminiAiService
import com.example.data.IconStyle
import com.example.data.LocalUsageStore
import com.example.data.ThemeMode
import com.example.data.VitroCloudRepository
import com.example.data.configureAppCheck
import com.example.launcher.AppDiscoveryManager
import com.example.launcher.BiometricAuthHelper
import com.example.launcher.InstalledApp
import com.example.launcher.signOutGoogle
import com.example.ui.components.AppContextMenuSheet
import com.example.ui.screens.AppDrawerOverlay
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.GlobalSearchOverlay
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PrivateVaultScreen
import com.example.ui.screens.SettingsSheet
import com.example.ui.theme.LiquidGlassBackdrop
import com.example.ui.theme.VitroOSTheme
import com.example.ui.theme.parseHexColor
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

        setContent {
            VitroOSAppRoot()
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
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val settingsState by vm.settingsState.collectAsStateWithLifecycle()
    val dailyThemesState by vm.dailyThemesState.collectAsStateWithLifecycle()
    val gesturesState by vm.gesturesState.collectAsStateWithLifecycle()
    val foldersState by vm.foldersState.collectAsStateWithLifecycle()
    val vaultState by vm.vaultState.collectAsStateWithLifecycle()
    val insightState by vm.smartInsightState.collectAsStateWithLifecycle()
    val allApps by vm.enrichedApps.collectAsStateWithLifecycle()
    val iconPacks by vm.iconPacks.collectAsStateWithLifecycle()
    val deviceStatus by vm.deviceStatus.collectAsStateWithLifecycle()
    val notifications by vm.liveNotifications.collectAsStateWithLifecycle()
    val overlay by vm.activeOverlay.collectAsStateWithLifecycle()
    val vaultUnlocked by vm.vaultUnlocked.collectAsStateWithLifecycle()
    val banner by vm.statusBanner.collectAsStateWithLifecycle()
    val aiLoading by vm.aiLoading.collectAsStateWithLifecycle()
    val aiError by vm.aiError.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        vm.refreshSystemState()
    }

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
    val accentColor = remember(settings.autoDailyTheme, todayTheme.accentHex, darkTheme) {
        if (settings.autoDailyTheme) parseHexColor(todayTheme.accentHex)
        else parseHexColor(if (darkTheme) "#38BDF8" else "#2563EB")
    }

    val hiddenSet = remember(vault.hiddenPackages) { vault.hiddenPackages.toSet() }
    val lockedSet = remember(vault.lockedPackages) { vault.lockedPackages.toSet() }
    val visibleApps = remember(allApps, hiddenSet) { allApps.filter { it.packageName !in hiddenSet } }

    var contextMenuApp by remember { mutableStateOf<InstalledApp?>(null) }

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

    VitroOSTheme(
        darkTheme = darkTheme,
        accentColor = accentColor,
        glassOpacity = todayTheme.glassOpacity.toFloat(),
        blurIntensity = todayTheme.blurIntensity.toInt(),
        batterySaverGlass = settings.batterySaverGlass,
        backdropPreset = if (settings.customWallpaperUri.isNotBlank()) "CUSTOM" else todayTheme.backdropPreset,
        customWallpaperUri = settings.customWallpaperUri
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            LiquidGlassBackdrop()

            AnimatedContent(
                targetState = overlay,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "vitro_overlay_switch"
            ) { currentOverlay ->
                when (currentOverlay) {
                    ActiveOverlay.NONE -> HomeScreen(
                        settings = settings,
                        todayTheme = todayTheme,
                        visibleApps = visibleApps,
                        lockedPackages = lockedSet,
                        insight = insight,
                        aiLoading = aiLoading,
                        aiError = aiError,
                        notifications = notifications,
                        deviceStatus = deviceStatus,
                        statusBanner = banner,
                        vaultDisguised = vault.disguiseIcon,
                        onDismissBanner = vm::clearBanner,
                        onGesture = vm::handleGesture,
                        onOpenDrawer = { vm.openOverlay(ActiveOverlay.DRAWER) },
                        onOpenSearch = { vm.openOverlay(ActiveOverlay.SEARCH) },
                        onOpenVault = { vm.openOverlay(ActiveOverlay.VAULT) },
                        onOpenSettings = { vm.openOverlay(ActiveOverlay.SETTINGS) },
                        onRefreshAi = vm::triggerGeminiOrganization,
                        onToggleBatterySaver = {
                            vm.updateSettings(settings.copy(batterySaverGlass = !settings.batterySaverGlass))
                        },
                        onGrantNotifications = vm::openNotificationSettings,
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
                        onOrganizeAi = vm::triggerGeminiOrganization,
                        onDeleteFolder = vm::deleteFolder,
                        onLaunchApp = safeLaunchApp,
                        onAppLongClick = { contextMenuApp = it }
                    )

                    ActiveOverlay.SEARCH -> GlobalSearchOverlay(
                        visibleApps = visibleApps,
                        iconStyle = IconStyle.fromRaw(settings.activeIconStyle),
                        onClose = vm::closeOverlay,
                        onLaunchApp = safeLaunchApp,
                        onWebSearch = vm::openWebSearch,
                        onOpenSettings = { vm.openOverlay(ActiveOverlay.SETTINGS) },
                        onOpenVault = { vm.openOverlay(ActiveOverlay.VAULT) }
                    )

                    ActiveOverlay.VAULT -> PrivateVaultScreen(
                        allApps = allApps,
                        vaultConfig = vault,
                        biometricLabel = deviceStatus.biometricCapabilityLabel,
                        unlocked = vaultUnlocked,
                        iconStyle = IconStyle.fromRaw(settings.activeIconStyle),
                        onUnlockSuccess = vm::unlockVaultAndOpen,
                        onLockNow = vm::lockVaultNow,
                        onClose = vm::closeOverlay,
                        onToggleHidden = vm::toggleHiddenApp,
                        onToggleLocked = vm::toggleLockedApp,
                        onUpdateVaultConfig = vm::updateVaultConfig,
                        onLaunchApp = { vm.launchApp(it.packageName) }
                    )

                    ActiveOverlay.SETTINGS -> SettingsSheet(
                        settings = settings,
                        dailyThemes = dailyThemes,
                        gestures = gestures,
                        iconPacks = iconPacks,
                        deviceStatus = deviceStatus,
                        userEmail = userEmail,
                        onClose = vm::closeOverlay,
                        onUpdateSettings = vm::updateSettings,
                        onUpdateDailyTheme = vm::updateDailyTheme,
                        onUpdateGesture = vm::updateGesture,
                        onBackupNow = vm::backupNow,
                        onOpenDefaultLauncher = vm::openDefaultLauncherSettings,
                        onOpenNotificationAccess = vm::openNotificationSettings,
                        onOpenUsageAccess = vm::openUsageSettings,
                        onSignOut = {
                            signOutGoogle(credentialManager, scope)
                        }
                    )
                }
            }

            contextMenuApp?.let { app ->
                AppContextMenuSheet(
                    app = app,
                    iconStyle = IconStyle.fromRaw(settings.activeIconStyle),
                    pinnedHome = app.packageName in settings.pinnedPackages,
                    inDock = app.packageName in settings.dockPackages,
                    hidden = app.packageName in hiddenSet,
                    locked = app.packageName in lockedSet,
                    onDismiss = { contextMenuApp = null },
                    onTogglePinHome = { vm.togglePinHome(app.packageName) },
                    onToggleDock = { vm.toggleDock(app.packageName) },
                    onToggleHidden = { vm.toggleHiddenApp(app.packageName) },
                    onToggleLocked = { vm.toggleLockedApp(app.packageName) },
                    onOpenInfo = { vm.openAppInfo(app.packageName) },
                    onUninstall = { vm.uninstallApp(app.packageName) }
                )
            }
        }
    }
}
