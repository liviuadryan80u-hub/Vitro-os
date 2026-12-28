package com.example.launcher

import android.Manifest
import android.app.UiModeManager
import android.app.usage.UsageStatsManager
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.CalendarContract
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import java.util.Calendar

/**
 * Controls the device flashlight via CameraManager.setTorchMode (no CAMERA runtime permission needed).
 */
object FlashlightHelper {
    @Volatile
    private var torchOn = false

    fun isTorchOn(): Boolean = torchOn

    fun toggle(context: Context): Boolean {
        return try {
            val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return false
            val cameraId = cm.cameraIdList.firstOrNull { id ->
                cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return false
            torchOn = !torchOn
            cm.setTorchMode(cameraId, torchOn)
            torchOn
        } catch (_: Exception) {
            torchOn = false
            false
        }
    }

    fun openCamera(context: Context) {
        try {
            val intent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }
}

/**
 * Tactile micro-vibration feedback tailored for VitroOS Liquid Glass interactions.
 */
object HapticHelper {
    enum class Style { LIGHT, DRAWER, VAULT, FOCUS }

    fun pulse(context: Context, enabled: Boolean, style: Style) {
        if (!enabled) return
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return
            if (!vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val (duration, amp) = when (style) {
                    Style.LIGHT -> 14L to 60
                    Style.DRAWER -> 22L to 95
                    Style.VAULT -> 36L to 140
                    Style.FOCUS -> 26L to 110
                }
                vibrator.vibrate(VibrationEffect.createOneShot(duration, amp))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(18L)
            }
        } catch (_: Exception) {
        }
    }
}

/**
 * Zero-permission detector for Car Mode or active Bluetooth audio output (suggests Condus profile).
 */
object BluetoothDriveDetector {
    fun isDrivingLikely(context: Context): Boolean {
        return try {
            val uiMode = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
            if (uiMode?.currentModeType == Configuration.UI_MODE_TYPE_CAR) return true
            val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
            val outputs = audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            outputs.any { device ->
                device.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                    device.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO
            }
        } catch (_: Exception) {
            false
        }
    }
}

/**
 * Safely reads upcoming Calendar events only when READ_CALENDAR runtime permission is granted.
 */
object CalendarReader {
    fun hasPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    fun readUpcomingEvents(context: Context, maxEvents: Int = 4): List<CalendarEventItem> {
        if (!hasPermission(context)) return emptyList()
        return try {
            val now = System.currentTimeMillis()
            val end = now + 7L * 24L * 60L * 60L * 1000L
            val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
            ContentUris.appendId(builder, now)
            ContentUris.appendId(builder, end)
            val projection = arrayOf(
                CalendarContract.Instances.EVENT_ID,
                CalendarContract.Instances.TITLE,
                CalendarContract.Instances.BEGIN,
                CalendarContract.Instances.ALL_DAY
            )
            val result = mutableListOf<CalendarEventItem>()
            context.contentResolver.query(
                builder.build(),
                projection,
                null,
                null,
                "${CalendarContract.Instances.BEGIN} ASC"
            )?.use { cursor ->
                while (cursor.moveToNext() && result.size < maxEvents) {
                    val id = cursor.getLong(0)
                    val title = cursor.getString(1)?.trim().orEmpty()
                    val begin = cursor.getLong(2)
                    val allDay = cursor.getInt(3) == 1
                    if (title.isNotBlank()) {
                        result.add(CalendarEventItem(id = id, title = title, startMs = begin, allDay = allDay))
                    }
                }
            }
            result
        } catch (_: Exception) {
            emptyList()
        }
    }
}

/**
 * Reads today's foreground usage minutes per app via UsageStatsManager (when granted).
 */
object UsageSummaryReader {
    fun readTodayTopApps(context: Context, apps: List<InstalledApp>, limit: Int = 5): List<UsageSummaryItem> {
        return try {
            val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return emptyList()
            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val start = cal.timeInMillis
            val end = System.currentTimeMillis()
            val labelByPkg = apps.associate { it.packageName to it.label }
            usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, end)
                .orEmpty()
                .filter { it.packageName in labelByPkg && it.totalTimeInForeground >= 60_000L }
                .groupBy { it.packageName }
                .map { (pkg, entries) ->
                    val mins = (entries.sumOf { it.totalTimeInForeground } / 60_000L).toInt()
                    UsageSummaryItem(
                        packageName = pkg,
                        label = labelByPkg[pkg] ?: pkg,
                        minutesToday = mins
                    )
                }
                .sortedByDescending { it.minutesToday }
                .take(limit)
        } catch (_: Exception) {
            emptyList()
        }
    }
}
