package com.example.launcher

import android.content.Context
import android.content.Intent
import android.provider.Settings
import java.util.Locale

data class SystemSettingAction(
    val id: String,
    val title: String,
    val subtitle: String,
    val action: String,
    val keywords: List<String>
)

data class ConversionResult(
    val inputLabel: String,
    val outputText: String,
    val note: String
)

object SearchEnhancer {

    private val systemSettingsActions = listOf(
        SystemSettingAction("wifi", "Wi-Fi", "Rețele wireless și conexiune", Settings.ACTION_WIFI_SETTINGS, listOf("wifi", "wi-fi", "internet", "retea", "wireless")),
        SystemSettingAction("bluetooth", "Bluetooth", "Căști, ceas și dispozitive", Settings.ACTION_BLUETOOTH_SETTINGS, listOf("bluetooth", "bt", "casti", "ceas")),
        SystemSettingAction("display", "Ecran & Luminozitate", "Refresh rate 120Hz și mod întunecat", Settings.ACTION_DISPLAY_SETTINGS, listOf("ecran", "display", "luminozitate", "120hz", "dark")),
        SystemSettingAction("sound", "Sunet & Vibrații", "Volum, tonuri și mod silențios", Settings.ACTION_SOUND_SETTINGS, listOf("sunet", "sound", "volum", "vibratii", "ringtone")),
        SystemSettingAction("battery", "Baterie", "Consum și economie energie", Settings.ACTION_BATTERY_SAVER_SETTINGS, listOf("baterie", "battery", "energie", "economie")),
        SystemSettingAction("apps", "Aplicații", "Permisiuni și manager aplicații", Settings.ACTION_APPLICATION_SETTINGS, listOf("aplicatii", "apps", "permisiuni", "dezinstalare")),
        SystemSettingAction("storage", "Stocare", "Spațiu disponibil pe telefon", Settings.ACTION_INTERNAL_STORAGE_SETTINGS, listOf("stocare", "storage", "memorie", "spatiu")),
        SystemSettingAction("location", "Locație", "GPS și servicii localizare", Settings.ACTION_LOCATION_SOURCE_SETTINGS, listOf("locatie", "gps", "location")),
        SystemSettingAction("security", "Securitate", "Amprentă și blocare ecran", Settings.ACTION_SECURITY_SETTINGS, listOf("securitate", "security", "amprenta", "parola")),
        SystemSettingAction("launcher", "Launcher implicit", "Alege VitroOS ca ecran principal", Settings.ACTION_HOME_SETTINGS, listOf("launcher", "implicit", "home", "acasa"))
    )

    fun matchSettings(query: String): List<SystemSettingAction> {
        val q = query.trim().lowercase()
        if (q.length < 2) return emptyList()
        return systemSettingsActions.filter { item ->
            item.title.lowercase().contains(q) || item.keywords.any { it.contains(q) || q.contains(it) }
        }.take(3)
    }

    fun openSettingAction(context: Context, action: String) {
        try {
            context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
            try {
                context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (_: Exception) {
            }
        }
    }

    /**
     * Inline offline unit and indicative currency converter for Global Search.
     * Example queries: "100 eur", "25 c", "70 f", "10 km", "5 kg", "100 ron", "60 min"
     */
    fun convertInlineQuery(raw: String): ConversionResult? {
        val regex = Regex("^\\s*(-?\\d+(?:[.,]\\d+)?)\\s*([a-zA-Z°]+)\\s*$")
        val match = regex.matchEntire(raw) ?: return null
        val value = match.groupValues[1].replace(",", ".").toDoubleOrNull() ?: return null
        val unit = match.groupValues[2].lowercase().trim()

        fun fmt(n: Double, decimals: Int = 2): String =
            String.format(Locale.US, "%.${decimals}f", n).trimEnd('0').trimEnd('.')

        return when (unit) {
            "eur", "euro" -> ConversionResult(
                inputLabel = "${fmt(value)} EUR",
                outputText = "${fmt(value * 4.97)} RON  •  ${fmt(value * 1.08)} USD",
                note = "Curs orientativ offline"
            )
            "usd" -> ConversionResult(
                inputLabel = "${fmt(value)} USD",
                outputText = "${fmt(value * 4.60)} RON  •  ${fmt(value * 0.92)} EUR",
                note = "Curs orientativ offline"
            )
            "ron", "lei" -> ConversionResult(
                inputLabel = "${fmt(value)} RON",
                outputText = "${fmt(value / 4.97)} EUR  •  ${fmt(value / 4.60)} USD",
                note = "Curs orientativ offline"
            )
            "gbp" -> ConversionResult(
                inputLabel = "${fmt(value)} GBP",
                outputText = "${fmt(value * 5.82)} RON  •  ${fmt(value * 1.17)} EUR",
                note = "Curs orientativ offline"
            )
            "c", "°c" -> ConversionResult(
                inputLabel = "${fmt(value)} °C",
                outputText = "${fmt(value * 9.0 / 5.0 + 32.0, 1)} °F",
                note = "Conversie temperatură"
            )
            "f", "°f" -> ConversionResult(
                inputLabel = "${fmt(value)} °F",
                outputText = "${fmt((value - 32.0) * 5.0 / 9.0, 1)} °C",
                note = "Conversie temperatură"
            )
            "km" -> ConversionResult(
                inputLabel = "${fmt(value)} km",
                outputText = "${fmt(value * 0.621371)} mi  •  ${fmt(value * 1000, 0)} m",
                note = "Conversie distanță"
            )
            "mi", "mile" -> ConversionResult(
                inputLabel = "${fmt(value)} mi",
                outputText = "${fmt(value * 1.60934)} km",
                note = "Conversie distanță"
            )
            "kg" -> ConversionResult(
                inputLabel = "${fmt(value)} kg",
                outputText = "${fmt(value * 2.20462)} lb  •  ${fmt(value * 1000, 0)} g",
                note = "Conversie masă"
            )
            "lb", "lbs" -> ConversionResult(
                inputLabel = "${fmt(value)} lb",
                outputText = "${fmt(value * 0.453592)} kg",
                note = "Conversie masă"
            )
            "min" -> ConversionResult(
                inputLabel = "${fmt(value, 0)} min",
                outputText = "${fmt(value / 60.0)} ore  •  ${fmt(value * 60.0, 0)} sec",
                note = "Conversie timp"
            )
            else -> null
        }
    }
}
