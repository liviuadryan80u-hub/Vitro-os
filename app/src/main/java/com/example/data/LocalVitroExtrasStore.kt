package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.launcher.CountdownEvent
import com.example.launcher.DEFAULT_HOME_BLOCK_ORDER
import com.example.launcher.FocusProfile
import com.example.launcher.FreeHomeItem
import com.example.launcher.HomeItemKind
import com.example.launcher.QuickNoteItem
import com.example.launcher.VitroExtrasState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

const val MAX_NATIVE_WIDGETS = 16
const val MAX_HOME_NATIVE_WIDGETS = 8

private val Context.vitroExtrasDataStore by preferencesDataStore(name = "vitro_extras_v12")

/**
 * Local DataStore for VitroOS v1.2–v1.4 features: Focus Profiles, Quick Notes/Todos,
 * pinned Home folders, optional discreet Vault PIN, dynamic wallpaper accent,
 * native AppWidget IDs/heights/Home placement, custom app labels, folder colors,
 * Home page titles, countdown events, One-Hand Mode, Glass Pill, haptics, and auto Drive mode.
 */
class LocalVitroExtrasStore(private val context: Context) {

    private val keyFocusProfile = stringPreferencesKey("focus_profile")
    private val keyNotesJson = stringPreferencesKey("quick_notes_json")
    private val keyPinnedFolders = stringPreferencesKey("pinned_folders_json")
    private val keySecretVaultCode = stringPreferencesKey("secret_vault_code")
    private val keyFailedAttempts = intPreferencesKey("failed_vault_attempts")
    private val keyUseDynamicPalette = booleanPreferencesKey("use_dynamic_palette")
    private val keyDynamicAccentHex = stringPreferencesKey("dynamic_accent_hex")
    private val keyNativeWidgets = stringPreferencesKey("native_widget_ids_json")
    private val keyNativeWidgetsHome = stringPreferencesKey("native_widget_home_ids_json")
    private val keyNativeWidgetHeights = stringPreferencesKey("native_widget_heights_json")
    private val keyCustomAppLabels = stringPreferencesKey("custom_app_labels_json")
    private val keyFolderColors = stringPreferencesKey("folder_accent_hexes_json")
    private val keyPageTitles = stringPreferencesKey("page_titles_json")
    private val keyCountdowns = stringPreferencesKey("countdowns_json")
    private val keyOneHandMode = booleanPreferencesKey("one_hand_mode")
    private val keyShowGlassPill = booleanPreferencesKey("show_glass_pill")
    private val keyHapticsEnabled = booleanPreferencesKey("haptics_enabled")
    private val keyAutoDriveBluetooth = booleanPreferencesKey("auto_drive_bluetooth")
    private val keyPersonalGeminiApiKey = stringPreferencesKey("personal_gemini_api_key_local")
    private val keyHomeBlockOrder = stringPreferencesKey("home_block_order_json")
    private val keyHomeBlockScales = stringPreferencesKey("home_block_scales_json")
    private val keyClockAlignment = stringPreferencesKey("clock_alignment")
    private val keyHomeRowsPageOne = intPreferencesKey("home_rows_page_one")
    private val keyHomeGridSlots = stringPreferencesKey("home_grid_slots_json")
    private val keyHomePageCount = intPreferencesKey("home_page_count")
    private val keyHomeLayoutLocked = booleanPreferencesKey("home_layout_locked")
    private val keyWallpaperDimAlpha = floatPreferencesKey("wallpaper_dim_alpha")
    private val keyCustomWallpaperIsDark = booleanPreferencesKey("custom_wallpaper_is_dark")
    private val keyFreeHomeItems = stringPreferencesKey("free_home_items_json")
    private val keyWallpaperPlaylist = stringPreferencesKey("wallpaper_playlist_uris_json")
    private val keyWallpaperIntervalHours = intPreferencesKey("wallpaper_rotation_interval_hours")
    private val keyWallpaperLastChangedMs = longPreferencesKey("wallpaper_last_changed_ms")
    private val keyAutoThemeFromWallpaper = booleanPreferencesKey("auto_theme_from_wallpaper")
    private val keyAppLanguage = stringPreferencesKey("app_language_code")
    private val keyOnboardingCompleted = booleanPreferencesKey("onboarding_completed_v19")
    private val keyAutoEcoOnBatterySaver = booleanPreferencesKey("auto_eco_battery_saver")
    private val keySmartInsightLang = stringPreferencesKey("smart_insight_lang")

