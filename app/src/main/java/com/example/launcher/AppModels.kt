package com.example.launcher

import android.graphics.drawable.Drawable
import androidx.compose.runtime.Immutable

@Immutable
data class InstalledApp(
    val packageName: String,
    val activityName: String,
    val label: String,
    val category: String,
    val icon: Drawable?,
    val habitScore: Double = 0.0,
    val notificationCount: Int = 0
)

@Immutable
data class IconPackInfo(
    val packageName: String,
    val label: String
)

@Immutable
data class LiveNotificationItem(
    val key: String,
    val packageName: String,
    val appName: String,
    val title: String,
    val text: String,
    val timestampMs: Long
)

@Immutable
data class DeviceStatus(
    val batteryPercent: Int = 100,
    val charging: Boolean = false,
    val isDefaultLauncher: Boolean = false,
    val hasNotificationAccess: Boolean = false,
    val hasUsageStatsAccess: Boolean = false,
    val biometricCapabilityLabel: String = "Indisponibil"
)
