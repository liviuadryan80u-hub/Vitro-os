package com.example.launcher

import android.content.Context
import android.net.Uri
import com.example.data.DailyThemeConfig
import com.example.data.GestureMapping
import com.example.data.LauncherSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class VitroBackupPayload(
    val settings: LauncherSettings?,
    val dailyThemes: List<DailyThemeConfig>,
    val gestures: List<GestureMapping>,
    val focusProfile: FocusProfile,
    val notes: List<QuickNoteItem>,
    val useDynamicPalette: Boolean,
    val dynamicAccentHex: String
)

/**
 * Exports and imports VitroOS configuration as JSON via Android Storage Access Framework (SAF).
 * Zero storage permissions required. Never exports secrets or auth tokens.
 */
object BackupManager {

    suspend fun exportToUri(
        context: Context,
        uri: Uri,
        settings: LauncherSettings,
        dailyThemes: List<DailyThemeConfig>,
        gestures: List<GestureMapping>,
        extras: VitroExtrasState
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val root = JSONObject().apply {
                put("version", "1.2")
                put("exportedAtMs", System.currentTimeMillis())
                put(
                    "settings",
                    JSONObject().apply {
                        put("themeMode", settings.themeMode)
                        put("activeIconStyle", settings.activeIconStyle)
                        put("gridColumns", settings.gridColumns)
                        put("gridRows", settings.gridRows)
                        put("iconScale", settings.iconScale)
                        put("batterySaverGlass", settings.batterySaverGlass)
                        put("autoDailyTheme", settings.autoDailyTheme)
                        put("showNotificationBadges", settings.showNotificationBadges)
                        put("showSmartWidgets", settings.showSmartWidgets)
                        put("showHomeLabels", settings.showHomeLabels)
                        put("showSearchBar", settings.showSearchBar)
                        put("dockPackages", JSONArray(settings.dockPackages))
                        put("pinnedPackages", JSONArray(settings.pinnedPackages))
                    }
                )
                put(
                    "dailyThemes",
                    JSONArray().apply {
                        dailyThemes.forEach { t ->
                            put(
                                JSONObject().apply {
                                    put("dayOfWeek", t.dayOfWeek)
                                    put("title", t.title)
                                    put("accentHex", t.accentHex)
                                    put("glassOpacity", t.glassOpacity)
                                    put("blurIntensity", t.blurIntensity)
                                    put("backdropPreset", t.backdropPreset)
                                }
                            )
                        }
                    }
                )
                put(
                    "gestures",
                    JSONArray().apply {
                        gestures.forEach { g ->
                            put(
                                JSONObject().apply {
                                    put("trigger", g.trigger)
                                    put("action", g.action)
                                    put("enabled", g.enabled)
                                }
                            )
                        }
                    }
                )
                put("focusProfile", extras.focusProfile.name)
                put("useDynamicPalette", extras.useDynamicWallpaperPalette)
                put("dynamicAccentHex", extras.dynamicAccentHex)
                put(
                    "notes",
                    JSONArray().apply {
                        extras.notes.forEach { n ->
                            put(
                                JSONObject().apply {
                                    put("id", n.id)
                                    put("text", n.text)
                                    put("completed", n.completed)
                                    put("createdAtMs", n.createdAtMs)
                                }
                            )
                        }
                    }
                )
            }
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(root.toString(2).toByteArray(Charsets.UTF_8))
            } ?: return@withContext Result.failure(IllegalStateException("Nu s-a putut deschide fișierul pentru salvare."))
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun importFromUri(context: Context, uri: Uri, baseSettings: LauncherSettings): Result<VitroBackupPayload> =
        withContext(Dispatchers.IO) {
            try {
                val raw = context.contentResolver.openInputStream(uri)?.use { input ->
                    input.bufferedReader(Charsets.UTF_8).readText()
                } ?: return@withContext Result.failure(IllegalStateException("Nu s-a putut citi fișierul."))
                val root = JSONObject(raw)

                val settingsObj = root.optJSONObject("settings")
                val restoredSettings = settingsObj?.let { s ->
                    baseSettings.copy(
                        themeMode = s.optString("themeMode", baseSettings.themeMode),
                        activeIconStyle = s.optString("activeIconStyle", baseSettings.activeIconStyle),
                        gridColumns = s.optLong("gridColumns", baseSettings.gridColumns).coerceIn(3L, 6L),
                        gridRows = s.optLong("gridRows", baseSettings.gridRows).coerceIn(5L, 6L),
                        iconScale = s.optDouble("iconScale", baseSettings.iconScale).coerceIn(0.75, 1.30),
                        batterySaverGlass = s.optBoolean("batterySaverGlass", baseSettings.batterySaverGlass),
                        autoDailyTheme = s.optBoolean("autoDailyTheme", baseSettings.autoDailyTheme),
                        showNotificationBadges = s.optBoolean("showNotificationBadges", baseSettings.showNotificationBadges),
                        showSmartWidgets = s.optBoolean("showSmartWidgets", baseSettings.showSmartWidgets),
                        showHomeLabels = s.optBoolean("showHomeLabels", baseSettings.showHomeLabels),
                        showSearchBar = s.optBoolean("showSearchBar", baseSettings.showSearchBar),
                        dockPackages = s.optJSONArray("dockPackages")?.toStringList() ?: baseSettings.dockPackages,
                        pinnedPackages = s.optJSONArray("pinnedPackages")?.toStringList() ?: baseSettings.pinnedPackages
                    )
                }

                val themes = buildList {
                    val arr = root.optJSONArray("dailyThemes")
                    if (arr != null) {
                        for (i in 0 until arr.length()) {
                            val t = arr.optJSONObject(i) ?: continue
                            add(
                                DailyThemeConfig(
                                    dayOfWeek = t.optString("dayOfWeek"),
                                    title = t.optString("title", "Glass"),
                                    accentHex = t.optString("accentHex", "#38BDF8"),
                                    glassOpacity = t.optDouble("glassOpacity", 0.36).coerceIn(0.1, 0.9),
                                    blurIntensity = t.optLong("blurIntensity", 18L).coerceIn(0L, 32L),
                                    backdropPreset = t.optString("backdropPreset", "AUTO")
                                )
                            )
                        }
                    }
                }

                val gestures = buildList {
                    val arr = root.optJSONArray("gestures")
                    if (arr != null) {
                        for (i in 0 until arr.length()) {
                            val g = arr.optJSONObject(i) ?: continue
                            add(
                                GestureMapping(
                                    trigger = g.optString("trigger"),
                                    action = g.optString("action", "NONE"),
                                    enabled = g.optBoolean("enabled", true)
                                )
                            )
                        }
                    }
                }

                val notes = buildList {
                    val arr = root.optJSONArray("notes")
                    if (arr != null) {
                        for (i in 0 until arr.length()) {
                            val n = arr.optJSONObject(i) ?: continue
                            val text = n.optString("text").trim()
                            if (text.isNotBlank()) {
                                add(
                                    QuickNoteItem(
                                        id = n.optString("id", "imp_$i"),
                                        text = text.take(160),
                                        completed = n.optBoolean("completed", false),
                                        createdAtMs = n.optLong("createdAtMs", System.currentTimeMillis())
                                    )
                                )
                            }
                        }
                    }
                }

                Result.success(
                    VitroBackupPayload(
                        settings = restoredSettings,
                        dailyThemes = themes,
                        gestures = gestures,
                        focusProfile = FocusProfile.fromRaw(root.optString("focusProfile")),
                        notes = notes,
                        useDynamicPalette = root.optBoolean("useDynamicPalette", false),
                        dynamicAccentHex = root.optString("dynamicAccentHex", "")
                    )
                )
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private fun JSONArray.toStringList(): List<String> = buildList {
        for (i in 0 until length()) {
            val v = optString(i)
            if (v.isNotBlank()) add(v)
        }
    }
}
