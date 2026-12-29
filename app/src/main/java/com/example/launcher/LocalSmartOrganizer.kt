package com.example.launcher

import com.example.data.AppFolder
import com.example.data.FolderSource
import com.example.data.SmartInsight

/**
 * Deterministic, fast, 100% on-device organizer that groups real installed apps
 * into meaningful Romanian folders without requiring cloud AI or App Check tokens.
 */
object LocalSmartOrganizer {

    data class LocalOrganizationResult(
        val folders: List<AppFolder>,
        val insight: SmartInsight
    )

    private data class BucketRule(
        val id: String,
        val title: String,
        val categories: Set<String>,
        val keywords: List<String>
    )

    private val rules = listOf(
        BucketRule(
            id = "local_social",
            title = "Social & Chat",
            categories = setOf("Social", "Comunicare"),
            keywords = listOf(
                "whatsapp", "messenger", "facebook", "instagram", "telegram",
                "tiktok", "snapchat", "discord", "viber", "signal", "twitter",
                "telefon", "phone", "dialer", "messages", "mesaje", "sms", "contacts", "mail", "gmail"
            )
        ),
        BucketRule(
            id = "local_media",
            title = "Media & Foto",
            categories = setOf("Media", "Foto"),
            keywords = listOf(
                "youtube", "opentubex", "spotify", "music", "muzica", "video",
                "netflix", "max", "disney", "camera", "galerie", "gallery", "photo", "foto", "vlc"
            )
        ),
        BucketRule(
            id = "local_shopping",
            title = "Cumpărături",
            categories = emptySet(),
            keywords = listOf(
                "emag", "penny", "lidl", "kaufland", "carrefour", "auchan",
                "mega", "glovo", "tazz", "bolt food", "wolt", "olx", "amazon",
                "shein", "temu", "aliexpress", "dedeman", "altex", "flanco", "store", "shop"
            )
        ),
        BucketRule(
            id = "local_finance",
            title = "Finanțe & Utilități",
            categories = emptySet(),
            keywords = listOf(
                "bank", "banca", "revolut", "ing", "bt pay", "bcr", "george",
                "brd", "raiffeisen", "wallet", "pay", "e-on", "eon", "myline",
                "digi", "orange", "vodafone", "enel", "ppc", "electrica"
            )
        ),
        BucketRule(
            id = "local_travel",
            title = "Hărți & Mobilitate",
            categories = setOf("Hărți", "Călătorii"),
            keywords = listOf("maps", "waze", "uber", "bolt", "freenow", "google maps", "cfr", "booking", "airbnb", "flight")
        ),
        BucketRule(
            id = "local_games",
            title = "Jocuri",
            categories = setOf("Jocuri"),
            keywords = listOf("coin master", "game", "joc", "roblox", "minecraft", "pubg", "clash", "candy", "brawl", "chess")
        ),
        BucketRule(
            id = "local_tools",
            title = "Utilitare & Sistem",
            categories = setOf("Utilitare", "Productivitate", "Web"),
            keywords = listOf(
                "chrome", "browser", "setări", "settings", "fișiere", "files",
                "calculator", "calendar", "note", "notes", "ceas", "clock",
                "alarm", "members", "drive", "docs", "sheets", "pdf", "scan", "translate"
            )
        )
    )

