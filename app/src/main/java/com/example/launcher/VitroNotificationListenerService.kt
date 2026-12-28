package com.example.launcher

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object NotificationHub {
    private val _notifications = MutableStateFlow<List<LiveNotificationItem>>(emptyList())
    val notifications: StateFlow<List<LiveNotificationItem>> = _notifications.asStateFlow()

    private val _badgeCounts = MutableStateFlow<Map<String, Int>>(emptyMap())
    val badgeCounts: StateFlow<Map<String, Int>> = _badgeCounts.asStateFlow()

    private val _connected = MutableStateFlow(false)
    val connected: StateFlow<Boolean> = _connected.asStateFlow()

    fun setConnected(value: Boolean) {
        _connected.value = value
    }

    fun updateFromActive(items: List<LiveNotificationItem>) {
        val sorted = items.sortedByDescending { it.timestampMs }.take(25)
        _notifications.value = sorted
        _badgeCounts.value = items.groupingBy { it.packageName }.eachCount()
    }
}

class VitroNotificationListenerService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        NotificationHub.setConnected(true)
        publishCurrentNotifications()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        NotificationHub.setConnected(false)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        publishCurrentNotifications()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        publishCurrentNotifications()
    }

    private fun publishCurrentNotifications() {
        val active = try {
            activeNotifications ?: emptyArray()
        } catch (_: Exception) {
            emptyArray()
        }
        val pm = packageManager
        val mapped = active
            .filter { it.packageName != packageName && !it.isOngoing }
            .mapNotNull { sbn ->
                val extras = sbn.notification?.extras ?: return@mapNotNull null
                val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty().trim()
                val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty().trim()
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
                    timestampMs = sbn.postTime
                )
            }
        NotificationHub.updateFromActive(mapped)
    }
}
