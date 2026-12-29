package com.example.launcher

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import android.os.BatteryManager
import android.os.Build
import android.os.Process
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser

class AppDiscoveryManager(private val context: Context) {

    private val pm: PackageManager = context.packageManager

    suspend fun loadInstalledApps(iconPackPackage: String = ""): List<InstalledApp> = withContext(Dispatchers.IO) {
        val packMap = if (iconPackPackage.isNotBlank()) loadIconPackMap(iconPackPackage) else emptyMap()
        val packRes = if (iconPackPackage.isNotBlank()) {
            try {
                pm.getResourcesForApplication(iconPackPackage)
            } catch (_: Exception) {
                null
            }
        } else {
            null
        }

        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }

        resolved
            .filter { it.activityInfo.packageName != context.packageName }
            .distinctBy { it.activityInfo.packageName }
            .map { info ->
                val pkg = info.activityInfo.packageName
                val act = info.activityInfo.name
                val label = info.loadLabel(pm)?.toString().orEmpty().ifBlank { pkg }
                val category = inferCategory(info.activityInfo.applicationInfo, pkg, label)
                val icon = resolveIcon(packRes, iconPackPackage, packMap, pkg, act)
                    ?: try {
                        info.loadIcon(pm)
                    } catch (_: Exception) {
                        null
                    }
                val rendered = icon?.extractGlassIcons(128)
                InstalledApp(
                    packageName = pkg,
                    activityName = act,
                    label = label,
                    category = category,
                    icon = icon,
                    iconBitmap = rendered?.full,
                    foregroundBitmap = rendered?.foreground,
                    monochromeBitmap = rendered?.monochrome,
                    isLightForeground = rendered?.isLightForeground == true
                )
            }
            .sortedBy { it.label.lowercase() }
    }

    private data class GlassIconSet(
        val full: ImageBitmap,
        val foreground: ImageBitmap,
        val monochrome: ImageBitmap,
        val isLightForeground: Boolean
    )

    private fun Drawable.extractGlassIcons(targetPx: Int): GlassIconSet? {
        return try {
            val fullBmp = renderDrawableBitmap(targetPx) ?: return null
            val isAdaptive = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && this is AdaptiveIconDrawable
            val fgBmp = if (isAdaptive) {
                val rawAdaptive = (this as AdaptiveIconDrawable).foreground?.renderAdaptiveLayerBitmap(targetPx)
                if (rawAdaptive != null && hasEnoughOpaquePixels(rawAdaptive, 0.06f)) rawAdaptive else fullBmp
            } else {
                val stripped = stripEdgeWhiteBackground(fullBmp)
                if (hasEnoughOpaquePixels(stripped, 0.08f)) stripped else fullBmp
            }
            val monoBmp = toFrostedMonochromeBitmap(fgBmp)
            GlassIconSet(
                full = fullBmp.asImageBitmap(),
                foreground = fgBmp.asImageBitmap(),
                monochrome = monoBmp.asImageBitmap(),
                isLightForeground = isMostlyLightBitmap(fgBmp)
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun hasEnoughOpaquePixels(src: Bitmap, minRatio: Float): Boolean {
        val w = src.width
        val h = src.height
        if (w <= 0 || h <= 0) return false
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        var opaqueCount = 0
        var total = 0
        var i = 0
        while (i < pixels.size) {
            total++
            if (((pixels[i] ushr 24) and 0xFF) > 40) opaqueCount++
            i += 4
        }
        return total > 0 && (opaqueCount.toFloat() / total.toFloat()) >= minRatio
    }

    private fun isMostlyLightBitmap(src: Bitmap): Boolean {
        val w = src.width
        val h = src.height
        if (w <= 0 || h <= 0) return true
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        var opaqueCount = 0
        var lightCount = 0
        var i = 0
        while (i < pixels.size) {
            val c = pixels[i]
            val a = (c ushr 24) and 0xFF
            if (a > 40) {
                opaqueCount++
                val r = (c ushr 16) and 0xFF
                val g = (c ushr 8) and 0xFF
                val b = c and 0xFF
                val lum = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
                if (lum > 0.72f) lightCount++
            }
            i += 3
        }
        if (opaqueCount == 0) return true
        return (lightCount.toFloat() / opaqueCount.toFloat()) > 0.54f
    }

    private fun Drawable.renderDrawableBitmap(targetPx: Int): Bitmap? {
        return try {
            if (this is BitmapDrawable && bitmap != null && !bitmap.isRecycled) {
                if (bitmap.width <= targetPx && bitmap.height <= targetPx) {
                    bitmap.copy(Bitmap.Config.ARGB_8888, false)
                } else {
                    Bitmap.createScaledBitmap(bitmap, targetPx, targetPx, true)
                }
            } else {
                val created = Bitmap.createBitmap(targetPx, targetPx, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(created)
                setBounds(0, 0, targetPx, targetPx)
                draw(canvas)
                created
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun Drawable.renderAdaptiveLayerBitmap(targetPx: Int): Bitmap? {
        return try {
            val created = Bitmap.createBitmap(targetPx, targetPx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(created)
            // Expand 108dp adaptive bounds slightly so the 72dp safe-zone logo fills the glass tile cleanly
            val expand = (targetPx * 0.22f).toInt()
            setBounds(-expand, -expand, targetPx + expand, targetPx + expand)
            draw(canvas)
            created
        } catch (_: Exception) {
            null
        }
    }

    private fun stripEdgeWhiteBackground(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        if (w < 8 || h < 8) return src
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)

        fun isNearWhiteOpaque(c: Int): Boolean {
            val a = (c ushr 24) and 0xFF
            if (a < 230) return false
            val r = (c ushr 16) and 0xFF
            val g = (c ushr 8) and 0xFF
            val b = c and 0xFF
            val maxC = maxOf(r, g, b)
            val minC = minOf(r, g, b)
            return minC >= 228 && (maxC - minC) <= 24
        }

        val cornerIndices = intArrayOf(
            0,
            w - 1,
            (h - 1) * w,
            (h - 1) * w + (w - 1)
        )
        val whiteCorners = cornerIndices.count { isNearWhiteOpaque(pixels[it]) }
        if (whiteCorners < 3) return src

        val visited = BooleanArray(w * h)
        val queue = IntArray(w * h)
        var head = 0
        var tail = 0

        fun enqueue(idx: Int) {
            if (!visited[idx] && isNearWhiteOpaque(pixels[idx])) {
                visited[idx] = true
                queue[tail++] = idx
            }
        }

        for (x in 0 until w) {
            enqueue(x)
            enqueue((h - 1) * w + x)
        }
        for (y in 0 until h) {
            enqueue(y * w)
            enqueue(y * w + (w - 1))
        }

        while (head < tail) {
            val cur = queue[head++]
            pixels[cur] = 0x00000000
            val x = cur % w
            val y = cur / w
            if (x > 0) enqueue(cur - 1)
            if (x < w - 1) enqueue(cur + 1)
            if (y > 0) enqueue(cur - w)
            if (y < h - 1) enqueue(cur + w)
        }

        return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
    }

    private fun toFrostedMonochromeBitmap(src: Bitmap): Bitmap {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        for (i in pixels.indices) {
            val c = pixels[i]
            val a = (c ushr 24) and 0xFF
            if (a < 8) {
                pixels[i] = 0x00000000
            } else {
                val r = (c ushr 16) and 0xFF
                val g = (c ushr 8) and 0xFF
                val b = c and 0xFF
                val lum = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
                // Preserve subtle translucent depth across colorful petals like Clear Glass style
                val outAlpha = (a * (0.58f + 0.36f * lum)).toInt().coerceIn(0, 245)
                val shade = (232 + (23 * lum).toInt()).coerceIn(232, 255)
                pixels[i] = (outAlpha shl 24) or (shade shl 16) or (shade shl 8) or shade
            }
        }
        return Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
    }

    suspend fun discoverIconPacks(): List<IconPackInfo> = withContext(Dispatchers.IO) {
        val actions = listOf(
            "org.adw.launcher.THEMES",
            "com.novalauncher.THEME",
            "com.gau.go.launcherex.theme"
        )
        val packs = mutableMapOf<String, IconPackInfo>()
        actions.forEach { action ->
            val intent = Intent(action)
            val list = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, 0)
            }
            list.forEach { info ->
                val pkg = info.activityInfo.packageName
                if (pkg != context.packageName && !packs.containsKey(pkg)) {
                    packs[pkg] = IconPackInfo(
                        packageName = pkg,
                        label = info.loadLabel(pm)?.toString().orEmpty().ifBlank { pkg }
                    )
                }
            }
        }
        packs.values.sortedBy { it.label.lowercase() }
    }

    private fun loadIconPackMap(iconPackPackage: String): Map<String, String> {
        val result = mutableMapOf<String, String>()
        try {
            val res = pm.getResourcesForApplication(iconPackPackage)
            val xmlId = res.getIdentifier("appfilter", "xml", iconPackPackage)
            if (xmlId == 0) return emptyMap()
            val parser = res.getXml(xmlId)
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG && parser.name == "item") {
                    val component = parser.getAttributeValue(null, "component").orEmpty()
                    val drawable = parser.getAttributeValue(null, "drawable").orEmpty()
                    if (component.startsWith("ComponentInfo{") && drawable.isNotBlank()) {
                        val cleaned = component.removePrefix("ComponentInfo{").removeSuffix("}")
                        result[cleaned] = drawable
                        val pkgOnly = cleaned.substringBefore("/")
                        if (!result.containsKey(pkgOnly)) {
                            result[pkgOnly] = drawable
                        }
                    }
                }
                event = parser.next()
            }
        } catch (_: Exception) {
            return emptyMap()
        }
        return result
    }

    private fun resolveIcon(
        packRes: Resources?,
        packPkg: String,
        packMap: Map<String, String>,
        pkg: String,
        act: String
    ): Drawable? {
        if (packRes == null || packMap.isEmpty()) return null
        val drawableName = packMap["$pkg/$act"] ?: packMap[pkg] ?: return null
        return try {
            val resId = packRes.getIdentifier(drawableName, "drawable", packPkg)
            if (resId != 0) packRes.getDrawable(resId, null) else null
        } catch (_: Exception) {
            null
        }
    }

    private fun inferCategory(appInfo: ApplicationInfo?, pkg: String, label: String): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && appInfo != null) {
            when (appInfo.category) {
                ApplicationInfo.CATEGORY_SOCIAL -> return "Social"
                ApplicationInfo.CATEGORY_GAME -> return "Jocuri"
                ApplicationInfo.CATEGORY_AUDIO, ApplicationInfo.CATEGORY_VIDEO -> return "Media"
                ApplicationInfo.CATEGORY_IMAGE -> return "Foto"
                ApplicationInfo.CATEGORY_PRODUCTIVITY -> return "Productivitate"
                ApplicationInfo.CATEGORY_NEWS -> return "Știri"
                ApplicationInfo.CATEGORY_MAPS -> return "Hărți"
            }
        }
        val key = "$pkg $label".lowercase()
        return when {
            listOf("dialer", "phone", "call", "sms", "message", "mail", "chat", "whats", "tele").any { it in key } -> "Comunicare"
            listOf("camera", "photo", "gallery", "video", "music", "spot", "tube").any { it in key } -> "Media"
            listOf("chrome", "browser", "firefox", "edge", "web").any { it in key } -> "Web"
            listOf("map", "nav", "uber", "bolt", "waze").any { it in key } -> "Călătorii"
            listOf("calc", "note", "clock", "alarm", "calendar", "doc", "file", "set").any { it in key } -> "Utilitare"
            else -> "General"
        }
    }

    fun getSystemUsageMsMap(): Map<String, Long> {
        if (!hasUsageStatsPermission()) return emptyMap()
        return try {
            val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return emptyMap()
            val end = System.currentTimeMillis()
            val start = end - 7L * 24L * 60L * 60L * 1000L
            usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, end)
                .orEmpty()
                .groupBy { it.packageName }
                .mapValues { entry -> entry.value.sumOf { it.totalTimeInForeground } }
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun readDeviceStatus(biometricLabel: String): DeviceStatus {
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val pct = if (level >= 0 && scale > 0) (level * 100 / scale) else 100
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL

        return DeviceStatus(
            batteryPercent = pct.coerceIn(0, 100),
            charging = charging,
            isDefaultLauncher = isDefaultLauncher(),
            hasNotificationAccess = hasNotificationAccess(),
            hasUsageStatsAccess = hasUsageStatsPermission(),
            biometricCapabilityLabel = biometricLabel
        )
    }

    fun isDefaultLauncher(): Boolean {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.resolveActivity(intent, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        }
        return info?.activityInfo?.packageName == context.packageName
    }

    fun hasNotificationAccess(): Boolean {
        return NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)
    }

    fun hasUsageStatsPermission(): Boolean {
        return try {
            val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
            val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
            } else {
                @Suppress("DEPRECATION")
                appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
            }
            mode == AppOpsManager.MODE_ALLOWED
        } catch (_: Exception) {
            false
        }
    }

    fun launchApp(packageName: String): Boolean {
        return try {
            val intent = pm.getLaunchIntentForPackage(packageName) ?: return false
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun openAppInfo(packageName: String) {
        try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    fun uninstallApp(packageName: String) {
        try {
            val intent = Intent(Intent.ACTION_DELETE).apply {
                data = Uri.parse("package:$packageName")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    fun openWebSearch(query: String) {
        try {
            val intent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://www.google.com/search?q=${Uri.encode(query)}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    private fun startSettingsWithFallback(primaryAction: String) {
        val candidates = listOf(
            Intent(primaryAction).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        for (intent in candidates) {
            try {
                context.startActivity(intent)
                return
            } catch (_: Exception) {
            }
        }
    }

    fun openNotificationAccessSettings() {
        startSettingsWithFallback(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
    }

    fun openUsageAccessSettings() {
        startSettingsWithFallback(Settings.ACTION_USAGE_ACCESS_SETTINGS)
    }

    fun openDefaultLauncherSettings() {
        startSettingsWithFallback(Settings.ACTION_HOME_SETTINGS)
    }

    fun getIconPackComponent(packPkg: String): ComponentName? {
        return try {
            val launch = pm.getLaunchIntentForPackage(packPkg)
            launch?.component
        } catch (_: Exception) {
            null
        }
    }
}

/**
 * Ultra-fast recursive-descent inline calculator for Global Search (supports +, -, *, /, parentheses).
 */
fun evaluateInlineMath(raw: String): String? {
    val expr = raw.replace("×", "*").replace("÷", "/").replace(",", ".").replace(" ", "")
    if (expr.length < 3 || !expr.any { it in "+-*/" } || !expr.all { it.isDigit() || it in "+-*/.()" }) {
        return null
    }
    return try {
        val result = InlineMathParser(expr).parseAll()
        if (result.isNaN() || result.isInfinite()) null
        else if (result == result.toLong().toDouble()) result.toLong().toString()
        else String.format(java.util.Locale.US, "%.4f", result).trimEnd('0').trimEnd('.')
    } catch (_: Exception) {
        null
    }
}

private class InlineMathParser(private val expr: String) {
    private var pos = 0

    private fun peek(): Char = if (pos < expr.length) expr[pos] else '\u0000'

    fun parseAll(): Double = parseExpression().also {
        if (pos != expr.length) throw IllegalArgumentException("Trailing chars")
    }

    private fun parseExpression(): Double {
        var value = parseTerm()
        while (pos < expr.length) {
            when (peek()) {
                '+' -> { pos++; value += parseTerm() }
                '-' -> { pos++; value -= parseTerm() }
                else -> return value
            }
        }
        return value
    }

    private fun parseTerm(): Double {
        var value = parseFactor()
        while (pos < expr.length) {
            when (peek()) {
                '*' -> { pos++; value *= parseFactor() }
                '/' -> {
                    pos++
                    val d = parseFactor()
                    if (d == 0.0) throw ArithmeticException("Divide by zero")
                    value /= d
                }
                else -> return value
            }
        }
        return value
    }

    private fun parseFactor(): Double = when (peek()) {
        '+' -> { pos++; parseFactor() }
        '-' -> { pos++; -parseFactor() }
        '(' -> {
            pos++
            val v = parseExpression()
            if (peek() != ')') throw IllegalArgumentException("Unclosed paren")
            pos++
            v
        }
        else -> {
            val start = pos
            while (pos < expr.length && (expr[pos].isDigit() || expr[pos] == '.')) pos++
            if (start == pos) throw IllegalArgumentException("Expected number")
            expr.substring(start, pos).toDouble()
        }
    }
}