    private fun localizedBucketTitle(id: String, lang: String): String = when (lang) {
        "EN" -> when (id) {
            "local_social" -> "Social & Chat"
            "local_media" -> "Media & Photos"
            "local_shopping" -> "Shopping"
            "local_finance" -> "Finance & Bills"
            "local_travel" -> "Maps & Travel"
            "local_games" -> "Games"
            "local_tools" -> "Tools & System"
            else -> "Other"
        }
        "ES" -> when (id) {
            "local_social" -> "Social y Chat"
            "local_media" -> "Media y Fotos"
            "local_shopping" -> "Compras"
            "local_finance" -> "Finanzas"
            "local_travel" -> "Mapas y Viajes"
            "local_games" -> "Juegos"
            "local_tools" -> "Utilidades"
            else -> "Otros"
        }
        "FR" -> when (id) {
            "local_social" -> "Social & Chat"
            "local_media" -> "Médias & Photos"
            "local_shopping" -> "Shopping"
            "local_finance" -> "Finance"
            "local_travel" -> "Cartes & Mobilité"
            "local_games" -> "Jeux"
            "local_tools" -> "Outils & Système"
            else -> "Autres"
        }
        "DE" -> when (id) {
            "local_social" -> "Social & Chat"
            "local_media" -> "Medien & Fotos"
            "local_shopping" -> "Shopping"
            "local_finance" -> "Finanzen"
            "local_travel" -> "Karten & Reisen"
            "local_games" -> "Spiele"
            "local_tools" -> "Tools & System"
            else -> "Sonstige"
        }
        "IT" -> when (id) {
            "local_social" -> "Social & Chat"
            "local_media" -> "Media & Foto"
            "local_shopping" -> "Shopping"
            "local_finance" -> "Finanza"
            "local_travel" -> "Mappe & Viaggi"
            "local_games" -> "Giochi"
            "local_tools" -> "Strumenti"
            else -> "Altro"
        }
        else -> when (id) {
            "local_social" -> "Social & Chat"
            "local_media" -> "Media & Foto"
            "local_shopping" -> "Cumpărături"
            "local_finance" -> "Finanțe & Utilități"
            "local_travel" -> "Hărți & Mobilitate"
            "local_games" -> "Jocuri"
            "local_tools" -> "Utilitare & Sistem"
            else -> "Altele"
        }
    }

