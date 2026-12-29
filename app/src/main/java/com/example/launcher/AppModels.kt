package com.example.launcher

import android.graphics.drawable.Drawable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap

@Immutable
data class InstalledApp(
    val packageName: String,
    val activityName: String,
    val label: String,
    val category: String,
    val icon: Drawable?,
    val iconBitmap: ImageBitmap? = null,
    val foregroundBitmap: ImageBitmap? = null,
    val monochromeBitmap: ImageBitmap? = null,
    val isLightForeground: Boolean = false,
    val habitScore: Double = 0.0,
    val notificationCount: Int = 0
)

@Immutable
data class IconPackInfo(
    val packageName: String,
    val label: String
)

@Immutable
data class LiveNotificationItem(
    val key: String,
    val packageName: String,
    val appName: String,
    val title: String,
    val text: String,
    val timestampMs: Long,
    val clearable: Boolean = true
)

@Immutable
data class LiveTimerItem(
    val key: String,
    val packageName: String,
    val appName: String,
    val title: String,
    val baseTimestampMs: Long,
    val isCountDown: Boolean = false
)

@Immutable
data class WeatherHourlyPoint(
    val hourLabel: String,
    val tempC: Int,
    val weatherCode: Int
)

@Immutable
data class WeatherState(
    val loaded: Boolean = false,
    val loading: Boolean = false,
    val hasPermission: Boolean = false,
    val cityName: String = "",
    val currentTempC: Int = 0,
    val weatherCode: Int = 0,
    val conditionLabel: String = "",
    val isDay: Boolean = true,
    val hourly: List<WeatherHourlyPoint> = emptyList(),
    val error: String? = null
)

@Immutable
data class DeviceStatus(
    val batteryPercent: Int = 100,
    val charging: Boolean = false,
    val isDefaultLauncher: Boolean = false,
    val hasNotificationAccess: Boolean = false,
    val hasUsageStatsAccess: Boolean = false,
    val biometricCapabilityLabel: String = "Indisponibil"
)

@Immutable
data class AppShortcutInfo(
    val id: String,
    val packageName: String,
    val label: String,
    val iconBitmap: ImageBitmap? = null
)

enum class FocusProfile(
    val labelRo: String,
    val descriptionRo: String,
    val accentHex: String,
    val preferredKeywords: List<String>
) {
    ALL("Toate", "Afișează toate aplicațiile", "#38BDF8", emptyList()),
    HOME("Acasă", "Media, social și relaxare", "#34D399", listOf("youtube", "whatsapp", "instagram", "netflix", "spotify", "foto", "camera", "galerie")),
    WORK("Muncă", "Mail, notițe și utilitare", "#60A5FA", listOf("mail", "gmail", "docs", "sheets", "drive", "calendar", "note", "calculator", "chrome", "files", "fișiere")),
    EVENING("Seară", "Lumină calmă și media", "#A78BFA", listOf("youtube", "spotify", "netflix", "max", "camera", "music", "book", "reddit")),
    DRIVE("Condus", "Hărți, telefon și muzică", "#FB923C", listOf("maps", "waze", "uber", "bolt", "telefon", "phone", "dialer", "spotify", "music"));

    companion object {
        fun fromRaw(raw: String): FocusProfile =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ALL
    }
}

@Immutable
data class QuickNoteItem(
    val id: String,
    val text: String,
    val completed: Boolean = false,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Immutable
data class MediaTrackState(
    val title: String = "",
    val artist: String = "",
    val packageName: String = "",
    val isPlaying: Boolean = false,
    val hasActiveController: Boolean = false
)

@Immutable
data class CountdownEvent(
    val id: String,
    val title: String,
    val targetDateMs: Long
)

@Immutable
data class UsageSummaryItem(
    val packageName: String,
    val label: String,
    val minutesToday: Int
)

@Immutable
data class CalendarEventItem(
    val id: Long,
    val title: String,
    val startMs: Long,
    val allDay: Boolean
)

val DEFAULT_HOME_BLOCK_ORDER = listOf(
    "CLOCK",
    "SMART_WIDGET",
    "NATIVE_WIDGETS",
    "PINNED_FOLDERS",
    "APP_GRID"
)

enum class HomeItemKind {
    CLOCK,
    SMART_WIDGET,
    NATIVE_WIDGET,
    PINNED_FOLDER,
    APP
}

@Immutable
data class FreeHomeItem(
    val id: String,
    val kind: HomeItemKind,
    val key: String,
    val page: Int = 0,
    val xFrac: Float = 0f,
    val yFrac: Float = 0f,
    val widthFrac: Float = 1f,
    val scale: Float = 1f,
    val zOrder: Int = 0
)

@Immutable
data class VitroExtrasState(
    val focusProfile: FocusProfile = FocusProfile.ALL,
    val notes: List<QuickNoteItem> = emptyList(),
    val pinnedFolderIds: List<String> = emptyList(),
    val secretVaultCode: String = "",
    val failedVaultAttempts: Int = 0,
    val useDynamicWallpaperPalette: Boolean = false,
    val dynamicAccentHex: String = "",
    val nativeWidgetIds: List<Int> = emptyList(),
    val nativeWidgetIdsOnHome: List<Int> = emptyList(),
    val nativeWidgetHeights: Map<Int, Int> = emptyMap(),
    val customAppLabels: Map<String, String> = emptyMap(),
    val folderAccentHexes: Map<String, String> = emptyMap(),
    val pageTitles: Map<Int, String> = emptyMap(),
    val countdowns: List<CountdownEvent> = emptyList(),
    val oneHandMode: Boolean = false,
    val showGlassPill: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val autoDriveBluetooth: Boolean = false,
    val personalGeminiApiKey: String = "",
    val homeBlockOrder: List<String> = DEFAULT_HOME_BLOCK_ORDER,
    val homeBlockScales: Map<String, Float> = emptyMap(),
    val clockAlignment: String = "START",
    val homeRowsPageOne: Int = 2,
    val homeGridSlots: Map<Int, List<String>> = emptyMap(),
    val homePageCount: Int = 2,
    val homeLayoutLocked: Boolean = false,
    val wallpaperDimAlpha: Float = 0.24f,
    val customWallpaperIsDark: Boolean = true,
    val freeHomeItems: List<FreeHomeItem> = emptyList(),
    val wallpaperPlaylistUris: List<String> = emptyList(),
    val wallpaperRotationIntervalHours: Int = 2,
    val wallpaperLastChangedMs: Long = 0L,
    val autoThemeFromWallpaper: Boolean = true,
    val appLanguage: String = "SYSTEM",
    val onboardingCompleted: Boolean = false,
    val autoEcoOnBatterySaver: Boolean = true,
    val smartInsightLang: String = ""
)

