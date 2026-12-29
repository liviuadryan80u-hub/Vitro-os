package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import java.util.Locale

enum class AppLanguage(val code: String, val label: String) {
    SYSTEM("SYSTEM", "Auto"),
    RO("RO", "Română"),
    EN("EN", "English");

    companion object {
        fun fromCode(raw: String): AppLanguage =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: SYSTEM
    }
}

@Immutable
data class VitroStrings(
    val isEnglish: Boolean,
    val settingsTitle: String,
    val swipeHint: String,
    val tabThemes: String,
    val tabIcons: String,
    val tabGestures: String,
    val tabSystem: String,
    val languageTitle: String,
    val languageSubtitle: String,
    val ecoAutoTitle: String,
    val ecoAutoSubtitle: String,
    val oneHandTitle: String,
    val oneHandSubtitle: String,
    val betaCardTitle: String,
    val onboardingReplay: String,
    val copyDiagnostics: String,
    val diagnosticsCopied: String,
    val privacyTitle: String,
    val privacyBody: String,
    val whatsNewTitle: String,
    val whatsNewBody: String,
    val welcomeTitle: String,
    val welcomeSubtitle: String,
    val stepLangStyle: String,
    val stepPermissions: String,
    val stepReady: String,
    val next: String,
    val back: String,
    val skip: String,
    val getStarted: String,
    val optionalNote: String,
    val defaultLauncherLabel: String,
    val notifAccessLabel: String,
    val usageAccessLabel: String,
    val activeBadge: String,
    val enableBadge: String,
    val compatBadgePrefix: String
)

fun resolveVitroStrings(appLanguageCode: String): VitroStrings {
    val lang = when (AppLanguage.fromCode(appLanguageCode)) {
        AppLanguage.RO -> "ro"
        AppLanguage.EN -> "en"
        AppLanguage.SYSTEM -> if (Locale.getDefault().language.lowercase().startsWith("ro")) "ro" else "en"
    }
    return if (lang == "en") {
        VitroStrings(
            isEnglish = true,
            settingsTitle = "Customize VitroOS",
            swipeHint = "Swipe ↓",
            tabThemes = "Themes",
            tabIcons = "Icons",
            tabGestures = "Gestures",
            tabSystem = "System & Cloud",
            languageTitle = "Language",
            languageSubtitle = "Switches instantly across Android 7–16+ without restarting",
            ecoAutoTitle = "Auto Eco mode (Battery / Low-RAM)",
            ecoAutoSubtitle = "Reduces blur and shimmer automatically on Battery Saver or entry-level devices",
            oneHandTitle = "One-handed mode",
            oneHandSubtitle = "Brings clock and icons lower for comfortable reach on large screens",
            betaCardTitle = "Beta & Device Compatibility",
            onboardingReplay = "Open welcome guide",
            copyDiagnostics = "Copy beta diagnostics",
            diagnosticsCopied = "Diagnostics copied!",
            privacyTitle = "About & Privacy",
            privacyBody = "Your apps, notes, wallpapers, and layout stay locally on your phone unless you sign in to Google Cloud sync. Weather uses coarse location only when enabled; Gemini AI only sends context when you tap refresh.",
            whatsNewTitle = "What's new in v1.9.0 Beta",
            whatsNewBody = "• Instant language selector (Auto / Română / English)\n• First-launch welcome guide (Onboarding)\n• Auto Eco mode for Battery Saver & Low-RAM phones\n• OEM-safe permission fallbacks (Samsung, Xiaomi, Pixel, Oppo, Honor)\n• Anonymous Beta diagnostic report",
            welcomeTitle = "Welcome to VitroOS",
            welcomeSubtitle = "Adaptive Liquid Glass launcher built for smooth performance across Android phones.",
            stepLangStyle = "Language & initial style",
            stepPermissions = "Optional permissions",
            stepReady = "Ready to launch",
            next = "Next",
            back = "Back",
            skip = "Skip",
            getStarted = "Start using VitroOS",
            optionalNote = "All permissions below are optional — you can enable or change them anytime in Settings.",
            defaultLauncherLabel = "Set as default launcher",
            notifAccessLabel = "Live notifications & media",
            usageAccessLabel = "Screen Time & smart sorting",
            activeBadge = "Active",
            enableBadge = "Enable",
            compatBadgePrefix = "Detected"
        )
    } else {
        VitroStrings(
            isEnglish = false,
            settingsTitle = "Personalizare VitroOS",
            swipeHint = "Glisează ↓",
            tabThemes = "Teme",
            tabIcons = "Iconițe",
            tabGestures = "Gesturi",
            tabSystem = "Sistem & Cloud",
            languageTitle = "Limbă aplicație",
            languageSubtitle = "Se schimbă instant pe Android 7–16+ fără repornire",
            ecoAutoTitle = "Mod Eco automat (Baterie / Telefoane modeste)",
            ecoAutoSubtitle = "Reduce blur-ul și animațiile automat la Economisire baterie sau RAM redus",
            oneHandTitle = "Mod O singură mână",
            oneHandSubtitle = "Coboară ceasul și iconițele mai aproape de deget pe ecrane mari",
            betaCardTitle = "Beta & Compatibilitate telefoane",
            onboardingReplay = "Deschide ghidul de bun venit",
            copyDiagnostics = "Copiază raport diagnostic beta",
            diagnosticsCopied = "Raport copiat în clipboard!",
            privacyTitle = "Despre & Confidențialitate",
            privacyBody = "Aplicațiile, notițele, fundalurile și aranjamentul rămân local pe telefon (sincronizarea Google Cloud e opțională). Meteo folosește locația aproximativă doar la cerere; Gemini AI primește date doar când apeși actualizare.",
            whatsNewTitle = "Ce e nou în v1.9.0 Beta",
            whatsNewBody = "• Selector instant de limbă (Auto / Română / English)\n• Ghid scurt de bun venit la prima deschidere\n• Mod Eco automat pentru Economisire baterie și RAM redus\n• Fallback sigur pentru permisiuni pe Samsung, Xiaomi, Oppo, Pixel, Honor\n• Raport diagnostic beta anonim (fără date personale)",
            welcomeTitle = "Bun venit în VitroOS",
            welcomeSubtitle = "Launcher Liquid Glass adaptiv, optimizat pentru mai multe modele de telefoane și versiuni Android.",
            stepLangStyle = "Limbă și stil inițial",
            stepPermissions = "Permisiuni opționale",
            stepReady = "Gata de pornire",
            next = "Înainte",
            back = "Înapoi",
            skip = "Sari",
            getStarted = "Începe cu VitroOS",
            optionalNote = "Toate permisiunile de mai jos sunt opționale — le poți activa oricând din Setări.",
            defaultLauncherLabel = "Setează ca launcher implicit",
            notifAccessLabel = "Notificări live & control media",
            usageAccessLabel = "Screen Time & sortare inteligentă",
            activeBadge = "Activ",
            enableBadge = "Activează",
            compatBadgePrefix = "Detectat"
        )
    }
}

val LocalVitroStrings = staticCompositionLocalOf { resolveVitroStrings("RO") }
