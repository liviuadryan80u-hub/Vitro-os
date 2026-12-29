package com.example.launcher

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.math.roundToInt

/**
 * Fetches live local temperature, sky condition, city name, and upcoming hourly forecast
 * using Android coarse location + Open-Meteo HTTPS API (zero API key required, no mock data).
 */
class WeatherService(private val context: Context) {

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    private var cachedState: WeatherState? = null
    private var lastFetchMs: Long = 0L

    fun hasLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    suspend fun fetchLiveWeather(force: Boolean = false): WeatherState {
        if (!hasLocationPermission()) {
            return WeatherState(hasPermission = false, loaded = false)
        }
        val now = System.currentTimeMillis()
        val cached = cachedState
        if (!force && cached != null && cached.loaded && (now - lastFetchMs) < 15 * 60_000L) {
            return cached
        }

        val location = resolveCoarseLocation()
            ?: return (cached?.copy(hasPermission = true) ?: WeatherState(
                hasPermission = true,
                loaded = false,
                error = "Locația nu este încă disponibilă"
            ))

        val city = resolveCityName(location.latitude, location.longitude)

        return withContext(Dispatchers.IO) {
            try {
                val url = String.format(
                    Locale.US,
                    "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f&current=temperature_2m,weather_code,is_day&hourly=temperature_2m,weather_code&forecast_days=2&timezone=auto",
                    location.latitude,
                    location.longitude
                )
                val req = Request.Builder().url(url).get().build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        throw IllegalStateException("HTTP ${resp.code}")
                    }
                    val body = resp.body?.string().orEmpty()
                    val root = JSONObject(body)
                    val current = root.getJSONObject("current")
                    val currentTemp = current.optDouble("temperature_2m", 0.0).roundToInt()
                    val currentCode = current.optInt("weather_code", 0)
                    val isDay = current.optInt("is_day", 1) == 1
                    val currentTime = current.optString("time", "")

                    val hourlyObj = root.optJSONObject("hourly")
                    val times = hourlyObj?.optJSONArray("time")
                    val temps = hourlyObj?.optJSONArray("temperature_2m")
                    val codes = hourlyObj?.optJSONArray("weather_code")
                    val hourlyList = mutableListOf<WeatherHourlyPoint>()
                    if (times != null && temps != null && codes != null) {
                        val currentHourKey = currentTime.take(13) // YYYY-MM-DDTHH
                        var startIdx = 0
                        for (i in 0 until times.length()) {
                            val t = times.optString(i)
                            if (t.take(13) > currentHourKey) {
                                startIdx = i
                                break
                            }
                        }
                        val endIdx = (startIdx + 5).coerceAtMost(times.length())
                        for (i in startIdx until endIdx) {
                            val tStr = times.optString(i)
                            val hourLabel = if (tStr.length >= 16) tStr.substring(11, 16) else tStr
                            hourlyList += WeatherHourlyPoint(
                                hourLabel = hourLabel,
                                tempC = temps.optDouble(i, currentTemp.toDouble()).roundToInt(),
                                weatherCode = codes.optInt(i, currentCode)
                            )
                        }
                    }

                    val fresh = WeatherState(
                        loaded = true,
                        loading = false,
                        hasPermission = true,
                        cityName = city.ifBlank { "Local" },
                        currentTempC = currentTemp,
                        weatherCode = currentCode,
                        conditionLabel = conditionLabelRo(currentCode),
                        isDay = isDay,
                        hourly = hourlyList,
                        error = null
                    )
                    cachedState = fresh
                    lastFetchMs = System.currentTimeMillis()
                    fresh
                }
            } catch (_: Exception) {
                cached?.copy(hasPermission = true, loading = false)
                    ?: WeatherState(
                        hasPermission = true,
                        loaded = false,
                        loading = false,
                        error = "Fără conexiune meteo"
                    )
            }
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun resolveCoarseLocation(): Location? = withContext(Dispatchers.Main) {
        if (!hasLocationPermission()) return@withContext null
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return@withContext null
        val providers = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) add(LocationManager.FUSED_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
            add(LocationManager.GPS_PROVIDER)
            add(LocationManager.PASSIVE_PROVIDER)
        }
        val bestLast = providers.mapNotNull { prov ->
            try {
                if (lm.isProviderEnabled(prov)) lm.getLastKnownLocation(prov) else null
            } catch (_: Exception) {
                null
            }
        }.maxByOrNull { it.time }

        if (bestLast != null && (System.currentTimeMillis() - bestLast.time) < 3 * 3_600_000L) {
            return@withContext bestLast
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val activeProvider = providers.firstOrNull { prov ->
                try { lm.isProviderEnabled(prov) } catch (_: Exception) { false }
            }
            if (activeProvider != null) {
                val freshLoc = withTimeoutOrNull(4_000L) {
                    suspendCancellableCoroutine<Location?> { cont ->
                        try {
                            lm.getCurrentLocation(
                                activeProvider,
                                null,
                                ContextCompat.getMainExecutor(context)
                            ) { loc ->
                                if (cont.isActive) cont.resume(loc)
                            }
                        } catch (_: Exception) {
                            if (cont.isActive) cont.resume(null)
                        }
                    }
                }
                if (freshLoc != null) return@withContext freshLoc
            }
        }
        bestLast
    }

    private suspend fun resolveCityName(lat: Double, lon: Double): String = withContext(Dispatchers.IO) {
        if (!Geocoder.isPresent()) return@withContext ""
        try {
            val geocoder = Geocoder(context, Locale("ro", "RO"))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val addr = withTimeoutOrNull(2_000L) {
                    suspendCancellableCoroutine { cont ->
                        try {
                            geocoder.getFromLocation(lat, lon, 1) { list ->
                                if (cont.isActive) cont.resume(list.firstOrNull())
                            }
                        } catch (_: Exception) {
                            if (cont.isActive) cont.resume(null)
                        }
                    }
                }
                addr?.locality ?: addr?.subAdminArea ?: addr?.adminArea ?: ""
            } else {
                @Suppress("DEPRECATION")
                val list = geocoder.getFromLocation(lat, lon, 1).orEmpty()
                val addr = list.firstOrNull()
                addr?.locality ?: addr?.subAdminArea ?: addr?.adminArea ?: ""
            }
        } catch (_: Exception) {
            ""
        }
    }

    companion object {
        fun conditionLabelRo(code: Int): String = when (code) {
            0 -> "Senin"
            1, 2 -> "Parțial noros"
            3 -> "Înnorat"
            45, 48 -> "Ceață"
            in 51..57 -> "Burniță"
            in 61..67 -> "Ploaie"
            in 71..77 -> "Ninsoare"
            in 80..82 -> "Averse"
            in 85..86 -> "Ninsoare"
            in 95..99 -> "Furtună"
            else -> "Variabil"
        }
    }
}