    fun organize(
        visibleApps: List<InstalledApp>,
        hourOfDay: Int,
        batteryPercent: Int,
        activeNotificationCount: Int,
        langCode: String = "RO"
    ): LocalOrganizationResult {
        val lang = langCode.trim().uppercase()
        val grouped = linkedMapOf<BucketRule, MutableList<InstalledApp>>()
        rules.forEach { grouped[it] = mutableListOf() }
        val overflow = mutableListOf<InstalledApp>()

        val sortedByHabit = visibleApps.sortedByDescending { it.habitScore }
        for (app in sortedByHabit) {
            val haystack = "${app.label} ${app.packageName}".lowercase()
            val matched = rules.firstOrNull { rule ->
                app.category in rule.categories || rule.keywords.any { kw -> kw in haystack }
            }
            if (matched != null) {
                grouped[matched]?.add(app)
            } else {
                overflow.add(app)
            }
        }

        val folders = buildList {
            var order = 0L
            grouped.forEach { (rule, apps) ->
                if (apps.size >= 2) {
                    add(
                        AppFolder(
                            id = rule.id,
                            name = localizedBucketTitle(rule.id, lang),
                            packages = apps.take(24).map { it.packageName },
                            source = FolderSource.LOCAL.name,
                            sortOrder = order++
                        )
                    )
                }
            }
            if (overflow.size >= 3 && size < 8) {
                add(
                    AppFolder(
                        id = "local_other",
                        name = localizedBucketTitle("local_other", lang),
                        packages = overflow.take(24).map { it.packageName },
                        source = FolderSource.LOCAL.name,
                        sortOrder = order
                    )
                )
            }
        }

        val timeKeywords = when (hourOfDay) {
            in 5..11 -> listOf("mail", "gmail", "calendar", "știri", "news", "whatsapp", "telefon", "chrome", "maps", "clock", "ceas")
            in 12..17 -> listOf("docs", "sheets", "drive", "whatsapp", "messenger", "maps", "waze", "bank", "revolut", "emag", "calculator")
            in 18..22 -> listOf("youtube", "netflix", "spotify", "instagram", "tiktok", "facebook", "camera", "galerie", "game", "coin master")
            else -> listOf("clock", "alarm", "spotify", "youtube", "note", "settings", "setări")
        }
        val recommended = visibleApps
            .sortedByDescending { app ->
                val text = "${app.label} ${app.packageName} ${app.category}".lowercase()
                val timeBoost = if (timeKeywords.any { it in text }) 14.0 else 0.0
                app.habitScore + timeBoost
            }
            .take(6)
            .map { it.packageName }

        val periodLabel = when (lang) {
            "EN" -> when (hourOfDay) {
                in 5..11 -> "Organized morning"
                in 12..17 -> "Productive afternoon"
                in 18..22 -> "Relaxed evening"
                else -> "Quiet night mode"
            }
            "ES" -> when (hourOfDay) {
                in 5..11 -> "Mañana organizada"
                in 12..17 -> "Tarde productiva"
                in 18..22 -> "Noche relajada"
                else -> "Modo nocturno tranquilo"
            }
            "FR" -> when (hourOfDay) {
                in 5..11 -> "Matinée organisée"
                in 12..17 -> "Après-midi productif"
                in 18..22 -> "Soirée détendue"
                else -> "Mode nuit calme"
            }
            "DE" -> when (hourOfDay) {
                in 5..11 -> "Organisierter Morgen"
                in 12..17 -> "Produktiver Nachmittag"
                in 18..22 -> "Entspannter Abend"
                else -> "Ruhiger Nachtmodus"
            }
            "IT" -> when (hourOfDay) {
                in 5..11 -> "Mattina organizzata"
                in 12..17 -> "Pomeriggio produttivo"
                in 18..22 -> "Serata rilassata"
                else -> "Modalità notte tranquilla"
            }
            else -> when (hourOfDay) {
                in 5..11 -> "Dimineață organizată"
                in 12..17 -> "După-amiază productivă"
                in 18..22 -> "Seară relaxată"
                else -> "Mod liniștit de noapte"
            }
        }
        val summary = when (lang) {
            "EN" -> "Local sort tuned for $hourOfDay:00: ${visibleApps.size} apps grouped into ${folders.size} folders."
            "ES" -> "Orden local para las $hourOfDay:00: ${visibleApps.size} apps en ${folders.size} carpetas."
            "FR" -> "Tri local adapté à ${hourOfDay}h00 : ${visibleApps.size} applis dans ${folders.size} dossiers."
            "DE" -> "Lokale Sortierung für $hourOfDay:00: ${visibleApps.size} Apps in ${folders.size} Ordnern."
            "IT" -> "Ordine locale per le $hourOfDay:00: ${visibleApps.size} app in ${folders.size} cartelle."
            else -> "Sortare locală adaptată orei $hourOfDay:00: ${visibleApps.size} aplicații grupate în ${folders.size} foldere."
        }
        val tip = when (lang) {
            "EN" -> when {
                batteryPercent <= 25 -> "Battery at $batteryPercent%: tap ECO for maximum battery life."
                activeNotificationCount > 0 -> "You have $activeNotificationCount active alerts — open the Live tab."
                else -> "Suggestions adapt automatically throughout the day."
            }
            "ES" -> when {
                batteryPercent <= 25 -> "Batería al $batteryPercent%: toca ECO para mayor autonomía."
                activeNotificationCount > 0 -> "Tienes $activeNotificationCount alertas activas en Live."
                else -> "Las sugerencias se adaptan automáticamente cada día."
            }
            "FR" -> when {
                batteryPercent <= 25 -> "Batterie à $batteryPercent% : appuyez sur ECO pour prolonger l'autonomie."
                activeNotificationCount > 0 -> "$activeNotificationCount alertes actives dans l'onglet Live."
                else -> "Les suggestions s'adaptent automatiquement au fil de la journée."
            }
            "DE" -> when {
                batteryPercent <= 25 -> "Akku bei $batteryPercent%: Tippe auf ECO für mehr Laufzeit."
                activeNotificationCount > 0 -> "$activeNotificationCount aktive Hinweise im Live-Tab."
                else -> "Vorschläge passen sich automatisch dem Tagesablauf an."
            }
            "IT" -> when {
                batteryPercent <= 25 -> "Batteria al $batteryPercent%: tocca ECO per più autonomia."
                activeNotificationCount > 0 -> "Hai $activeNotificationCount avvisi attivi nella scheda Live."
                else -> "I suggerimenti si adattano automaticamente durante la giornata."
            }
            else -> when {
                batteryPercent <= 25 -> "Baterie la $batteryPercent%: atinge indicatorul ECO pentru autonomie maximă."
                activeNotificationCount > 0 -> "Ai $activeNotificationCount alerte active — deschide tab-ul Live pentru acces rapid."
                else -> "Recomandările se adaptează singure dimineața, la prânz și seara."
            }
        }
        val widgetTitle = when (lang) {
            "EN" -> "Local Focus"
            "ES" -> "Enfoque Local"
            "FR" -> "Focus Local"
            "DE" -> "Lokaler Fokus"
            "IT" -> "Focus Locale"
            else -> "Focus Local"
        }
        val insight = SmartInsight(
            headline = periodLabel,
            summary = summary,
            focusTip = tip,
            recommendedPackages = recommended,
            suggestedWidgetTitle = widgetTitle
        )
        return LocalOrganizationResult(folders = folders, insight = insight)
    }
}
