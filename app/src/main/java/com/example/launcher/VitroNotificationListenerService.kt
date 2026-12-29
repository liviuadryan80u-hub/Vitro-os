package com.example.launcher

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference

object NotificationHub {
    private val _notifications = MutableStateFlow<List<LiveNotificationItem>>(emptyList())
    val notifications: StateFlow<List<LiveNotificationItem>> = _notifications.asStateFlow()

    private val _liveTimers = MutableStateFlow<List<LiveTimerItem>>(emptyList())
    val liveTimers: StateFlow<List<LiveTimerItem>> = _liveTimers.asStateFlow()

    private val _badgeCounts = MutableStateFlow<Map<String, Int>>(emptyMap())
    val badgeCounts: StateFlow<Map<String, Int>> = _badgeCounts.asStateFlow()

    private val _connected = MutableStateFlow(false)
    val connected: StateFlow<Boolean> = _connected.asStateFlow()

    @Volatile
    private var serviceRef: WeakReference<VitroNotificationListenerService>? = null

    fun attachService(service: VitroNotificationListenerService?) {
        serviceRef = service?.let { WeakReference(it) }
    }

    fun setConnected(value: Boolean) {
        _connected.value = value
    }

    fun updateFromActive(items: List<LiveNotificationItem>, timers: List<LiveTimerItem> = emptyList()) {
        val sorted = items.sortedByDescending { it.timestampMs }.take(25)
        _notifications.value = sorted
        _liveTimers.value = timers.take(4)
        _badgeCounts.value = items.groupingBy { it.packageName }.eachCount()
    }

    fun requestRefresh(context: Context) {
        val svc = serviceRef?.get()
        if (svc != null) {
            svc.publishNow()
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            try {
                NotificationListenerService.requestRebind(
                    ComponentName(context, VitroNotificationListenerService::class.java)
                )
            } catch (_: Exception) {
            }
        }
    }

    fun dismissNotification(key: String) {
        val svc = serviceRef?.get()
        try {
            svc?.cancelNotification(key)
        } catch (_: Exception) {
        }
        val remaining = _notifications.value.filterNot { it.key == key }
        _notifications.value = remaining
        _badgeCounts.value = remaining.groupingBy { it.packageName }.eachCount()
    }

    fun clearAllNotifications() {
        val svc = serviceRef?.get()
        val clearableKeys = _notifications.value.filter { it.clearable }.map { it.key }
        clearableKeys.forEach { key ->
            try {
                svc?.cancelNotification(key)
            } catch (_: Exception) {
            }
        }
        val remaining = _notifications.value.filterNot { it.clearable }
        _notifications.value = remaining
        _badgeCounts.value = remaining.groupingBy { it.packageName }.eachCount()
    }
}

