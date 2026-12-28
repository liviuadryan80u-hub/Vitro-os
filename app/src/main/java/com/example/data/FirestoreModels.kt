package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ThemeMode(val labelRo: String) {
    ADAPTIVE("Adaptiv"),
    DAY("Zi Luminos"),
    NIGHT("Noapte Obsidian");

    companion object {
        fun fromRaw(raw: String): ThemeMode = entries.firstOrNull { it.name == raw } ?: ADAPTIVE
    }
}

enum class IconStyle(val labelRo: String) {
    LIQUID_GLASS("Liquid Glass Color"),
    FROSTED_MONO("Clear Glass (Mono)"),
    VIVID_SQUIRCLE("Clasic (Default)"),
    MINIMAL_OUTLINE("Contur Minimal");

    companion object {
        fun fromRaw(raw: String): IconStyle = entries.firstOrNull { it.name == raw } ?: LIQUID_GLASS
    }
}

enum class BackdropPreset(val labelRo: String) {
    AUTO("Auto zi/noapte"),
    AURORA_DAY("Aurora Zi"),
    OBSIDIAN_NIGHT("Obsidian Noapte"),
    CUSTOM("Foto personală");

    companion object {
        fun fromRaw(raw: String): BackdropPreset = entries.firstOrNull { it.name == raw } ?: AUTO
    }
}

enum class GestureTrigger(val labelRo: String) {
    SWIPE_UP("Glisare în sus"),
    SWIPE_DOWN("Glisare în jos"),
    DOUBLE_TAP("Dublă atingere"),
    PINCH_IN("Ciupire ecran"),
    TWO_FINGER_SWIPE_UP("Glisare 2 degete sus");

    companion object {
        fun fromRaw(raw: String): GestureTrigger = entries.firstOrNull { it.name == raw } ?: SWIPE_UP
    }
}

enum class GestureAction(val labelRo: String) {
    OPEN_DRAWER("Deschide sertarul"),
    GLOBAL_SEARCH("Căutare globală"),
    OPEN_VAULT("Seif privat (biometric)"),
    THEME_STUDIO("Studio teme & setări"),
    AI_ORGANIZE("Optimizează cu Gemini AI"),
    LOCAL_SORT("Sortare locală rapidă"),
    TOGGLE_NIGHT("Comută zi / noapte"),
    NONE("Nicio acțiune");

    companion object {
        fun fromRaw(raw: String): GestureAction = entries.firstOrNull { it.name == raw } ?: OPEN_DRAWER
    }
}

enum class FolderSource {
    MANUAL,
    LOCAL,
    GEMINI_AI;

    companion object {
        fun fromRaw(raw: String): FolderSource = entries.firstOrNull { it.name == raw } ?: MANUAL
    }
}

@Keep
@IgnoreExtraProperties
data class LauncherSettings(
    @DocumentId val id: String = "profile",
    val userId: String = "",
    val themeMode: String = ThemeMode.ADAPTIVE.name,
    val activeIconStyle: String = IconStyle.LIQUID_GLASS.name,
    val iconPackPackage: String = "",
    val gridColumns: Long = 4L,
    val gridRows: Long = 6L,
    val iconScale: Double = 1.0,
    val batterySaverGlass: Boolean = false,
    val autoDailyTheme: Boolean = true,
    val showNotificationBadges: Boolean = true,
    val showSmartWidgets: Boolean = true,
    val showHomeLabels: Boolean = true,
    val showSearchBar: Boolean = true,
    val dockPackages: List<String> = emptyList(),
    val pinnedPackages: List<String> = emptyList(),
    val customWallpaperUri: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DailyThemeConfig(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dayOfWeek: String = "MONDAY",
    val title: String = "Glacial Start",
    val accentHex: String = "#38BDF8",
    val glassOpacity: Double = 0.42,
    val blurIntensity: Long = 18L,
    val backdropPreset: String = BackdropPreset.AUTO.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GestureMapping(
    @DocumentId val id: String = "",
    val userId: String = "",
    val trigger: String = GestureTrigger.SWIPE_UP.name,
    val action: String = GestureAction.OPEN_DRAWER.name,
    val enabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppFolder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val packages: List<String> = emptyList(),
    val source: String = FolderSource.MANUAL.name,
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VaultConfig(
    @DocumentId val id: String = "config",
    val userId: String = "",
    val hiddenPackages: List<String> = emptyList(),
    val lockedPackages: List<String> = emptyList(),
    val requireBiometric: Boolean = true,
    val autoLockSeconds: Long = 60L,
    val disguiseIcon: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SmartInsight(
    @DocumentId val id: String = "latest",
    val userId: String = "",
    val headline: String = "",
    val summary: String = "",
    val focusTip: String = "",
    val recommendedPackages: List<String> = emptyList(),
    val suggestedWidgetTitle: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object VitroDefaults {
    val dailyThemes = listOf(
        DailyThemeConfig("MONDAY", "", "MONDAY", "Glacial Focus", "#38BDF8", 0.42, 18L, "AUTO"),
        DailyThemeConfig("TUESDAY", "", "TUESDAY", "Cobalt Prism", "#60A5FA", 0.44, 18L, "AUTO"),
        DailyThemeConfig("WEDNESDAY", "", "WEDNESDAY", "Aqua Horizon", "#22D3EE", 0.40, 20L, "AUTO"),
        DailyThemeConfig("THURSDAY", "", "THURSDAY", "Indigo Mist", "#818CF8", 0.46, 18L, "AUTO"),
        DailyThemeConfig("FRIDAY", "", "FRIDAY", "Aurora Pulse", "#34D399", 0.42, 20L, "AUTO"),
        DailyThemeConfig("SATURDAY", "", "SATURDAY", "Opal Sunset", "#FB7185", 0.38, 16L, "AUTO"),
        DailyThemeConfig("SUNDAY", "", "SUNDAY", "Amber Calm", "#FBBF24", 0.40, 14L, "AUTO")
    )

    val dayLabelsRo = mapOf(
        "MONDAY" to "Luni",
        "TUESDAY" to "Marți",
        "WEDNESDAY" to "Miercuri",
        "THURSDAY" to "Joi",
        "FRIDAY" to "Vineri",
        "SATURDAY" to "Sâmbătă",
        "SUNDAY" to "Duminică"
    )

    val gestures = listOf(
        GestureMapping("SWIPE_UP", "", GestureTrigger.SWIPE_UP.name, GestureAction.OPEN_DRAWER.name, true),
        GestureMapping("SWIPE_DOWN", "", GestureTrigger.SWIPE_DOWN.name, GestureAction.GLOBAL_SEARCH.name, true),
        GestureMapping("DOUBLE_TAP", "", GestureTrigger.DOUBLE_TAP.name, GestureAction.TOGGLE_NIGHT.name, true),
        GestureMapping("PINCH_IN", "", GestureTrigger.PINCH_IN.name, GestureAction.THEME_STUDIO.name, true),
        GestureMapping("TWO_FINGER_SWIPE_UP", "", GestureTrigger.TWO_FINGER_SWIPE_UP.name, GestureAction.OPEN_VAULT.name, true)
    )
}
