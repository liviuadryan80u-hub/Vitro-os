package com.example.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppFolder
import com.example.data.DailyThemeConfig
import com.example.data.FolderSource
import com.example.data.GeminiAiService
import com.example.data.GestureAction
import com.example.data.GestureMapping
import com.example.data.GestureTrigger
import com.example.data.LauncherSettings
import com.example.data.LocalUsageStore
import com.example.data.SmartInsight
import com.example.data.ThemeMode
import com.example.data.VaultConfig
import com.example.data.VitroCloudRepository
import com.example.data.VitroDefaults
import com.example.launcher.AppDiscoveryManager
import com.example.launcher.BiometricAuthHelper
import com.example.launcher.DeviceStatus
import com.example.launcher.IconPackInfo
import com.example.launcher.InstalledApp
import com.example.launcher.LiveNotificationItem
import com.example.launcher.NotificationHub
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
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
    private val aiService: GeminiAiService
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

    private var loadedIconPack: String = "__init__"
    private var autoLockJob: Job? = null

    val liveNotifications: StateFlow<List<LiveNotificationItem>> = NotificationHub.notifications

    val enrichedApps: StateFlow<List<InstalledApp>> = combine(
        _rawApps,
        localUsage.statsFlow,
        NotificationHub.badgeCounts
    ) { apps, stats, badges ->
        val usageMap = appManager.getSystemUsageMsMap()
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        apps.map { app ->
            app.copy(
                habitScore = localUsage.computeHabitScore(stats[app.packageName], usageMap[app.packageName] ?: 0L, hour),
                notificationCount = badges[app.packageName] ?: 0
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    init {
        refreshSystemState()
        viewModelScope.launch {
            settingsState.collect { state ->
                val packPkg = (state as? UiState.Success)?.data?.iconPackPackage.orEmpty()
                if (packPkg != loadedIconPack) {
                    loadedIconPack = packPkg
                    _rawApps.value = appManager.loadInstalledApps(packPkg)
                }
            }
        }
    }

    fun refreshSystemState() {
        viewModelScope.launch {
            _deviceStatus.value = appManager.readDeviceStatus(BiometricAuthHelper.capabilityLabel(appContext))
            _iconPacks.value = appManager.discoverIconPacks()
            val packPkg = (settingsState.value as? UiState.Success)?.data?.iconPackPackage.orEmpty()
            loadedIconPack = packPkg
            _rawApps.value = appManager.loadInstalledApps(packPkg)
        }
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
            cloudRepo.deleteFolder(folderId).onFailure {
                _statusBanner.value = "Eroare la ștergerea folderului."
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
        viewModelScope.launch {
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            val result = aiService.organizeAppsAndGenerateInsight(
                visibleApps = visible,
                hourOfDay = hour,
                batteryPercent = _deviceStatus.value.batteryPercent,
                activeNotificationCount = liveNotifications.value.size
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
                _statusBanner.value = "Gemini AI a actualizat folderele și widgetul inteligent!"
            }.onFailure { err ->
                _aiError.value = err.localizedMessage ?: "Analiza Gemini AI nu a putut fi finalizată."
            }
            _aiLoading.value = false
        }
    }

    override fun onCleared() {
        autoLockJob?.cancel()
        super.onCleared()
    }
}
