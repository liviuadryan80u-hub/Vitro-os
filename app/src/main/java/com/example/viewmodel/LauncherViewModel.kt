package com.example.viewmodel

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiPersonalizationResult
import com.example.data.AppFolder
import com.example.data.DailyThemeConfig
import com.example.data.FolderSource
import com.example.data.GeminiAiService
import com.example.data.GestureAction
import com.example.data.GestureMapping
import com.example.data.GestureTrigger
import com.example.data.IconStyle
import com.example.data.LauncherSettings
import com.example.data.LocalUsageStore
import com.example.data.LocalVitroExtrasStore
import com.example.data.SmartInsight
import com.example.data.ThemeMode
import com.example.data.VaultConfig
import com.example.data.VitroCloudRepository
import com.example.data.VitroDefaults
import com.example.launcher.AppDiscoveryManager
import com.example.launcher.BackupManager
import com.example.launcher.BiometricAuthHelper
import com.example.launcher.BluetoothDriveDetector
import com.example.launcher.CalendarEventItem
import com.example.launcher.CalendarReader
import com.example.launcher.DeviceStatus
import com.example.launcher.DynamicPaletteExtractor
import com.example.launcher.FlashlightHelper
import com.example.launcher.FocusProfile
import com.example.launcher.FreeHomeItem
import com.example.launcher.HapticHelper
import com.example.launcher.IconPackInfo
import com.example.launcher.InstalledApp
import com.example.launcher.LiveNotificationItem
import com.example.launcher.LiveTimerItem
import com.example.launcher.LocalSmartOrganizer
import com.example.launcher.MediaControllerHelper
import com.example.launcher.MediaTrackState
import com.example.launcher.NotificationHub
import com.example.launcher.UsageSummaryItem
import com.example.launcher.UsageSummaryReader
import com.example.launcher.VitroExtrasState
import com.example.launcher.WeatherService
import com.example.launcher.WeatherState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

enum class ActiveOverlay {
    NONE,
    DRAWER,
    SEARCH,
    VAULT,
    SETTINGS
}