    val extrasFlow: Flow<VitroExtrasState> = context.vitroExtrasDataStore.data.map { prefs ->
        VitroExtrasState(
            focusProfile = FocusProfile.fromRaw(prefs[keyFocusProfile].orEmpty()),
            notes = parseNotes(prefs[keyNotesJson].orEmpty()),
            pinnedFolderIds = parseStringList(prefs[keyPinnedFolders].orEmpty()),
            secretVaultCode = prefs[keySecretVaultCode].orEmpty(),
            failedVaultAttempts = prefs[keyFailedAttempts] ?: 0,
            useDynamicWallpaperPalette = prefs[keyUseDynamicPalette] ?: false,
            dynamicAccentHex = prefs[keyDynamicAccentHex].orEmpty(),
            nativeWidgetIds = parseIntList(prefs[keyNativeWidgets].orEmpty()),
            nativeWidgetIdsOnHome = parseIntList(prefs[keyNativeWidgetsHome].orEmpty()),
            nativeWidgetHeights = parseIntMap(prefs[keyNativeWidgetHeights].orEmpty()),
            customAppLabels = parseStringMap(prefs[keyCustomAppLabels].orEmpty()),
            folderAccentHexes = parseStringMap(prefs[keyFolderColors].orEmpty()),
            pageTitles = parseIntStringMap(prefs[keyPageTitles].orEmpty()),
            countdowns = parseCountdowns(prefs[keyCountdowns].orEmpty()),
            oneHandMode = prefs[keyOneHandMode] ?: false,
            showGlassPill = prefs[keyShowGlassPill] ?: true,
            hapticsEnabled = prefs[keyHapticsEnabled] ?: true,
            autoDriveBluetooth = prefs[keyAutoDriveBluetooth] ?: false,
            personalGeminiApiKey = prefs[keyPersonalGeminiApiKey].orEmpty(),
            homeBlockOrder = normalizeHomeOrder(parseStringList(prefs[keyHomeBlockOrder].orEmpty())),
            homeBlockScales = parseFloatMap(prefs[keyHomeBlockScales].orEmpty()),
            clockAlignment = prefs[keyClockAlignment].orEmpty().ifBlank { "START" },
            homeRowsPageOne = (prefs[keyHomeRowsPageOne] ?: 2).coerceIn(1, 5),
            homeGridSlots = parseHomeGridSlots(prefs[keyHomeGridSlots].orEmpty()),
            homePageCount = (prefs[keyHomePageCount] ?: 2).coerceIn(1, 5),
            homeLayoutLocked = prefs[keyHomeLayoutLocked] ?: false,
            wallpaperDimAlpha = (prefs[keyWallpaperDimAlpha] ?: 0.24f).coerceIn(0f, 0.65f),
            customWallpaperIsDark = prefs[keyCustomWallpaperIsDark] ?: true,
            freeHomeItems = parseFreeHomeItems(prefs[keyFreeHomeItems].orEmpty()),
            wallpaperPlaylistUris = parseStringList(prefs[keyWallpaperPlaylist].orEmpty()),
            wallpaperRotationIntervalHours = (prefs[keyWallpaperIntervalHours] ?: 2).coerceIn(0, 24),
            wallpaperLastChangedMs = prefs[keyWallpaperLastChangedMs] ?: 0L,
            autoThemeFromWallpaper = prefs[keyAutoThemeFromWallpaper] ?: true,
            appLanguage = prefs[keyAppLanguage].orEmpty().ifBlank { "SYSTEM" },
            onboardingCompleted = prefs[keyOnboardingCompleted] ?: false,
            autoEcoOnBatterySaver = prefs[keyAutoEcoOnBatterySaver] ?: true,
            smartInsightLang = prefs[keySmartInsightLang].orEmpty()
        )
    }

