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
        publishCurrentNotifications()
    }

    fun publishNow() {
        publishCurrentNotifications()
    }

    private fun publishCurrentNotifications() {
        val active = try {
            activeNotifications ?: emptyArray()
        } catch (_: Exception) {
            emptyArray()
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

        val nonSystemSelf = active.filter { it.packageName != packageName && !it.isOngoing }
        val groupChildKeys = nonSystemSelf
            .filter { (it.notification.flags and Notification.FLAG_GROUP_SUMMARY) == 0 && !it.groupKey.isNullOrBlank() }
            .map { it.groupKey }
            .toSet()

        val mapped = nonSystemSelf
            .filterNot { sbn ->
                (sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0 && sbn.groupKey in groupChildKeys
            }
            .mapNotNull { sbn ->
                val notif = sbn.notification ?: return@mapNotNull null
                val extras = notif.extras ?: return@mapNotNull null
                val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty().trim()
                val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty().trim()
                    .ifBlank { extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty().trim() }
                    .ifBlank { extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString().orEmpty().trim() }
                if (title.isBlank() && text.isBlank()) return@mapNotNull null
                val appName = try {
                    val info = pm.getApplicationInfo(sbn.packageName, 0)
                    pm.getApplicationLabel(info).toString()
                } catch (_: Exception) {
                    sbn.packageName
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

