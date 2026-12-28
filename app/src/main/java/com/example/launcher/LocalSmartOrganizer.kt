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

    fun organize(
        visibleApps: List<InstalledApp>,
        hourOfDay: Int,
        batteryPercent: Int,
        activeNotificationCount: Int
    ): LocalOrganizationResult {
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
                            name = rule.title,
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
                        name = "Altele",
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
        val periodLabel = when (hourOfDay) {
            in 5..11 -> "Dimineață organizată"
            in 12..17 -> "După-amiază productivă"
            in 18..22 -> "Seară relaxată"
            else -> "Mod liniștit de noapte"
        }
        val tip = when {
            batteryPercent <= 25 -> "Baterie la $batteryPercent%: atinge indicatorul ECO pentru autonomie maximă."
            activeNotificationCount > 0 -> "Ai $activeNotificationCount alerte active — deschide tab-ul Live pentru acces rapid."
            else -> "Recomandările se adaptează singure dimineața, la prânz și seara."
        }
        val insight = SmartInsight(
            headline = periodLabel,
            summary = "Sortare locală adaptată orei $hourOfDay:00: ${visibleApps.size} aplicații grupate în ${folders.size} foldere.",
            focusTip = tip,
            recommendedPackages = recommended,
            suggestedWidgetTitle = "Focus Local"
        )
        return LocalOrganizationResult(folders = folders, insight = insight)
    }
}
