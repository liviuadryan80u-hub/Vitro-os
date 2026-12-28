package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONObject
import java.util.Calendar

private val Context.vitroLocalDataStore by preferencesDataStore(name = "vitro_local_heuristics")

data class LocalLaunchStat(
    val packageName: String,
    val count: Int,
    val lastLaunchedMs: Long,
    val morningCount: Int,
    val afternoonCount: Int,
    val eveningCount: Int,
    val nightCount: Int
)

/**
 * Fast, zero-latency local habit tracker stored on device via DataStore.
 * Never uploaded verbatim to cloud to preserve user privacy and battery life.
 */
class LocalUsageStore(private val context: Context) {

    private val keyStats = stringPreferencesKey("launch_stats_json")

    val statsFlow: Flow<Map<String, LocalLaunchStat>> = context.vitroLocalDataStore.data.map { prefs ->
        parseStats(prefs[keyStats].orEmpty())
    }

    suspend fun recordLaunch(packageName: String) {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val now = System.currentTimeMillis()
        context.vitroLocalDataStore.edit { prefs ->
            val current = parseStats(prefs[keyStats].orEmpty()).toMutableMap()
            val prev = current[packageName] ?: LocalLaunchStat(packageName, 0, 0L, 0, 0, 0, 0)
            current[packageName] = prev.copy(
                count = prev.count + 1,
                lastLaunchedMs = now,
                morningCount = prev.morningCount + if (hour in 5..11) 1 else 0,
                afternoonCount = prev.afternoonCount + if (hour in 12..17) 1 else 0,
                eveningCount = prev.eveningCount + if (hour in 18..22) 1 else 0,
                nightCount = prev.nightCount + if (hour >= 23 || hour < 5) 1 else 0
            )
            prefs[keyStats] = serializeStats(current)
        }
    }

    fun computeHabitScore(
        stat: LocalLaunchStat?,
        systemUsageMs: Long,
        currentHour: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    ): Double {
        val localCount = stat?.count ?: 0
        val timeBucket = when {
            currentHour in 5..11 -> stat?.morningCount ?: 0
            currentHour in 12..17 -> stat?.afternoonCount ?: 0
            currentHour in 18..22 -> stat?.eveningCount ?: 0
            else -> stat?.nightCount ?: 0
        }
        val recencyHours = if ((stat?.lastLaunchedMs ?: 0L) > 0L) {
            ((System.currentTimeMillis() - stat!!.lastLaunchedMs).coerceAtLeast(0L)) / 3_600_000.0
        } else {
            999.0
        }
        val recencyBonus = 18.0 / (1.0 + recencyHours * 0.35)
        val systemBonus = (systemUsageMs / 60_000.0).coerceAtMost(40.0) * 0.65
        return (localCount * 2.2) + (timeBucket * 4.5) + recencyBonus + systemBonus
    }

    private fun parseStats(raw: String): Map<String, LocalLaunchStat> {
        if (raw.isBlank()) return emptyMap()
        return try {
            val root = JSONObject(raw)
            val result = mutableMapOf<String, LocalLaunchStat>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val pkg = keys.next()
                val obj = root.optJSONObject(pkg) ?: continue
                result[pkg] = LocalLaunchStat(
                    packageName = pkg,
                    count = obj.optInt("c", 0),
                    lastLaunchedMs = obj.optLong("t", 0L),
                    morningCount = obj.optInt("m", 0),
                    afternoonCount = obj.optInt("a", 0),
                    eveningCount = obj.optInt("e", 0),
                    nightCount = obj.optInt("n", 0)
                )
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun serializeStats(stats: Map<String, LocalLaunchStat>): String {
        val root = JSONObject()
        stats.entries.take(150).forEach { (pkg, s) ->
            root.put(
                pkg,
                JSONObject().apply {
                    put("c", s.count)
                    put("t", s.lastLaunchedMs)
                    put("m", s.morningCount)
                    put("a", s.afternoonCount)
                    put("e", s.eveningCount)
                    put("n", s.nightCount)
                }
            )
        }
        return root.toString()
    }
}