class LauncherViewModel(
    private val appContext: Context,
    private val cloudRepo: VitroCloudRepository,
    private val localUsage: LocalUsageStore,
    private val appManager: AppDiscoveryManager,
    private val aiService: GeminiAiService,
    private val extrasStore: LocalVitroExtrasStore = LocalVitroExtrasStore(appContext),
    private val mediaHelper: MediaControllerHelper = MediaControllerHelper(appContext),
    private val weatherService: WeatherService = WeatherService(appContext)
) : ViewModel() {

    private fun <T> safeCloudState(
        source: kotlinx.coroutines.flow.Flow<T>,
        fallbackMessage: String
    ): StateFlow<UiState<T>> = source
        .map<T, UiState<T>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            emit(UiState.Error(root.message ?: fallbackMessage))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), UiState.Loading)

    val settingsState: StateFlow<UiState<LauncherSettings?>> =
        safeCloudState(cloudRepo.observeSettings(), "Nu s-au putut încărca setările.")

    val dailyThemesState: StateFlow<UiState<List<DailyThemeConfig>>> =
        safeCloudState(cloudRepo.observeDailyThemes(), "Nu s-au putut încărca temele zilnice.")

    val gesturesState: StateFlow<UiState<List<GestureMapping>>> =
        safeCloudState(cloudRepo.observeGestures(), "Nu s-au putut încărca gesturile.")

    val foldersState: StateFlow<UiState<List<AppFolder>>> =
        safeCloudState(cloudRepo.observeFolders(), "Nu s-au putut încărca folderele.")

    val vaultState: StateFlow<UiState<VaultConfig?>> =
        safeCloudState(cloudRepo.observeVaultConfig(), "Nu s-a putut încărca seiful.")

    val smartInsightState: StateFlow<UiState<SmartInsight?>> =
        safeCloudState(cloudRepo.observeSmartInsight(), "Nu s-au putut încărca recomandările AI.")

    private val _rawApps = MutableStateFlow<List<InstalledApp>>(emptyList())
    private val _iconPacks = MutableStateFlow<List<IconPackInfo>>(emptyList())
    val iconPacks: StateFlow<List<IconPackInfo>> = _iconPacks.asStateFlow()

    private val _deviceStatus = MutableStateFlow(DeviceStatus())
    val deviceStatus: StateFlow<DeviceStatus> = _deviceStatus.asStateFlow()

    private val _activeOverlay = MutableStateFlow(ActiveOverlay.NONE)
    val activeOverlay: StateFlow<ActiveOverlay> = _activeOverlay.asStateFlow()

    private val _vaultUnlocked = MutableStateFlow(false)
    val vaultUnlocked: StateFlow<Boolean> = _vaultUnlocked.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _aiLoading = MutableStateFlow(false)
    val aiLoading: StateFlow<Boolean> = _aiLoading.asStateFlow()

    private val _aiError = MutableStateFlow<String?>(null)
    val aiError: StateFlow<String?> = _aiError.asStateFlow()

    private val _mediaState = MutableStateFlow(MediaTrackState())
    val mediaState: StateFlow<MediaTrackState> = _mediaState.asStateFlow()

    private val _torchOn = MutableStateFlow(FlashlightHelper.isTorchOn())
    val torchOn: StateFlow<Boolean> = _torchOn.asStateFlow()

    private val _usageSummary = MutableStateFlow<List<UsageSummaryItem>>(emptyList())
    val usageSummary: StateFlow<List<UsageSummaryItem>> = _usageSummary.asStateFlow()

    private val _calendarEvents = MutableStateFlow<List<CalendarEventItem>>(emptyList())
    val calendarEvents: StateFlow<List<CalendarEventItem>> = _calendarEvents.asStateFlow()

    private val _weatherState = MutableStateFlow(WeatherState(hasPermission = weatherService.hasLocationPermission()))
    val weatherState: StateFlow<WeatherState> = _weatherState.asStateFlow()

    private val _aiPersonalizing = MutableStateFlow(false)
    val aiPersonalizing: StateFlow<Boolean> = _aiPersonalizing.asStateFlow()

    private val _aiPersonalizationProposal = MutableStateFlow<AiPersonalizationResult?>(null)
    val aiPersonalizationProposal: StateFlow<AiPersonalizationResult?> = _aiPersonalizationProposal.asStateFlow()

    private val _aiPersonalizationError = MutableStateFlow<String?>(null)
    val aiPersonalizationError: StateFlow<String?> = _aiPersonalizationError.asStateFlow()

    private val _keyVerificationLoading = MutableStateFlow(false)
    val keyVerificationLoading: StateFlow<Boolean> = _keyVerificationLoading.asStateFlow()

    private val _keyVerificationMessage = MutableStateFlow<Pair<Boolean, String>?>(null)
    val keyVerificationMessage: StateFlow<Pair<Boolean, String>?> = _keyVerificationMessage.asStateFlow()

    private val _searchAiLoading = MutableStateFlow(false)
    val searchAiLoading: StateFlow<Boolean> = _searchAiLoading.asStateFlow()

    private val _searchAiAnswer = MutableStateFlow<String?>(null)
    val searchAiAnswer: StateFlow<String?> = _searchAiAnswer.asStateFlow()

    private val _searchAiError = MutableStateFlow<String?>(null)
    val searchAiError: StateFlow<String?> = _searchAiError.asStateFlow()

    val extrasState: StateFlow<VitroExtrasState> = extrasStore.extrasFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), VitroExtrasState())

    private var loadedIconPack: String = ""
    private var hasInitialLoadStarted: Boolean = false
    private var refreshJob: Job? = null
    private var autoLockJob: Job? = null
    private var telemetryReceiverRegistered: Boolean = false

    private val telemetryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_BATTERY_CHANGED -> {
                    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
                    val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                    val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                        status == BatteryManager.BATTERY_STATUS_FULL
                    val pct = if (level >= 0 && scale > 0) (level * 100 / scale).coerceIn(0, 100)
                    else _deviceStatus.value.batteryPercent
                    _deviceStatus.value = _deviceStatus.value.copy(
                        batteryPercent = pct,
                        charging = charging
                    )
                }
                Intent.ACTION_POWER_CONNECTED,
                Intent.ACTION_POWER_DISCONNECTED,
                Intent.ACTION_TIME_TICK -> {
                    refreshLiveTelemetry()
                }
            }
        }
    }

    val liveNotifications: StateFlow<List<LiveNotificationItem>> = NotificationHub.notifications
    val liveTimers: StateFlow<List<LiveTimerItem>> = NotificationHub.liveTimers

    private val customLabelsFlow = extrasState
        .map { it.customAppLabels }
        .distinctUntilChanged()

    val enrichedApps: StateFlow<List<InstalledApp>> = combine(
        _rawApps,
        localUsage.statsFlow,
        NotificationHub.badgeCounts,
        customLabelsFlow
    ) { apps, stats, badges, customLabels ->
        val usageMap = appManager.getSystemUsageMsMap()
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        apps.map { app ->
            val displayLabel = customLabels[app.packageName]?.takeIf { it.isNotBlank() } ?: app.label
            app.copy(
                label = displayLabel,
                habitScore = localUsage.computeHabitScore(stats[app.packageName], usageMap[app.packageName] ?: 0L, hour),
                notificationCount = badges[app.packageName] ?: 0
            )
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    init {
        registerTelemetryReceiver()
        refreshSystemState()
        viewModelScope.launch {
            settingsState.collect { state ->
                if (state is UiState.Success) {
                    val packPkg = state.data?.iconPackPackage.orEmpty()
                    if (hasInitialLoadStarted && packPkg != loadedIconPack) {
                        loadedIconPack = packPkg
                        _rawApps.value = appManager.loadInstalledApps(packPkg)
                    }
                    val wpUri = state.data?.customWallpaperUri.orEmpty()
                    if (wpUri.isNotBlank()) {
                        val isDark = DynamicPaletteExtractor.detectLocalWallpaperIsDark(wpUri)
                        if (isDark != extrasState.value.customWallpaperIsDark) {
                            extrasStore.setCustomWallpaperIsDark(isDark)
                        }
                    }
                }
            }
        }
        viewModelScope.launch {
            while (true) {
                delay(60_000L)
                checkWallpaperRotationIfDue()
            }
        }
    }

    private fun registerTelemetryReceiver() {
        if (telemetryReceiverRegistered) return
        try {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_BATTERY_CHANGED)
                addAction(Intent.ACTION_POWER_CONNECTED)
                addAction(Intent.ACTION_POWER_DISCONNECTED)
                addAction(Intent.ACTION_TIME_TICK)
            }
            ContextCompat.registerReceiver(
                appContext,
                telemetryReceiver,
                filter,
                ContextCompat.RECEIVER_EXPORTED
            )
            telemetryReceiverRegistered = true
        } catch (_: Exception) {
        }
    }

    fun refreshLiveTelemetry() {
        viewModelScope.launch {
            _deviceStatus.value = appManager.readDeviceStatus(BiometricAuthHelper.capabilityLabel(appContext))
            refreshMediaState()
            if (_deviceStatus.value.hasNotificationAccess) {
                NotificationHub.requestRefresh(appContext)
            }
            checkWallpaperRotationIfDue()
            refreshWeather(force = false)
        }
    }

    fun refreshWeather(force: Boolean = false) {
        viewModelScope.launch {
            val hasPerm = weatherService.hasLocationPermission()
            if (!hasPerm) {
                _weatherState.value = WeatherState(hasPermission = false)
                return@launch
            }
            _weatherState.value = _weatherState.value.copy(hasPermission = true, loading = true)
            _weatherState.value = weatherService.fetchLiveWeather(force = force)
        }
    }

    fun dismissNotification(key: String) {
        NotificationHub.dismissNotification(key)
    }

    fun clearAllNotifications() {
        NotificationHub.clearAllNotifications()
    }

    fun refreshSystemState() {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            hasInitialLoadStarted = true
            _deviceStatus.value = appManager.readDeviceStatus(BiometricAuthHelper.capabilityLabel(appContext))
            _iconPacks.value = appManager.discoverIconPacks()
            val packPkg = (settingsState.value as? UiState.Success)?.data?.iconPackPackage.orEmpty()
            loadedIconPack = packPkg
            _rawApps.value = appManager.loadInstalledApps(packPkg)
            refreshMediaState()
            refreshUsageAndCalendar()
            refreshWeather(force = false)
        }
    }

    fun refreshInstalledAppsOnly() {
        viewModelScope.launch {
            val packPkg = (settingsState.value as? UiState.Success)?.data?.iconPackPackage.orEmpty()
            _rawApps.value = appManager.loadInstalledApps(packPkg)
        }
    }

    fun refreshMediaState() {
        _mediaState.value = mediaHelper.readCurrentState()
    }

    fun mediaPlayPause() {
        mediaHelper.togglePlayPause()
        viewModelScope.launch {
            delay(180L)
            refreshMediaState()
        }
    }

    fun mediaSkipPrev() {
        mediaHelper.skipPrevious()
        viewModelScope.launch {
            delay(180L)
            refreshMediaState()
        }
    }

    fun mediaSkipNext() {
        mediaHelper.skipNext()
        viewModelScope.launch {
            delay(180L)
            refreshMediaState()
        }
    }

    fun setFocusProfile(profile: FocusProfile) {
        HapticHelper.pulse(appContext, extrasState.value.hapticsEnabled, HapticHelper.Style.FOCUS)
        viewModelScope.launch {
            extrasStore.setFocusProfile(profile)
            _statusBanner.value = "Mod Focus: ${profile.labelRo}"
        }
    }

    fun toggleTorch() {
        HapticHelper.pulse(appContext, extrasState.value.hapticsEnabled, HapticHelper.Style.LIGHT)
        val newState = FlashlightHelper.toggle(appContext)
        _torchOn.value = newState
    }

    fun openCamera() {
        HapticHelper.pulse(appContext, extrasState.value.hapticsEnabled, HapticHelper.Style.LIGHT)
        FlashlightHelper.openCamera(appContext)
    }

    fun refreshUsageAndCalendar() {
        viewModelScope.launch {
            val appsSnapshot = _rawApps.value
            val (usage, events, drivingLikely) = withContext(Dispatchers.IO) {
                Triple(
                    UsageSummaryReader.readTodayTopApps(appContext, appsSnapshot),
                    CalendarReader.readUpcomingEvents(appContext),
                    BluetoothDriveDetector.isDrivingLikely(appContext)
                )
            }
            _usageSummary.value = usage
            _calendarEvents.value = events
            if (extrasState.value.autoDriveBluetooth && drivingLikely && extrasState.value.focusProfile != FocusProfile.DRIVE) {
                extrasStore.setFocusProfile(FocusProfile.DRIVE)
                _statusBanner.value = "Mod Condus activat automat (Bluetooth / Mașină)."
            }
        }
    }

    fun addCountdown(title: String, days: Int) {
        viewModelScope.launch { extrasStore.addCountdown(title, days) }
    }

    fun deleteCountdown(id: String) {
        viewModelScope.launch { extrasStore.deleteCountdown(id) }
    }

    fun setCustomAppLabel(packageName: String, label: String) {
        viewModelScope.launch {
            extrasStore.setCustomAppLabel(packageName, label)
            _statusBanner.value = if (label.isBlank()) "Numele aplicației a fost resetat." else "Aplicație redenumită în „${label.trim()}”."
        }
    }

    fun setFolderAccentHex(folderId: String, hex: String) {
        viewModelScope.launch { extrasStore.setFolderAccentHex(folderId, hex) }
    }

    fun setPageTitle(pageIndex: Int, title: String) {
        viewModelScope.launch { extrasStore.setPageTitle(pageIndex, title) }
    }

    fun resizeNativeWidget(widgetId: Int, deltaDp: Int) {
        viewModelScope.launch { extrasStore.resizeNativeWidget(widgetId, deltaDp) }
    }

    fun setNativeWidgetHeight(widgetId: Int, heightDp: Int) {
        viewModelScope.launch { extrasStore.setNativeWidgetHeight(widgetId, heightDp) }
    }

    fun saveFreeHomeItems(items: List<FreeHomeItem>) {
        viewModelScope.launch { extrasStore.setFreeHomeItems(items) }
    }

    fun toggleWidgetOnHome(widgetId: Int) {
        viewModelScope.launch {
            val currentHome = extrasState.value.nativeWidgetIdsOnHome
            val wasPinned = widgetId in currentHome
            if (!wasPinned && currentHome.size >= com.example.data.MAX_HOME_NATIVE_WIDGETS) {
                _statusBanner.value = "Poți fixa maximum ${com.example.data.MAX_HOME_NATIVE_WIDGETS} widgeturi pe ecranul Home."
                return@launch
            }
            extrasStore.toggleWidgetOnHome(widgetId)
            _statusBanner.value = if (wasPinned) "Widget scos de pe Home." else "Widget fixat pe Home!"
        }
    }

    fun setOneHandMode(enabled: Boolean) {
        viewModelScope.launch { extrasStore.setOneHandMode(enabled) }
    }

    fun setAppLanguage(code: String) {
        viewModelScope.launch { extrasStore.setAppLanguage(code) }
    }

    fun completeOnboarding() {
        viewModelScope.launch { extrasStore.setOnboardingCompleted(true) }
    }

    fun setAutoEcoOnBatterySaver(enabled: Boolean) {
        viewModelScope.launch { extrasStore.setAutoEcoOnBatterySaver(enabled) }
    }

    fun setShowGlassPill(enabled: Boolean) {
        viewModelScope.launch { extrasStore.setShowGlassPill(enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { extrasStore.setHapticsEnabled(enabled) }
        if (enabled) HapticHelper.pulse(appContext, true, HapticHelper.Style.LIGHT)
    }

    fun setAutoDriveBluetooth(enabled: Boolean) {
        viewModelScope.launch {
            extrasStore.setAutoDriveBluetooth(enabled)
            if (enabled) refreshUsageAndCalendar()
        }
    }

    fun addQuickNote(text: String) {
        viewModelScope.launch { extrasStore.addNote(text) }
    }

    fun toggleQuickNote(noteId: String) {
        viewModelScope.launch { extrasStore.toggleNote(noteId) }
    }

    fun deleteQuickNote(noteId: String) {
        viewModelScope.launch { extrasStore.deleteNote(noteId) }
    }

    fun togglePinFolderToHome(folderId: String) {
        viewModelScope.launch {
            extrasStore.togglePinnedFolder(folderId)
            val nowPinned = folderId !in extrasState.value.pinnedFolderIds
            _statusBanner.value = if (nowPinned) "Folder fixat pe ecranul principal." else "Folder scos de pe Home."
        }
    }

    fun addNativeWidgetId(widgetId: Int) {
        viewModelScope.launch { extrasStore.addNativeWidgetId(widgetId) }
    }

    fun removeNativeWidgetId(widgetId: Int) {
        viewModelScope.launch { extrasStore.removeNativeWidgetId(widgetId) }
    }

    fun setSecretVaultCode(code: String) {
        viewModelScope.launch {
            extrasStore.setSecretVaultCode(code)
            _statusBanner.value = if (code.isBlank()) "Codul secret a fost eliminat." else "Codul secret al Seifului a fost salvat."
        }
    }

    fun trySecretVaultUnlock(enteredCode: String): Boolean {
        val saved = extrasState.value.secretVaultCode
        if (saved.isBlank()) return false
        return if (enteredCode.trim() == saved) {
            viewModelScope.launch { extrasStore.resetFailedVaultAttempts() }
            unlockVaultAndOpen()
            true
        } else {
            viewModelScope.launch { extrasStore.incrementFailedVaultAttempts() }
            false
        }
    }

    private suspend fun applyLocalWallpaper(localUri: String, showBanner: Boolean) {
        val analysis = DynamicPaletteExtractor.analyzeLocalWallpaper(localUri)
        val hex = DynamicPaletteExtractor.extractAccentForLocalUri(appContext, localUri)
        val current = effectiveSettings()
        val autoMode = extrasState.value.autoThemeFromWallpaper
        val nextThemeMode = if (autoMode) {
            if (analysis.isDark) ThemeMode.NIGHT.name else ThemeMode.DAY.name
        } else {
            current.themeMode
        }
        updateSettings(
            current.copy(
                customWallpaperUri = localUri,
                themeMode = nextThemeMode
            )
        )
        extrasStore.setDynamicPalette(extrasState.value.useDynamicWallpaperPalette, hex)
        extrasStore.setCustomWallpaperIsDark(analysis.isDark)
        extrasStore.setWallpaperDimAlpha(analysis.recommendedDimAlpha)
        extrasStore.setWallpaperLastChangedMs(System.currentTimeMillis())
        if (showBanner) {
            val modeLabel = if (autoMode) {
                if (analysis.isDark) "Mod Noapte" else "Mod Zi"
            } else {
                if (analysis.isDark) "fundal închis" else "fundal luminos"
            }
            _statusBanner.value = "Fundal aplicat • $modeLabel ($hex)."
        }
    }

    fun pickAndApplyWallpaper(sourceUri: android.net.Uri) {
        viewModelScope.launch {
            val result = DynamicPaletteExtractor.copyWallpaperAndExtractHex(appContext, sourceUri)
            if (result != null) {
                val (localUri, _) = result
                val updatedList = (listOf(localUri) + extrasState.value.wallpaperPlaylistUris).distinct().take(24)
                extrasStore.setWallpaperPlaylistUris(updatedList)
                applyLocalWallpaper(localUri, showBanner = true)
            } else {
                _statusBanner.value = "Nu s-a putut încărca imaginea aleasă."
            }
        }
    }

    fun addWallpapersToPlaylist(sourceUris: List<android.net.Uri>) {
        if (sourceUris.isEmpty()) return
        viewModelScope.launch {
            val copied = DynamicPaletteExtractor.copyMultipleWallpapers(appContext, sourceUris)
            if (copied.isEmpty()) {
                _statusBanner.value = "Nu s-au putut încărca imaginile selectate."
                return@launch
            }
            val currentList = extrasState.value.wallpaperPlaylistUris
            val merged = (currentList + copied).distinct().take(24)
            extrasStore.setWallpaperPlaylistUris(merged)
            // Apply the first newly added wallpaper immediately so the user sees instant feedback + auto Day/Night
            applyLocalWallpaper(copied.first(), showBanner = false)
            _statusBanner.value = "${copied.size} fundaluri adăugate • schimbare automată la ${extrasState.value.wallpaperRotationIntervalHours}h."
        }
    }

    fun removeWallpaperFromPlaylist(uri: String) {
        viewModelScope.launch {
            val remaining = extrasState.value.wallpaperPlaylistUris.filterNot { it == uri }
            extrasStore.setWallpaperPlaylistUris(remaining)
            DynamicPaletteExtractor.deleteLocalWallpaperFile(uri)
            if (effectiveSettings().customWallpaperUri == uri) {
                val next = remaining.firstOrNull()
                if (next != null) {
                    applyLocalWallpaper(next, showBanner = false)
                } else {
                    updateSettings(effectiveSettings().copy(customWallpaperUri = ""))
                }
            }
        }
    }

    fun selectPlaylistWallpaperNow(uri: String) {
        viewModelScope.launch {
            applyLocalWallpaper(uri, showBanner = true)
        }
    }

    fun rotateNextWallpaper(force: Boolean = false) {
        val list = extrasState.value.wallpaperPlaylistUris
        if (list.size < 2) {
            if (force && list.size == 1) {
                selectPlaylistWallpaperNow(list.first())
            }
            return
        }
        val currentUri = effectiveSettings().customWallpaperUri
        val curIdx = list.indexOf(currentUri)
        val nextUri = list[(curIdx + 1) % list.size]
        viewModelScope.launch {
            applyLocalWallpaper(nextUri, showBanner = force)
        }
    }

    private fun checkWallpaperRotationIfDue() {
        val intervalHours = extrasState.value.wallpaperRotationIntervalHours
        val list = extrasState.value.wallpaperPlaylistUris
        if (intervalHours <= 0 || list.size < 2) return
        val lastMs = extrasState.value.wallpaperLastChangedMs
        val elapsedMs = System.currentTimeMillis() - lastMs
        val intervalMs = intervalHours * 3_600_000L
        if (lastMs == 0L || elapsedMs >= intervalMs) {
            rotateNextWallpaper(force = false)
        }
    }

    fun setWallpaperRotationIntervalHours(hours: Int) {
        val clean = hours.coerceIn(0, 24)
        viewModelScope.launch {
            extrasStore.setWallpaperRotationIntervalHours(clean)
            if (clean > 0 && extrasState.value.wallpaperLastChangedMs == 0L) {
                extrasStore.setWallpaperLastChangedMs(System.currentTimeMillis())
            }
            _statusBanner.value = if (clean == 0) {
                "Schimbarea automată a wallpaper-ului a fost oprită."
            } else {
                "Wallpaper-ul se schimbă automat la fiecare ${clean}h."
            }
        }
    }

    fun setAutoThemeFromWallpaper(enabled: Boolean) {
        viewModelScope.launch {
            extrasStore.setAutoThemeFromWallpaper(enabled)
            if (enabled) {
                val wpUri = effectiveSettings().customWallpaperUri
                if (wpUri.isNotBlank()) {
                    applyLocalWallpaper(wpUri, showBanner = true)
                }
            }
        }
    }

    fun applyVisualPreset(presetId: String) {
        val current = effectiveSettings()
        val today = todayTheme()
        HapticHelper.pulse(appContext, extrasState.value.hapticsEnabled, HapticHelper.Style.FOCUS)
        when (presetId) {
            "ULTRA_MINIMAL" -> {
                updateSettings(
                    current.copy(
                        themeMode = ThemeMode.ADAPTIVE.name,
                        activeIconStyle = IconStyle.FROSTED_MONO.name,
                        gridColumns = 4L,
                        iconScale = 0.94,
                        showHomeLabels = false,
                        showSmartWidgets = false,
                        showSearchBar = false,
                        batterySaverGlass = false
                    )
                )
                updateDailyTheme(
                    today.copy(
                        accentHex = "#60A5FA",
                        glassOpacity = 0.24,
                        blurIntensity = 12L
                    )
                )
                viewModelScope.launch {
                    extrasStore.setWallpaperDimAlpha(0.14f)
                    _statusBanner.value = "Preset aplicat: Ultra Minimal"
                }
            }
            "NEON_NIGHT" -> {
                updateSettings(
                    current.copy(
                        themeMode = ThemeMode.NIGHT.name,
                        activeIconStyle = IconStyle.MINIMAL_OUTLINE.name,
                        gridColumns = 4L,
                        iconScale = 1.02,
                        showHomeLabels = true,
                        showSmartWidgets = true,
                        showSearchBar = true,
                        batterySaverGlass = false
                    )
                )
                updateDailyTheme(
                    today.copy(
                        accentHex = "#22D3EE",
                        glassOpacity = 0.46,
                        blurIntensity = 22L,
                        backdropPreset = "OBSIDIAN_NIGHT"
                    )
                )
                viewModelScope.launch {
                    extrasStore.setWallpaperDimAlpha(0.28f)
                    _statusBanner.value = "Preset aplicat: Neon Night"
                }
            }
            else -> { // CRYSTAL_DAY
                updateSettings(
                    current.copy(
                        themeMode = ThemeMode.DAY.name,
                        activeIconStyle = IconStyle.LIQUID_GLASS.name,
                        gridColumns = 4L,
                        iconScale = 1.0,
                        showHomeLabels = true,
                        showSmartWidgets = true,
                        showSearchBar = true,
                        batterySaverGlass = false
                    )
                )
                updateDailyTheme(
                    today.copy(
                        accentHex = "#1D4ED8",
                        glassOpacity = 0.36,
                        blurIntensity = 16L,
                        backdropPreset = "AURORA_DAY"
                    )
                )
                viewModelScope.launch {
                    extrasStore.setWallpaperDimAlpha(0.12f)
                    _statusBanner.value = "Preset aplicat: Crystal Day"
                }
            }
        }
    }

    fun setDynamicPaletteEnabled(enabled: Boolean) {
        viewModelScope.launch {
            val existingHex = extrasState.value.dynamicAccentHex.ifBlank {
                DynamicPaletteExtractor.extractSystemWallpaperHex(appContext).orEmpty()
            }
            extrasStore.setDynamicPalette(enabled, existingHex.ifBlank { null })
            if (enabled && existingHex.isNotBlank()) {
                _statusBanner.value = "Paletă dinamică activată ($existingHex)."
            }
        }
    }

    fun exportBackup(uri: android.net.Uri) {
        viewModelScope.launch {
            BackupManager.exportToUri(
                context = appContext,
                uri = uri,
                settings = effectiveSettings(),
                dailyThemes = effectiveDailyThemes(),
                gestures = effectiveGestures(),
                extras = extrasState.value
            ).onSuccess {
                _statusBanner.value = "Backup JSON exportat cu succes!"
            }.onFailure {
                _statusBanner.value = "Eroare la exportul backup-ului JSON."
            }
        }
    }

    fun importBackup(uri: android.net.Uri) {
        viewModelScope.launch {
            BackupManager.importFromUri(appContext, uri, effectiveSettings())
                .onSuccess { payload ->
                    payload.settings?.let { updateSettings(it) }
                    payload.dailyThemes.forEach { updateDailyTheme(it) }
                    payload.gestures.forEach { updateGesture(it) }
                    extrasStore.setFocusProfile(payload.focusProfile)
                    extrasStore.replaceNotes(payload.notes)
                    extrasStore.setDynamicPalette(payload.useDynamicPalette, payload.dynamicAccentHex.ifBlank { null })
                    _statusBanner.value = "Configurație restaurată din backup JSON!"
                }
                .onFailure {
                    _statusBanner.value = "Fișier de backup invalid sau corupt."
                }
        }
    }

    fun movePinnedApp(packageName: String, delta: Int) {
        val current = effectiveSettings()
        val list = if (current.pinnedPackages.isNotEmpty()) {
            current.pinnedPackages.toMutableList()
        } else {
            val hidden = effectiveVault().hiddenPackages.toSet()
            enrichedApps.value.filter { it.packageName !in hidden }
                .sortedByDescending { it.habitScore }
                .take(24)
                .map { it.packageName }
                .toMutableList()
        }
        val idx = list.indexOf(packageName)
        if (idx == -1) return
        val target = (idx + delta).coerceIn(0, list.lastIndex)
        if (target == idx) return
        val item = list.removeAt(idx)
        list.add(target, item)
        updateSettings(current.copy(pinnedPackages = list))
    }

    fun effectiveSettings(): LauncherSettings =
        (settingsState.value as? UiState.Success)?.data ?: LauncherSettings()

    fun effectiveVault(): VaultConfig =
        (vaultState.value as? UiState.Success)?.data ?: VaultConfig()

    fun effectiveDailyThemes(): List<DailyThemeConfig> {
        val cloud = (dailyThemesState.value as? UiState.Success)?.data.orEmpty()
        return if (cloud.isEmpty()) {
            VitroDefaults.dailyThemes
        } else {
            val map = cloud.associateBy { it.dayOfWeek }
            VitroDefaults.dailyThemes.map { map[it.dayOfWeek] ?: it }
        }
    }

    fun todayTheme(): DailyThemeConfig {
        val dayKey = when (Calendar.getInstance().get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> "MONDAY"
            Calendar.TUESDAY -> "TUESDAY"
            Calendar.WEDNESDAY -> "WEDNESDAY"
            Calendar.THURSDAY -> "THURSDAY"
            Calendar.FRIDAY -> "FRIDAY"
            Calendar.SATURDAY -> "SATURDAY"
            else -> "SUNDAY"
        }
        return effectiveDailyThemes().firstOrNull { it.dayOfWeek == dayKey } ?: VitroDefaults.dailyThemes.first()
    }

    fun effectiveGestures(): List<GestureMapping> {
        val cloud = (gesturesState.value as? UiState.Success)?.data.orEmpty()
        val map = cloud.associateBy { it.trigger }
        return VitroDefaults.gestures.map { map[it.trigger] ?: it }
    }

    fun effectiveFolders(): List<AppFolder> =
        (foldersState.value as? UiState.Success)?.data.orEmpty()

    fun openOverlay(overlay: ActiveOverlay) {
        val style = when (overlay) {
            ActiveOverlay.DRAWER -> HapticHelper.Style.DRAWER
            ActiveOverlay.VAULT -> HapticHelper.Style.VAULT
            ActiveOverlay.SEARCH, ActiveOverlay.SETTINGS -> HapticHelper.Style.LIGHT
            ActiveOverlay.NONE -> null
        }
        if (style != null) {
            HapticHelper.pulse(appContext, extrasState.value.hapticsEnabled, style)
        }
        _activeOverlay.value = overlay
    }

    fun closeOverlay() {
        val leavingVault = _activeOverlay.value == ActiveOverlay.VAULT
        _activeOverlay.value = ActiveOverlay.NONE
        if (leavingVault) {
            scheduleVaultAutoLock()
        }
    }

    fun unlockVaultAndOpen() {
        autoLockJob?.cancel()
        _vaultUnlocked.value = true
        _activeOverlay.value = ActiveOverlay.VAULT
    }

    fun lockVaultNow() {
        autoLockJob?.cancel()
        _vaultUnlocked.value = false
    }

    private fun scheduleVaultAutoLock() {
        autoLockJob?.cancel()
        val timeoutSec = effectiveVault().autoLockSeconds
        if (timeoutSec <= 0L) {
            _vaultUnlocked.value = false
            return
        }
        autoLockJob = viewModelScope.launch {
            delay(timeoutSec * 1_000L)
            _vaultUnlocked.value = false
        }
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun clearAiError() {
        _aiError.value = null
    }

    fun launchApp(packageName: String) {
        viewModelScope.launch {
            localUsage.recordLaunch(packageName)
            if (!appManager.launchApp(packageName)) {
                _statusBanner.value = "Nu am putut deschide aplicația."
            }
        }
    }

    fun openAppInfo(packageName: String) = appManager.openAppInfo(packageName)
    fun uninstallApp(packageName: String) = appManager.uninstallApp(packageName)
    fun openWebSearch(query: String) = appManager.openWebSearch(query)
    fun openNotificationSettings() = appManager.openNotificationAccessSettings()
    fun openUsageSettings() = appManager.openUsageAccessSettings()
    fun openDefaultLauncherSettings() = appManager.openDefaultLauncherSettings()

    fun handleGesture(trigger: GestureTrigger) {
        val mapping = effectiveGestures().firstOrNull { it.trigger == trigger.name } ?: return
        if (!mapping.enabled) return
        when (GestureAction.fromRaw(mapping.action)) {
            GestureAction.OPEN_DRAWER -> openOverlay(ActiveOverlay.DRAWER)
            GestureAction.GLOBAL_SEARCH -> openOverlay(ActiveOverlay.SEARCH)
            GestureAction.OPEN_VAULT -> openOverlay(ActiveOverlay.VAULT)
            GestureAction.THEME_STUDIO -> openOverlay(ActiveOverlay.SETTINGS)
            GestureAction.AI_ORGANIZE -> triggerGeminiOrganization()
            GestureAction.LOCAL_SORT -> runLocalSmartSort()
            GestureAction.TOGGLE_NIGHT -> toggleDayNightMode()
            GestureAction.NONE -> Unit
        }
    }

    fun toggleDayNightMode() {
        val current = effectiveSettings()
        val next = when (ThemeMode.fromRaw(current.themeMode)) {
            ThemeMode.NIGHT -> ThemeMode.DAY
            ThemeMode.DAY -> ThemeMode.ADAPTIVE
            ThemeMode.ADAPTIVE -> ThemeMode.NIGHT
        }
        updateSettings(current.copy(themeMode = next.name))
        _statusBanner.value = "Mod vizual: ${next.labelRo}"
    }

    fun updateSettings(updated: LauncherSettings) {
        viewModelScope.launch {
            cloudRepo.saveSettings(updated).onFailure {
                _statusBanner.value = "Eroare backup cloud: ${it.localizedMessage ?: "verifică conexiunea"}"
            }
        }
    }

    fun togglePinHome(packageName: String) {
        val current = effectiveSettings()
        val list = current.pinnedPackages.toMutableList()
        if (packageName in list) {
            list.remove(packageName)
            _statusBanner.value = "Eliminată de pe ecranul principal."
        } else {
            if (list.size >= 30) list.removeAt(0)
            list.add(packageName)
            _statusBanner.value = "Fixată pe ecranul principal."
        }
        updateSettings(current.copy(pinnedPackages = list))
    }

    fun toggleDock(packageName: String) {
        val current = effectiveSettings()
        val list = current.dockPackages.toMutableList()
        if (packageName in list) {
            list.remove(packageName)
            _statusBanner.value = "Eliminată din dock."
        } else {
            if (list.size >= 5) {
                _statusBanner.value = "Dock-ul suportă maxim 5 aplicații."
                return
            }
            list.add(packageName)
            _statusBanner.value = "Adăugată în dock."
        }
        updateSettings(current.copy(dockPackages = list))
    }

    fun updateDailyTheme(theme: DailyThemeConfig) {
        viewModelScope.launch {
            cloudRepo.saveDailyTheme(theme).onFailure {
                _statusBanner.value = "Nu s-a putut salva tema: ${it.localizedMessage}"
            }
        }
    }

    fun updateGesture(mapping: GestureMapping) {
        viewModelScope.launch {
            cloudRepo.saveGesture(mapping).onFailure {
                _statusBanner.value = "Nu s-a putut salva gestul: ${it.localizedMessage}"
            }
        }
    }

    fun updateVaultConfig(config: VaultConfig) {
        viewModelScope.launch {
            cloudRepo.saveVaultConfig(config).onFailure {
                _statusBanner.value = "Nu s-a putut actualiza seiful: ${it.localizedMessage}"
            }
        }
    }

    fun toggleHiddenApp(packageName: String) {
        val current = effectiveVault()
        val hidden = current.hiddenPackages.toMutableList()
        if (packageName in hidden) {
            hidden.remove(packageName)
            _statusBanner.value = "Aplicație restaurată din Seiful Privat."
        } else {
            hidden.add(packageName)
            // Also remove from Home/Dock so hidden apps never leak
            val settings = effectiveSettings()
            updateSettings(
                settings.copy(
                    pinnedPackages = settings.pinnedPackages - packageName,
                    dockPackages = settings.dockPackages - packageName
                )
            )
            _statusBanner.value = "Ascunsă în Seiful Privat."
        }
        updateVaultConfig(current.copy(hiddenPackages = hidden))
    }

    fun toggleLockedApp(packageName: String) {
        val current = effectiveVault()
        val locked = current.lockedPackages.toMutableList()
        if (packageName in locked) {
            locked.remove(packageName)
            _statusBanner.value = "Blocare biometrică dezactivată."
        } else {
            locked.add(packageName)
            _statusBanner.value = "Blocată cu biometrică."
        }
        updateVaultConfig(current.copy(lockedPackages = locked))
    }

    fun backupNow() {
        viewModelScope.launch {
            val s = effectiveSettings()
            val v = effectiveVault()
            val r1 = cloudRepo.saveSettings(s)
            val r2 = cloudRepo.saveVaultConfig(v)
            val themes = effectiveDailyThemes()
            themes.forEach { cloudRepo.saveDailyTheme(it) }
            effectiveGestures().forEach { cloudRepo.saveGesture(it) }
            _statusBanner.value = if (r1.isSuccess && r2.isSuccess) {
                "Backup cloud sincronizat în Firestore."
            } else {
                "Backup parțial: verifică conexiunea la internet."
            }
        }
    }

    fun deleteFolder(folderId: String) {
        viewModelScope.launch {
            extrasStore.removePinnedFolder(folderId)
            cloudRepo.deleteFolder(folderId).onFailure {
                _statusBanner.value = "Eroare la ștergerea folderului."
            }
        }
    }

    fun updateFolder(folderId: String, newName: String, newPackages: List<String>) {
        val existing = effectiveFolders().firstOrNull { it.id == folderId } ?: return
        val cleanName = newName.trim().take(40)
        if (cleanName.isBlank() || newPackages.isEmpty()) {
            _statusBanner.value = "Folderul necesită nume și cel puțin o aplicație."
            return
        }
        viewModelScope.launch {
            cloudRepo.saveFolder(
                folderId = folderId,
                folder = existing.copy(
                    name = cleanName,
                    packages = newPackages.distinct().take(40)
                )
            ).onSuccess {
                _statusBanner.value = "Folderul „$cleanName” a fost actualizat."
            }.onFailure {
                _statusBanner.value = "Eroare la actualizarea folderului."
            }
        }
    }

    fun createManualFolder(name: String, packages: List<String>) {
        val cleanName = name.trim().take(40)
        if (cleanName.isBlank() || packages.isEmpty()) {
            _statusBanner.value = "Alege un nume și cel puțin o aplicație."
            return
        }
        viewModelScope.launch {
            val id = "manual_${System.currentTimeMillis()}"
            val order = (effectiveFolders().maxOfOrNull { it.sortOrder } ?: -1L) + 1L
            cloudRepo.saveFolder(
                folderId = id,
                folder = AppFolder(
                    name = cleanName,
                    packages = packages.distinct().take(40),
                    source = FolderSource.MANUAL.name,
                    sortOrder = order.coerceIn(0L, 100L)
                )
            ).onSuccess {
                _statusBanner.value = "Folderul „$cleanName” a fost creat."
            }.onFailure {
                _statusBanner.value = "Eroare la salvarea folderului."
            }
        }
    }

    private fun currentEffectiveLangCode(): String =
        com.example.ui.theme.resolveVitroStrings(extrasState.value.appLanguage).langCode.uppercase()

    fun runLocalSmartSort() {
        val hidden = effectiveVault().hiddenPackages.toSet()
        val visible = enrichedApps.value.filter { it.packageName !in hidden }
        if (visible.isEmpty()) {
            _statusBanner.value = "Nu există aplicații vizibile pentru sortare."
            return
        }
        _aiError.value = null
        val langCode = currentEffectiveLangCode()
        viewModelScope.launch {
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            val result = LocalSmartOrganizer.organize(
                visibleApps = visible,
                hourOfDay = hour,
                batteryPercent = _deviceStatus.value.batteryPercent,
                activeNotificationCount = liveNotifications.value.size,
                langCode = langCode
            )
            cloudRepo.saveSmartInsight(result.insight)
            extrasStore.setSmartInsightLang(langCode)
            result.folders.forEach { folder ->
                cloudRepo.saveFolder(folder.id, folder)
            }
            _statusBanner.value = when (langCode) {
                "EN" -> "Local sort ready: ${result.folders.size} folders created!"
                "ES" -> "Orden local listo: ${result.folders.size} carpetas creadas."
                "FR" -> "Tri local prêt : ${result.folders.size} dossiers créés !"
                "DE" -> "Lokale Sortierung fertig: ${result.folders.size} Ordner!"
                "IT" -> "Ordine locale pronto: ${result.folders.size} cartelle create!"
                else -> "Sortare locală gata: ${result.folders.size} foldere create!"
            }
        }
    }

    fun triggerGeminiOrganization() {
        if (_aiLoading.value) return
        val hidden = effectiveVault().hiddenPackages.toSet()
        val visible = enrichedApps.value.filter { it.packageName !in hidden }
        if (visible.isEmpty()) {
            _aiError.value = "Instalează sau descoperă aplicații înainte de organizarea AI."
            return
        }
        _aiLoading.value = true
        _aiError.value = null
        val langCode = currentEffectiveLangCode()
        viewModelScope.launch {
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            val result = aiService.organizeAppsAndGenerateInsight(
                visibleApps = visible,
                hourOfDay = hour,
                batteryPercent = _deviceStatus.value.batteryPercent,
                activeNotificationCount = liveNotifications.value.size,
                personalApiKey = extrasState.value.personalGeminiApiKey,
                langCode = langCode
            )
            result.onSuccess { organized ->
                cloudRepo.saveSmartInsight(
                    SmartInsight(
                        headline = organized.headline,
                        summary = organized.summary,
                        focusTip = organized.focusTip,
                        recommendedPackages = organized.recommendedPackages,
                        suggestedWidgetTitle = organized.suggestedWidgetTitle
                    )
                )
                extrasStore.setSmartInsightLang(langCode)
                organized.folders.forEachIndexed { idx, folder ->
                    cloudRepo.saveFolder(
                        folderId = "ai_folder_${idx + 1}",
                        folder = AppFolder(
                            name = folder.name,
                            packages = folder.packages,
                            source = FolderSource.GEMINI_AI.name,
                            sortOrder = idx.toLong()
                        )
                    )
                }
                _statusBanner.value = when (langCode) {
                    "EN" -> "Gemini AI updated your folders and smart widget!"
                    "ES" -> "Gemini AI actualizó tus carpetas y el widget inteligente."
                    "FR" -> "Gemini AI a mis à jour vos dossiers et le widget !"
                    "DE" -> "Gemini AI hat Ordner und Smart-Widget aktualisiert!"
                    "IT" -> "Gemini AI ha aggiornato cartelle e widget intelligente!"
                    else -> "Gemini AI a actualizat folderele și widgetul inteligent!"
                }
            }.onFailure { err ->
                _aiError.value = err.localizedMessage ?: "Analiza Gemini AI nu a putut fi finalizată."
            }
            _aiLoading.value = false
        }
    }

    fun dismissPersonalizationProposal() {
        _aiPersonalizationProposal.value = null
        _aiPersonalizationError.value = null
    }

    fun requestAiPersonalization(preferenceText: String) {
        if (_aiPersonalizing.value) return
        val hidden = effectiveVault().hiddenPackages.toSet()
        val visible = enrichedApps.value.filter { it.packageName !in hidden }
        if (visible.isEmpty()) {
            _aiPersonalizationError.value = "Așteaptă încărcarea aplicațiilor înainte de configurare."
            return
        }
        _aiPersonalizing.value = true
        _aiPersonalizationError.value = null
        viewModelScope.launch {
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            aiService.suggestPersonalizedLauncher(
                visibleApps = visible,
                userPreferenceText = preferenceText,
                hourOfDay = hour,
                batteryPercent = _deviceStatus.value.batteryPercent,
                currentSettings = effectiveSettings(),
                personalApiKey = extrasState.value.personalGeminiApiKey,
                langCode = currentEffectiveLangCode()
            ).onSuccess { proposal ->
                _aiPersonalizationProposal.value = proposal
            }.onFailure { err ->
                _aiPersonalizationError.value = err.localizedMessage ?: "Nu am putut genera propunerea AI."
            }
            _aiPersonalizing.value = false
        }
    }

    fun buildLocalPersonalizationPreset(preferenceText: String) {
        val hidden = effectiveVault().hiddenPackages.toSet()
        val visible = enrichedApps.value.filter { it.packageName !in hidden }
        val sorted = visible.sortedByDescending { it.habitScore }
        val q = preferenceText.lowercase()
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)

        val wantsMinimal = listOf("minimal", "simpl", "curat", "aerisit").any { it in q }
        val wantsWork = listOf("munc", "work", "productiv", "birou", "job").any { it in q }
        val wantsNight = listOf("noapt", "seara", "dark", "întunec", "intunec", "oled").any { it in q }
        val wantsBig = listOf("mari", "mare", "vizibil", "clar").any { it in q }
        val wantsBattery = listOf("bater", "eco", "autonom").any { it in q }

        val themeMode = when {
            wantsNight || hour >= 20 || hour < 6 -> ThemeMode.NIGHT.name
            listOf("lumin", "zi", "deschis", "day").any { it in q } -> ThemeMode.DAY.name
            else -> ThemeMode.ADAPTIVE.name
        }
        val iconStyle = when {
            wantsMinimal -> IconStyle.FROSTED_MONO.name
            wantsNight -> IconStyle.MINIMAL_OUTLINE.name
            wantsWork -> IconStyle.VIVID_SQUIRCLE.name
            else -> IconStyle.LIQUID_GLASS.name
        }
        val cols = when {
            wantsBig -> 3L
            wantsMinimal -> 4L
            wantsWork -> 5L
            else -> 4L
        }
        val profile = when {
            wantsWork -> FocusProfile.WORK.name
            wantsNight -> FocusProfile.EVENING.name
            listOf("condus", "masin", "mașin", "auto").any { it in q } -> FocusProfile.DRIVE.name
            else -> FocusProfile.ALL.name
        }
        val accent = when {
            wantsWork -> "#60A5FA"
            wantsNight -> "#A78BFA"
            wantsBattery -> "#34D399"
            else -> "#38BDF8"
        }

        _aiPersonalizationError.value = null
        _aiPersonalizationProposal.value = AiPersonalizationResult(
            themeMode = themeMode,
            activeIconStyle = iconStyle,
            gridColumns = cols,
            iconScale = if (wantsBig) 1.18 else if (wantsMinimal) 0.96 else 1.02,
            showHomeLabels = !wantsMinimal,
            showSearchBar = true,
            batterySaverGlass = wantsBattery || _deviceStatus.value.batteryPercent <= 25,
            accentHex = accent,
            glassOpacity = if (wantsNight) 0.42 else 0.34,
            blurIntensity = if (wantsBattery) 8L else 18L,
            focusProfile = profile,
            dockPackages = sorted.take(4).map { it.packageName },
            pinnedPackages = sorted.take(if (wantsMinimal) 8 else 12).map { it.packageName },
            explanationRo = "Preset local calculat din obiceiurile tale și preferința introdusă (fără cloud AI).",
            isLocalPreset = true
        )
    }

    fun applyPersonalization(proposal: AiPersonalizationResult) {
        val current = effectiveSettings()
        updateSettings(
            current.copy(
                themeMode = proposal.themeMode,
                activeIconStyle = proposal.activeIconStyle,
                gridColumns = proposal.gridColumns.coerceIn(3L, 6L),
                iconScale = proposal.iconScale.coerceIn(0.75, 1.30),
                showHomeLabels = proposal.showHomeLabels,
                showSearchBar = proposal.showSearchBar,
                batterySaverGlass = proposal.batterySaverGlass,
                dockPackages = if (proposal.dockPackages.isNotEmpty()) proposal.dockPackages.take(4) else current.dockPackages,
                pinnedPackages = if (proposal.pinnedPackages.isNotEmpty()) proposal.pinnedPackages.take(24) else current.pinnedPackages
            )
        )
        val today = todayTheme()
        updateDailyTheme(
            today.copy(
                accentHex = proposal.accentHex,
                glassOpacity = proposal.glassOpacity.coerceIn(0.15, 0.85),
                blurIntensity = proposal.blurIntensity.coerceIn(0L, 32L)
            )
        )
        setFocusProfile(FocusProfile.fromRaw(proposal.focusProfile))
        _aiPersonalizationProposal.value = null
        _aiPersonalizationError.value = null
        _statusBanner.value = if (proposal.isLocalPreset) {
            "Presetul local a fost aplicat!"
        } else {
            "Setările propuse de Gemini AI au fost aplicate!"
        }
    }

    fun setPersonalGeminiApiKey(apiKey: String) {
        val clean = apiKey.trim()
        viewModelScope.launch {
            extrasStore.setPersonalGeminiApiKey(clean)
            _aiError.value = null
            _aiPersonalizationError.value = null
            _keyVerificationMessage.value = if (clean.isBlank()) {
                null
            } else {
                true to "Cheia personală a fost salvată local pe telefon."
            }
            _statusBanner.value = if (clean.isBlank()) {
                "Cheia personală Gemini a fost ștearsă (mod Firebase App Check)."
            } else {
                "Cheia Gemini AI a fost salvată local!"
            }
        }
    }

    fun verifyAndSavePersonalGeminiApiKey(apiKey: String) {
        if (_keyVerificationLoading.value) return
        val clean = apiKey.trim()
        _keyVerificationLoading.value = true
        _keyVerificationMessage.value = null
        viewModelScope.launch {
            try {
                aiService.verifyPersonalApiKey(clean).onSuccess { okMsg ->
                    extrasStore.setPersonalGeminiApiKey(clean)
                    _aiError.value = null
                    _aiPersonalizationError.value = null
                    _keyVerificationMessage.value = true to okMsg
                    _statusBanner.value = "Cheie Gemini AI activă!"
                }.onFailure { err ->
                    _keyVerificationMessage.value = false to (err.localizedMessage ?: "Cheia nu a putut fi verificată.")
                }
            } finally {
                _keyVerificationLoading.value = false
            }
        }
    }

    fun moveHomeBlock(blockId: String, direction: Int, visibleBlockIds: List<String> = emptyList()) {
        val current = extrasState.value.homeBlockOrder.toMutableList()
        val idx = current.indexOf(blockId)
        if (idx < 0) return
        val step = if (direction < 0) -1 else 1
        var target = idx + step
        if (visibleBlockIds.isNotEmpty()) {
            while (target in current.indices && current[target] !in visibleBlockIds) {
                target += step
            }
        }
        if (target !in current.indices || idx == target) return
        val item = current.removeAt(idx)
        current.add(target, item)
        HapticHelper.pulse(appContext, extrasState.value.hapticsEnabled, HapticHelper.Style.LIGHT)
        viewModelScope.launch { extrasStore.setHomeBlockOrder(current) }
    }

    fun resizeHomeBlock(blockId: String, delta: Float) {
        if (blockId == "APP_GRID") {
            val current = effectiveSettings()
            val nextScale = (current.iconScale + delta).coerceIn(0.75, 1.30)
            updateSettings(current.copy(iconScale = nextScale))
            HapticHelper.pulse(appContext, extrasState.value.hapticsEnabled, HapticHelper.Style.LIGHT)
            return
        }
        val cur = extrasState.value.homeBlockScales[blockId] ?: 1.0f
        val next = (cur + delta).coerceIn(0.75f, 1.30f)
        HapticHelper.pulse(appContext, extrasState.value.hapticsEnabled, HapticHelper.Style.LIGHT)
        viewModelScope.launch { extrasStore.setHomeBlockScale(blockId, next) }
    }

    fun cycleClockAlignment() {
        val next = when (extrasState.value.clockAlignment) {
            "START" -> "CENTER"
            "CENTER" -> "END"
            else -> "START"
        }
        HapticHelper.pulse(appContext, extrasState.value.hapticsEnabled, HapticHelper.Style.LIGHT)
        viewModelScope.launch { extrasStore.setClockAlignment(next) }
    }

    fun adjustHomeGridColumns(delta: Int) {
        val current = effectiveSettings()
        val nextCols = (current.gridColumns + delta).coerceIn(3L, 6L)
        if (nextCols != current.gridColumns) {
            updateSettings(current.copy(gridColumns = nextCols))
            HapticHelper.pulse(appContext, extrasState.value.hapticsEnabled, HapticHelper.Style.LIGHT)
        }
    }

    fun adjustHomeRowsPageOne(delta: Int) {
        val next = (extrasState.value.homeRowsPageOne + delta).coerceIn(1, 4)
        HapticHelper.pulse(appContext, extrasState.value.hapticsEnabled, HapticHelper.Style.LIGHT)
        viewModelScope.launch { extrasStore.setHomeRowsPageOne(next) }
    }

    fun resetHomeLayout() {
        val current = effectiveSettings()
        updateSettings(current.copy(iconScale = 1.0, gridColumns = 4L))
        HapticHelper.pulse(appContext, extrasState.value.hapticsEnabled, HapticHelper.Style.FOCUS)
        viewModelScope.launch {
            extrasStore.resetHomeLayout()
            _statusBanner.value = "Aspectul Home a fost resetat la valorile optime."
        }
    }

    fun resetAllToDefaults() {
        val current = effectiveSettings()
        updateSettings(
            current.copy(
                themeMode = ThemeMode.ADAPTIVE.name,
                activeIconStyle = IconStyle.LIQUID_GLASS.name,
                iconPackPackage = "",
                gridColumns = 4L,
                gridRows = 6L,
                iconScale = 1.0,
                batterySaverGlass = false,
                autoDailyTheme = true,
                showNotificationBadges = true,
                showSmartWidgets = true,
                showHomeLabels = true,
                showSearchBar = true
            )
        )
        HapticHelper.pulse(appContext, extrasState.value.hapticsEnabled, HapticHelper.Style.FOCUS)
        viewModelScope.launch {
            extrasStore.resetHomeLayout()
            extrasStore.setWallpaperDimAlpha(0.24f)
            extrasStore.setDynamicPalette(false)
            extrasStore.setOneHandMode(false)
            extrasStore.setShowGlassPill(true)
            VitroDefaults.dailyThemes.forEach { cloudRepo.saveDailyTheme(it) }
            VitroDefaults.gestures.forEach { cloudRepo.saveGesture(it) }
            _statusBanner.value = "Setările implicite VitroOS au fost restaurate."
        }
    }

    fun moveOrSwapHomeSlot(
        fromPage: Int,
        fromSlot: Int,
        toPage: Int,
        toSlot: Int,
        seededPages: List<List<String>>
    ) {
        if (fromPage == toPage && fromSlot == toSlot) return
        val mutable = seededPages.mapIndexed { idx, list -> idx to list.toMutableList() }.toMap().toMutableMap()
        val srcList = mutable[fromPage] ?: return
        val dstList = mutable[toPage] ?: return
        if (fromSlot !in srcList.indices || toSlot !in dstList.indices) return
        val srcPkg = srcList[fromSlot]
        val dstPkg = dstList[toSlot]
        srcList[fromSlot] = dstPkg
        dstList[toSlot] = srcPkg
        HapticHelper.pulse(appContext, extrasState.value.hapticsEnabled, HapticHelper.Style.LIGHT)
        viewModelScope.launch {
            extrasStore.setHomeGridSlots(mutable)
        }
    }

    fun placeAppInHomeSlot(
        pageIndex: Int,
        slotIndex: Int,
        packageName: String,
        seededPages: List<List<String>>
    ) {
        val mutable = seededPages.mapIndexed { idx, list -> idx to list.toMutableList() }.toMap().toMutableMap()
        val pageList = mutable[pageIndex] ?: return
        if (slotIndex !in pageList.indices) return
        pageList[slotIndex] = packageName
        HapticHelper.pulse(appContext, extrasState.value.hapticsEnabled, HapticHelper.Style.LIGHT)
        viewModelScope.launch {
            extrasStore.setHomeGridSlots(mutable)
        }
    }

    fun clearHomeSlot(
        pageIndex: Int,
        slotIndex: Int,
        seededPages: List<List<String>>,
        removedMessage: String = "Eliminată de pe ecranul Home."
    ) {
        val mutable = seededPages.mapIndexed { idx, list -> idx to list.toMutableList() }.toMap().toMutableMap()
        val pageList = mutable[pageIndex] ?: return
        if (slotIndex !in pageList.indices) return
        val removedPkg = pageList[slotIndex]
        pageList[slotIndex] = ""
        if (removedPkg.isNotBlank()) {
            val current = effectiveSettings()
            val stillPlaced = mutable.values.any { list -> removedPkg in list }
            if (!stillPlaced) {
                val nextPinned = if (current.pinnedPackages.isNotEmpty()) {
                    current.pinnedPackages.filterNot { it == removedPkg }
                } else {
                    mutable.entries.sortedBy { it.key }.flatMap { it.value }.filter { it.isNotBlank() }.distinct()
                }
                updateSettings(current.copy(pinnedPackages = nextPinned))
            }
        }
        HapticHelper.pulse(appContext, extrasState.value.hapticsEnabled, HapticHelper.Style.LIGHT)
        viewModelScope.launch {
            extrasStore.setHomeGridSlots(mutable)
            if (removedPkg.isNotBlank()) {
                _statusBanner.value = removedMessage
            }
        }
    }

    fun removeAppFromHome(
        packageName: String,
        seededPages: List<List<String>>,
        removedMessage: String = "Eliminată de pe ecranul Home."
    ) {
        val mutable = seededPages.mapIndexed { idx, list ->
            idx to list.map { if (it == packageName) "" else it }.toMutableList()
        }.toMap().toMutableMap()
        if (mutable.isEmpty()) {
            mutable[0] = MutableList(20) { "" }
        }
        val current = effectiveSettings()
        val nextPinned = if (current.pinnedPackages.isNotEmpty()) {
            current.pinnedPackages.filterNot { it == packageName }
        } else {
            mutable.entries.sortedBy { it.key }.flatMap { it.value }.filter { it.isNotBlank() }.distinct()
        }
        updateSettings(current.copy(pinnedPackages = nextPinned))
        HapticHelper.pulse(appContext, extrasState.value.hapticsEnabled, HapticHelper.Style.LIGHT)
        viewModelScope.launch {
            extrasStore.setHomeGridSlots(mutable)
            _statusBanner.value = removedMessage
        }
    }

    fun addAppToHome(
        packageName: String,
        seededPages: List<List<String>>,
        pinnedMessage: String = "Adăugată pe ecranul Home."
    ) {
        val mutable = seededPages.mapIndexed { idx, list -> idx to list.toMutableList() }.toMap().toMutableMap()
        if (mutable.isEmpty()) {
            mutable[0] = MutableList(20) { "" }
        }
        val alreadyExists = mutable.values.any { packageName in it }
        var targetPageCount = mutable.size.coerceIn(1, 5)
        if (!alreadyExists) {
            var placed = false
            for (p in mutable.keys.sorted()) {
                val list = mutable[p] ?: continue
                val emptyIdx = list.indexOfFirst { it.isBlank() }
                if (emptyIdx >= 0) {
                    list[emptyIdx] = packageName
                    placed = true
                    break
                }
            }
            if (!placed && mutable.size < 5) {
                val newPageIdx = mutable.size
                val newPage = MutableList(24) { "" }
                newPage[0] = packageName
                mutable[newPageIdx] = newPage
                targetPageCount = (newPageIdx + 1).coerceIn(1, 5)
            } else if (!placed) {
                val lastKey = mutable.keys.maxOrNull() ?: 0
                mutable[lastKey]?.add(packageName)
            }
        }
        val current = effectiveSettings()
        val nextPinned = if (packageName in current.pinnedPackages) current.pinnedPackages else (current.pinnedPackages + packageName).takeLast(40)
        updateSettings(current.copy(pinnedPackages = nextPinned))
        HapticHelper.pulse(appContext, extrasState.value.hapticsEnabled, HapticHelper.Style.LIGHT)
        viewModelScope.launch {
            extrasStore.setHomePageCount(targetPageCount)
            extrasStore.setHomeGridSlots(mutable)
            _statusBanner.value = pinnedMessage
        }
    }

    fun moveAppToHomePage(
        packageName: String,
        targetPage: Int,
        seededPages: List<List<String>>,
        movedPrefix: String = "Mutată pe pagina"
    ) {
        val safeTarget = targetPage.coerceIn(0, 4)
        val mutable = seededPages.mapIndexed { idx, list ->
            idx to list.map { if (it == packageName) "" else it }.toMutableList()
        }.toMap().toMutableMap()
        while (mutable.size <= safeTarget) {
            val newIdx = mutable.size
            mutable[newIdx] = MutableList(if (newIdx == 0) 20 else 24) { "" }
        }
        val dstList = mutable[safeTarget] ?: return
        val emptyIdx = dstList.indexOfFirst { it.isBlank() }
        if (emptyIdx >= 0) {
            dstList[emptyIdx] = packageName
        } else {
            dstList.add(packageName)
        }
        val nextPageCount = maxOf(extrasState.value.homePageCount, mutable.size).coerceIn(1, 5)
        HapticHelper.pulse(appContext, extrasState.value.hapticsEnabled, HapticHelper.Style.LIGHT)
        viewModelScope.launch {
            extrasStore.setHomePageCount(nextPageCount)
            extrasStore.setHomeGridSlots(mutable)
            _statusBanner.value = "$movedPrefix ${safeTarget + 1}"
        }
    }

    fun moveHomeAppOrder(
        packageName: String,
        delta: Int,
        seededPages: List<List<String>>
    ) {
        if (delta == 0) return
        val mutable = seededPages.mapIndexed { idx, list -> idx to list.toMutableList() }.toMap().toMutableMap()
        val orderedKeys = mutable.keys.sorted()
        val flatPositions = mutableListOf<Pair<Int, Int>>()
        orderedKeys.forEach { p ->
            val list = mutable[p].orEmpty()
            for (s in list.indices) flatPositions.add(p to s)
        }
        val curFlatIdx = flatPositions.indexOfFirst { (p, s) -> mutable[p]?.getOrNull(s) == packageName }
        if (curFlatIdx == -1) return
        val targetFlatIdx = (curFlatIdx + delta).coerceIn(0, flatPositions.lastIndex)
        if (targetFlatIdx == curFlatIdx) return
        val (fromP, fromS) = flatPositions[curFlatIdx]
        val (toP, toS) = flatPositions[targetFlatIdx]
        val srcPkg = mutable[fromP]?.getOrNull(fromS).orEmpty()
        val dstPkg = mutable[toP]?.getOrNull(toS).orEmpty()
        mutable[fromP]?.set(fromS, dstPkg)
        mutable[toP]?.set(toS, srcPkg)
        HapticHelper.pulse(appContext, extrasState.value.hapticsEnabled, HapticHelper.Style.LIGHT)
        viewModelScope.launch {
            extrasStore.setHomeGridSlots(mutable)
        }
    }

    fun adjustHomePageCount(delta: Int) {
        val next = (extrasState.value.homePageCount + delta).coerceIn(1, 5)
        HapticHelper.pulse(appContext, extrasState.value.hapticsEnabled, HapticHelper.Style.LIGHT)
        viewModelScope.launch { extrasStore.setHomePageCount(next) }
    }

    fun toggleHomeLayoutLocked() {
        val next = !extrasState.value.homeLayoutLocked
        HapticHelper.pulse(appContext, extrasState.value.hapticsEnabled, HapticHelper.Style.LIGHT)
        viewModelScope.launch {
            extrasStore.setHomeLayoutLocked(next)
            _statusBanner.value = if (next) "Layout Home blocat." else "Layout Home deblocat."
        }
    }

    fun setWallpaperDimAlpha(alpha: Float) {
        viewModelScope.launch { extrasStore.setWallpaperDimAlpha(alpha) }
    }

    fun clearSearchAi() {
        _searchAiAnswer.value = null
        _searchAiError.value = null
    }

    fun askGeminiSearch(query: String) {
        val clean = query.trim()
        if (clean.length < 2 || _searchAiLoading.value) return
        _searchAiLoading.value = true
        _searchAiAnswer.value = null
        _searchAiError.value = null
        viewModelScope.launch {
            aiService.askQuickQuestion(
                question = clean,
                personalApiKey = extrasState.value.personalGeminiApiKey,
                langCode = currentEffectiveLangCode()
            ).onSuccess { answer ->
                _searchAiAnswer.value = answer
            }.onFailure { err ->
                _searchAiError.value = err.localizedMessage ?: "Nu am putut obține răspuns de la Gemini AI."
            }
            _searchAiLoading.value = false
        }
    }

    override fun onCleared() {
        autoLockJob?.cancel()
        if (telemetryReceiverRegistered) {
            try {
                appContext.unregisterReceiver(telemetryReceiver)
            } catch (_: Exception) {
            }
            telemetryReceiverRegistered = false
        }
        super.onCleared()
    }
}