    suspend fun setAppLanguage(code: String) {
        val safe = if (code in listOf("SYSTEM", "RO", "EN", "ES", "FR", "DE", "IT")) code else "SYSTEM"
        context.vitroExtrasDataStore.edit { it[keyAppLanguage] = safe }
    }

    suspend fun setSmartInsightLang(langCode: String) {
        val clean = langCode.trim().uppercase().take(8)
        context.vitroExtrasDataStore.edit { it[keySmartInsightLang] = clean }
    }

    suspend fun setOnboardingCompleted(done: Boolean) {
        context.vitroExtrasDataStore.edit { it[keyOnboardingCompleted] = done }
    }

    suspend fun setAutoEcoOnBatterySaver(enabled: Boolean) {
        context.vitroExtrasDataStore.edit { it[keyAutoEcoOnBatterySaver] = enabled }
    }

    suspend fun setFocusProfile(profile: FocusProfile) {
        context.vitroExtrasDataStore.edit { it[keyFocusProfile] = profile.name }
    }

    suspend fun addNote(text: String) {
        val clean = text.trim().take(160)
        if (clean.isBlank()) return
        context.vitroExtrasDataStore.edit { prefs ->
            val current = parseNotes(prefs[keyNotesJson].orEmpty()).toMutableList()
            current.add(0, QuickNoteItem("note_${System.currentTimeMillis()}", clean, false, System.currentTimeMillis()))
            prefs[keyNotesJson] = serializeNotes(current.take(40))
        }
    }

    suspend fun toggleNote(noteId: String) {
        context.vitroExtrasDataStore.edit { prefs ->
            val updated = parseNotes(prefs[keyNotesJson].orEmpty()).map {
                if (it.id == noteId) it.copy(completed = !it.completed) else it
            }
            prefs[keyNotesJson] = serializeNotes(updated)
        }
    }

    suspend fun deleteNote(noteId: String) {
        context.vitroExtrasDataStore.edit { prefs ->
            val updated = parseNotes(prefs[keyNotesJson].orEmpty()).filterNot { it.id == noteId }
            prefs[keyNotesJson] = serializeNotes(updated)
        }
    }

    suspend fun replaceNotes(notes: List<QuickNoteItem>) {
        context.vitroExtrasDataStore.edit { it[keyNotesJson] = serializeNotes(notes.take(40)) }
    }

    suspend fun togglePinnedFolder(folderId: String) {
        context.vitroExtrasDataStore.edit { prefs ->
            val list = parseStringList(prefs[keyPinnedFolders].orEmpty()).toMutableList()
            if (folderId in list) list.remove(folderId) else {
                if (list.size >= 8) list.removeAt(0)
                list.add(folderId)
            }
            prefs[keyPinnedFolders] = JSONArray(list).toString()
        }
    }

    suspend fun removePinnedFolder(folderId: String) {
        context.vitroExtrasDataStore.edit { prefs ->
            val list = parseStringList(prefs[keyPinnedFolders].orEmpty()).filterNot { it == folderId }
            prefs[keyPinnedFolders] = JSONArray(list).toString()
        }
    }

    suspend fun setSecretVaultCode(code: String) {
        val clean = code.filter { it.isDigit() }.take(6)
        context.vitroExtrasDataStore.edit { prefs ->
            prefs[keySecretVaultCode] = clean
            prefs[keyFailedAttempts] = 0
        }
    }

    suspend fun incrementFailedVaultAttempts() {
        context.vitroExtrasDataStore.edit { prefs ->
            prefs[keyFailedAttempts] = (prefs[keyFailedAttempts] ?: 0) + 1
        }
    }