class VitroNotificationListenerService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        NotificationHub.attachService(this)
        NotificationHub.setConnected(true)
        publishCurrentNotifications()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        NotificationHub.attachService(null)
        NotificationHub.setConnected(false)
    }

    override fun onDestroy() {
        NotificationHub.attachService(null)
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        publishCurrentNotifications()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        publishCurrentNotifications()
    }

    override fun onNotificationRankingUpdate(rankingMap: RankingMap?) {
        super.onNotificationRankingUpdate(rankingMap)
        publishCurrentNotifications(rankingMap)
    }

    fun publishNow() {
        publishCurrentNotifications()
    }

    private fun publishCurrentNotifications(rankingMap: RankingMap? = null) {
        val active = try {
            activeNotifications ?: emptyArray()
        } catch (_: Exception) {
            emptyArray()
        }
        val effectiveRanking = rankingMap ?: try {
            currentRanking
        } catch (_: Exception) {
            null
        }
        val pm = packageManager

        // Detect ongoing live Timers / Chronometers / Stopwatches for the Glass Pill
        val activeTimers = active
            .filter { it.packageName != packageName && it.isOngoing }
            .mapNotNull { sbn ->
                val notif = sbn.notification ?: return@mapNotNull null
                val extras = notif.extras ?: return@mapNotNull null
                val showChrono = extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER, false)
                val pkgLower = sbn.packageName.lowercase()
                val isTimerApp = "clock" in pkgLower || "timer" in pkgLower || "deskclock" in pkgLower ||
                    notif.category == Notification.CATEGORY_ALARM || notif.category == Notification.CATEGORY_STOPWATCH
                if (!showChrono && !isTimerApp) return@mapNotNull null
                val baseMs = notif.`when`
                if (baseMs <= 0L) return@mapNotNull null
                val isCountDown = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    extras.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN, false)
                } else {
                    false
                }
                val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty().trim()
                    .ifBlank { extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty().trim() }
                val appName = try {
                    val info = pm.getApplicationInfo(sbn.packageName, 0)
                    pm.getApplicationLabel(info).toString()
                } catch (_: Exception) {
                    "Ceas"
                }
                LiveTimerItem(
                    key = sbn.key,
                    packageName = sbn.packageName,
                    appName = appName,
                    title = title.ifBlank { if (isCountDown) "Temporizator" else "Cronometru" },
                    baseTimestampMs = baseMs,
                    isCountDown = isCountDown
                )
            }

        val nonSystemSelf = active.filter { sbn ->
            val notif = sbn.notification ?: return@filter false
            sbn.packageName != packageName &&
                !sbn.isOngoing &&
                (notif.flags and Notification.FLAG_ONGOING_EVENT) == 0 &&
                (notif.flags and Notification.FLAG_FOREGROUND_SERVICE) == 0
        }
        val groupChildKeys = nonSystemSelf
            .filter { (it.notification.flags and Notification.FLAG_GROUP_SUMMARY) == 0 && !it.groupKey.isNullOrBlank() }
            .map { it.groupKey }
            .toSet()

        val tempRanking = Ranking()
        val mapped = nonSystemSelf
            .mapNotNull { sbn ->
                val notif = sbn.notification ?: return@mapNotNull null
                val extras = notif.extras ?: return@mapNotNull null
                val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty().trim()
                val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty().trim()
                    .ifBlank { extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty().trim() }
                    .ifBlank { extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString().orEmpty().trim() }
                if (title.isBlank() && text.isBlank()) return@mapNotNull null

                val hasRanking = effectiveRanking != null && try {
                    effectiveRanking.getRanking(sbn.key, tempRanking)
                } catch (_: Exception) {
                    false
                }
                val importance = if (hasRanking && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    tempRanking.importance
                } else {
                    Int.MAX_VALUE
                }
                val isAmbient = if (hasRanking) {
                    @Suppress("DEPRECATION")
                    tempRanking.isAmbient
                } else {
                    false
                }
                val isGroupSummary = (notif.flags and Notification.FLAG_GROUP_SUMMARY) != 0
                val isSystemPackage = sbn.packageName == "com.android.systemui" || sbn.packageName == "android"
                val isRankerGroup = sbn.tag.orEmpty().contains("ranker_group", ignoreCase = true) ||
                    sbn.groupKey.orEmpty().contains("ranker_group", ignoreCase = true) ||
                    notif.group.orEmpty().contains("ranker_group", ignoreCase = true)

                if (isPhantomOrHiddenNotification(
                        packageName = sbn.packageName,
                        tag = sbn.tag,
                        category = notif.category,
                        flags = notif.flags,
                        isClearable = sbn.isClearable,
                        hasGroupChildren = isGroupSummary && sbn.groupKey in groupChildKeys,
                        isRankerGroup = isRankerGroup,
                        isLowImportance = isAmbient || (importance != Int.MAX_VALUE && importance <= android.app.NotificationManager.IMPORTANCE_MIN),
                        title = title,
                        text = text
                    )
                ) {
                    return@mapNotNull null
                }

                val appName = try {
                    val info = pm.getApplicationInfo(sbn.packageName, 0)
                    pm.getApplicationLabel(info).toString()
                } catch (_: Exception) {
                    if (isSystemPackage) "System" else sbn.packageName
                }
                LiveNotificationItem(
                    key = sbn.key,
                    packageName = sbn.packageName,
                    appName = appName,
                    title = title.ifBlank { appName },
                    text = text,
                    timestampMs = sbn.postTime,
                    clearable = sbn.isClearable
                )
            }
        NotificationHub.updateFromActive(mapped, activeTimers)
    }
}

private val OVERFLOW_NOTIFICATION_REGEX = Regex(
    """(?i)^\+?\s*\d+\s+(more\s+notif\w*|more\s+alert\w*|mai\s+multe\s+notif\w*|notif\w*\s+în\s+plus|más\s+notif\w*|notif\w*\s+más|autre[s]?\s+notif\w*|weitere[n]?\s+benachrichtig\w*|altr[ae]\s+notif\w*)|""" +
        """(?i)(more\s+notifications?\s*$|mai\s+multe\s+notificări|notificări\s+în\s+plus|displaying\s+over\s+other\s+apps|running\s+in\s+the?\s*background|afişează\s+peste\s+alte\s+aplicații|afișează\s+peste\s+alte\s+aplicații|rulează\s+în\s+fundal)"""
)

private val HIDDEN_SYSTEM_TAG_TOKENS = listOf(
    "ranker_group", "overflow", "low_priority", "alerting_summary",
    "silent", "hidden", "fg_service", "background"
)

internal fun isPhantomOrHiddenNotification(
    packageName: String,
    tag: String?,
    category: String?,
    flags: Int,
    isClearable: Boolean,
    hasGroupChildren: Boolean,
    isRankerGroup: Boolean,
    isLowImportance: Boolean,
    title: String,
    text: String
): Boolean {
    val isGroupSummary = (flags and Notification.FLAG_GROUP_SUMMARY) != 0
    if (hasGroupChildren) return true
    if (isGroupSummary && isRankerGroup) return true
    if (isLowImportance) return true

    val isSystemPkg = packageName == "com.android.systemui" || packageName == "android"
    val combined = "$title $text".trim()

    if (isGroupSummary && OVERFLOW_NOTIFICATION_REGEX.containsMatchIn(combined)) return true

    if (isSystemPkg) {
        if (isGroupSummary) return true
        if (OVERFLOW_NOTIFICATION_REGEX.containsMatchIn(title) || OVERFLOW_NOTIFICATION_REGEX.containsMatchIn(text)) {
            return true
        }
        val tagLower = tag.orEmpty().lowercase()
        if (HIDDEN_SYSTEM_TAG_TOKENS.any { it in tagLower }) return true
        val isNoClear = (flags and Notification.FLAG_NO_CLEAR) != 0
        if (isNoClear && (category == Notification.CATEGORY_SYSTEM ||
                category == Notification.CATEGORY_SERVICE ||
                category == Notification.CATEGORY_PROGRESS ||
                category == Notification.CATEGORY_STATUS)
        ) {
            return true
        }
    }

    if (!isClearable && category == Notification.CATEGORY_SERVICE) return true
    return false
}