    suspend fun resetFailedVaultAttempts() {
        context.vitroExtrasDataStore.edit { it[keyFailedAttempts] = 0 }
    }

    suspend fun setDynamicPalette(enabled: Boolean, accentHex: String? = null) {
        context.vitroExtrasDataStore.edit { prefs ->
            prefs[keyUseDynamicPalette] = enabled
            if (accentHex != null && Regex("^#[0-9A-Fa-f]{6}$").matches(accentHex)) {
                prefs[keyDynamicAccentHex] = accentHex
            }
        }
    }

    suspend fun addNativeWidgetId(widgetId: Int) {
        context.vitroExtrasDataStore.edit { prefs ->
            val list = parseIntList(prefs[keyNativeWidgets].orEmpty()).toMutableList()
            if (widgetId !in list) list.add(widgetId)
            prefs[keyNativeWidgets] = JSONArray(list.take(MAX_NATIVE_WIDGETS)).toString()
        }
    }

    suspend fun removeNativeWidgetId(widgetId: Int) {
        context.vitroExtrasDataStore.edit { prefs ->
            val list = parseIntList(prefs[keyNativeWidgets].orEmpty()).filterNot { it == widgetId }
            val homeList = parseIntList(prefs[keyNativeWidgetsHome].orEmpty()).filterNot { it == widgetId }
            val heights = parseIntMap(prefs[keyNativeWidgetHeights].orEmpty()).toMutableMap().apply { remove(widgetId) }
            prefs[keyNativeWidgets] = JSONArray(list).toString()
            prefs[keyNativeWidgetsHome] = JSONArray(homeList).toString()
            prefs[keyNativeWidgetHeights] = serializeIntMap(heights)
        }
    }

    suspend fun toggleWidgetOnHome(widgetId: Int): Boolean {
        var added = false
        context.vitroExtrasDataStore.edit { prefs ->
            val homeList = parseIntList(prefs[keyNativeWidgetsHome].orEmpty()).toMutableList()
            if (widgetId in homeList) {
                homeList.remove(widgetId)
                added = false
            } else if (homeList.size < MAX_HOME_NATIVE_WIDGETS) {
                homeList.add(widgetId)
                added = true
            }
            prefs[keyNativeWidgetsHome] = JSONArray(homeList).toString()
        }
        return added
    }

    suspend fun resizeNativeWidget(widgetId: Int, deltaDp: Int) {
        context.vitroExtrasDataStore.edit { prefs ->
            val map = parseIntMap(prefs[keyNativeWidgetHeights].orEmpty()).toMutableMap()
            val cur = map[widgetId] ?: 140
            map[widgetId] = (cur + deltaDp).coerceIn(84, 380)
            prefs[keyNativeWidgetHeights] = serializeIntMap(map)
        }
    }

    suspend fun setNativeWidgetHeight(widgetId: Int, heightDp: Int) {
        context.vitroExtrasDataStore.edit { prefs ->
            val map = parseIntMap(prefs[keyNativeWidgetHeights].orEmpty()).toMutableMap()
            map[widgetId] = heightDp.coerceIn(84, 380)
            prefs[keyNativeWidgetHeights] = serializeIntMap(map)
        }
    }

    suspend fun setCustomAppLabel(packageName: String, customLabel: String) {
        val clean = customLabel.trim().take(28)
        context.vitroExtrasDataStore.edit { prefs ->
            val map = parseStringMap(prefs[keyCustomAppLabels].orEmpty()).toMutableMap()
            if (clean.isBlank()) map.remove(packageName) else map[packageName] = clean
            prefs[keyCustomAppLabels] = JSONObject(map as Map<*, *>).toString()
        }
    }

    suspend fun setFolderAccentHex(folderId: String, hex: String) {
        context.vitroExtrasDataStore.edit { prefs ->
            val map = parseStringMap(prefs[keyFolderColors].orEmpty()).toMutableMap()
            if (Regex("^#[0-9A-Fa-f]{6}$").matches(hex)) map[folderId] = hex else map.remove(folderId)
            prefs[keyFolderColors] = JSONObject(map as Map<*, *>).toString()
        }
    }

    suspend fun setPageTitle(pageIndex: Int, title: String) {
        val clean = title.trim().take(28)
        context.vitroExtrasDataStore.edit { prefs ->
            val map = parseIntStringMap(prefs[keyPageTitles].orEmpty()).toMutableMap()
            if (clean.isBlank()) map.remove(pageIndex) else map[pageIndex] = clean
            prefs[keyPageTitles] = serializeIntStringMap(map)
        }
    }

    suspend fun addCountdown(title: String, daysFromNow: Int) {
        val clean = title.trim().take(36)
        if (clean.isBlank() || daysFromNow <= 0) return
        val target = System.currentTimeMillis() + daysFromNow.toLong() * 86_400_000L
        context.vitroExtrasDataStore.edit { prefs ->
            val list = parseCountdowns(prefs[keyCountdowns].orEmpty()).toMutableList()
            list.add(0, CountdownEvent("cd_${System.currentTimeMillis()}", clean, target))
            prefs[keyCountdowns] = serializeCountdowns(list.take(6))
        }
    }

    suspend fun deleteCountdown(id: String) {
        context.vitroExtrasDataStore.edit { prefs ->
            val list = parseCountdowns(prefs[keyCountdowns].orEmpty()).filterNot { it.id == id }
            prefs[keyCountdowns] = serializeCountdowns(list)
        }
    }

    suspend fun setOneHandMode(enabled: Boolean) {
        context.vitroExtrasDataStore.edit { it[keyOneHandMode] = enabled }
    }

    suspend fun setShowGlassPill(enabled: Boolean) {
        context.vitroExtrasDataStore.edit { it[keyShowGlassPill] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.vitroExtrasDataStore.edit { it[keyHapticsEnabled] = enabled }
    }

    suspend fun setAutoDriveBluetooth(enabled: Boolean) {
        context.vitroExtrasDataStore.edit { it[keyAutoDriveBluetooth] = enabled }
    }

    suspend fun setPersonalGeminiApiKey(apiKey: String) {
        val clean = apiKey.trim().take(256)
        context.vitroExtrasDataStore.edit { prefs ->
            if (clean.isBlank()) prefs.remove(keyPersonalGeminiApiKey) else prefs[keyPersonalGeminiApiKey] = clean
        }
    }

    suspend fun setHomeBlockOrder(order: List<String>) {
        val normalized = normalizeHomeOrder(order)
        context.vitroExtrasDataStore.edit { it[keyHomeBlockOrder] = JSONArray(normalized).toString() }
    }

    suspend fun setHomeBlockScale(blockId: String, scale: Float) {
        val clamped = scale.coerceIn(0.75f, 1.30f)
        context.vitroExtrasDataStore.edit { prefs ->
            val map = parseFloatMap(prefs[keyHomeBlockScales].orEmpty()).toMutableMap()
            map[blockId] = clamped
            prefs[keyHomeBlockScales] = serializeFloatMap(map)
        }
    }

    suspend fun setClockAlignment(alignment: String) {
        val safe = if (alignment in listOf("START", "CENTER", "END")) alignment else "START"
        context.vitroExtrasDataStore.edit { it[keyClockAlignment] = safe }
    }

    suspend fun setHomeRowsPageOne(rows: Int) {
        context.vitroExtrasDataStore.edit { it[keyHomeRowsPageOne] = rows.coerceIn(1, 5) }
    }

    suspend fun setHomeGridSlots(slots: Map<Int, List<String>>) {
        context.vitroExtrasDataStore.edit { it[keyHomeGridSlots] = serializeHomeGridSlots(slots) }
    }

    suspend fun setHomePageCount(count: Int) {
        context.vitroExtrasDataStore.edit { it[keyHomePageCount] = count.coerceIn(1, 5) }
    }

    suspend fun setHomeLayoutLocked(locked: Boolean) {
        context.vitroExtrasDataStore.edit { it[keyHomeLayoutLocked] = locked }
    }

    suspend fun setWallpaperDimAlpha(alpha: Float) {
        context.vitroExtrasDataStore.edit { it[keyWallpaperDimAlpha] = alpha.coerceIn(0f, 0.65f) }
    }

    suspend fun setCustomWallpaperIsDark(isDark: Boolean) {
        context.vitroExtrasDataStore.edit { it[keyCustomWallpaperIsDark] = isDark }
    }

    suspend fun setFreeHomeItems(items: List<FreeHomeItem>) {
        context.vitroExtrasDataStore.edit { prefs ->
            prefs[keyFreeHomeItems] = serializeFreeHomeItems(items)
        }
    }

    suspend fun setWallpaperPlaylistUris(uris: List<String>) {
        context.vitroExtrasDataStore.edit { prefs ->
            prefs[keyWallpaperPlaylist] = JSONArray(uris.distinct().take(24)).toString()
        }
    }

    suspend fun setWallpaperRotationIntervalHours(hours: Int) {
        context.vitroExtrasDataStore.edit { prefs ->
            prefs[keyWallpaperIntervalHours] = hours.coerceIn(0, 24)
        }
    }

    suspend fun setWallpaperLastChangedMs(tsMs: Long) {
        context.vitroExtrasDataStore.edit { prefs ->
            prefs[keyWallpaperLastChangedMs] = tsMs
        }
    }

    suspend fun setAutoThemeFromWallpaper(enabled: Boolean) {
        context.vitroExtrasDataStore.edit { prefs ->
            prefs[keyAutoThemeFromWallpaper] = enabled
        }
    }

    suspend fun resetHomeLayout() {
        context.vitroExtrasDataStore.edit { prefs ->
            prefs.remove(keyHomeBlockOrder)
            prefs.remove(keyHomeBlockScales)
            prefs.remove(keyClockAlignment)
            prefs.remove(keyHomeRowsPageOne)
            prefs.remove(keyHomeGridSlots)
            prefs.remove(keyHomePageCount)
            prefs.remove(keyHomeLayoutLocked)
            prefs.remove(keyFreeHomeItems)
        }
    }

    private fun parseFreeHomeItems(raw: String): List<FreeHomeItem> {
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").trim()
                    val key = obj.optString("key").trim()
                    val kind = HomeItemKind.entries.firstOrNull {
                        it.name == obj.optString("kind")
                    } ?: continue
                    if (id.isBlank() || key.isBlank()) continue
                    add(
                        FreeHomeItem(
                            id = id,
                            kind = kind,
                            key = key,
                            page = obj.optInt("page", 0).coerceIn(0, 4),
                            xFrac = obj.optDouble("xFrac", 0.0).toFloat().coerceIn(0f, 0.96f),
                            yFrac = obj.optDouble("yFrac", 0.0).toFloat().coerceIn(0f, 0.96f),
                            widthFrac = obj.optDouble("widthFrac", 1.0).toFloat().coerceIn(0.18f, 1.0f),
                            scale = obj.optDouble("scale", 1.0).toFloat().coerceIn(0.65f, 1.75f),
                            zOrder = obj.optInt("zOrder", 0)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun serializeFreeHomeItems(items: List<FreeHomeItem>): String = JSONArray().apply {
        items.forEach { item ->
            put(JSONObject().apply {
                put("id", item.id)
                put("kind", item.kind.name)
                put("key", item.key)
                put("page", item.page)
                put("xFrac", item.xFrac.toDouble())
                put("yFrac", item.yFrac.toDouble())
                put("widthFrac", item.widthFrac.toDouble())
                put("scale", item.scale.toDouble())
                put("zOrder", item.zOrder)
            })
        }
    }.toString()

    private fun parseHomeGridSlots(raw: String): Map<Int, List<String>> {
        if (raw.isBlank()) return emptyMap()
        return try {
            val obj = JSONObject(raw)
            val result = mutableMapOf<Int, List<String>>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val page = k.toIntOrNull() ?: continue
                val arr = obj.optJSONArray(k) ?: continue
                val list = buildList {
                    for (i in 0 until arr.length()) {
                        add(arr.optString(i, ""))
                    }
                }
                result[page] = list
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun serializeHomeGridSlots(slots: Map<Int, List<String>>): String = JSONObject().apply {
        slots.forEach { (page, list) ->
            put(page.toString(), JSONArray().apply {
                list.forEach { put(it) }
            })
        }
    }.toString()

    private fun normalizeHomeOrder(raw: List<String>): List<String> {
        val valid = raw.filter { it in DEFAULT_HOME_BLOCK_ORDER }.distinct()
        return (valid + DEFAULT_HOME_BLOCK_ORDER.filterNot { it in valid })
    }

    private fun parseFloatMap(raw: String): Map<String, Float> {
        if (raw.isBlank()) return emptyMap()
        return try {
            val obj = JSONObject(raw)
            val result = mutableMapOf<String, Float>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = obj.optDouble(k, 1.0).toFloat()
                if (v in 0.5f..1.6f) result[k] = v
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun serializeFloatMap(map: Map<String, Float>): String = JSONObject().apply {
        map.forEach { (k, v) -> put(k, v.toDouble()) }
    }.toString()

    private fun parseNotes(raw: String): List<QuickNoteItem> {
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val text = obj.optString("text").trim()
                    if (text.isBlank()) continue
                    add(QuickNoteItem(obj.optString("id", "note_$i"), text, obj.optBoolean("completed", false), obj.optLong("createdAtMs", 0L)))
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun serializeNotes(notes: List<QuickNoteItem>): String = JSONArray().apply {
        notes.forEach { n ->
            put(JSONObject().apply {
                put("id", n.id)
                put("text", n.text)
                put("completed", n.completed)
                put("createdAtMs", n.createdAtMs)
            })
        }
    }.toString()

    private fun parseCountdowns(raw: String): List<CountdownEvent> {
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val title = obj.optString("title").trim()
                    if (title.isBlank()) continue
                    add(CountdownEvent(obj.optString("id", "cd_$i"), title, obj.optLong("targetDateMs", 0L)))
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun serializeCountdowns(items: List<CountdownEvent>): String = JSONArray().apply {
        items.forEach { c ->
            put(JSONObject().apply {
                put("id", c.id)
                put("title", c.title)
                put("targetDateMs", c.targetDateMs)
            })
        }
    }.toString()

    private fun parseStringList(raw: String): List<String> {
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val v = arr.optString(i)
                    if (v.isNotBlank()) add(v)
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun parseIntList(raw: String): List<Int> {
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) add(arr.optInt(i))
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun parseStringMap(raw: String): Map<String, String> {
        if (raw.isBlank()) return emptyMap()
        return try {
            val obj = JSONObject(raw)
            val result = mutableMapOf<String, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = obj.optString(k)
                if (v.isNotBlank()) result[k] = v
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun parseIntMap(raw: String): Map<Int, Int> {
        if (raw.isBlank()) return emptyMap()
        return try {
            val obj = JSONObject(raw)
            val result = mutableMapOf<Int, Int>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val intK = k.toIntOrNull() ?: continue
                result[intK] = obj.optInt(k)
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun serializeIntMap(map: Map<Int, Int>): String = JSONObject().apply {
        map.forEach { (k, v) -> put(k.toString(), v) }
    }.toString()

    private fun parseIntStringMap(raw: String): Map<Int, String> {
        if (raw.isBlank()) return emptyMap()
        return try {
            val obj = JSONObject(raw)
            val result = mutableMapOf<Int, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val intK = k.toIntOrNull() ?: continue
                val v = obj.optString(k)
                if (v.isNotBlank()) result[intK] = v
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun serializeIntStringMap(map: Map<Int, String>): String = JSONObject().apply {
        map.forEach { (k, v) -> put(k.toString(), v) }
    }.toString()
}
