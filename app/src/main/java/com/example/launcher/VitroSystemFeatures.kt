package com.example.launcher

import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.net.Uri
import android.os.Build
import android.os.Process
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Extracts a vibrant, accessible accent hex color from a selected wallpaper file
 * or system WallpaperManager colors (API 27+) without extra dependencies.
 */
object DynamicPaletteExtractor {

    suspend fun copyWallpaperAndExtractHex(context: Context, sourceUri: Uri): Pair<String, String>? =
        withContext(Dispatchers.IO) {
            try {
                val destFile = File(context.filesDir, "custom_wallpaper.jpg")
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    FileOutputStream(destFile).use { output ->
                        input.copyTo(output)
                    }
                } ?: return@withContext null

                val accent = extractAccentFromFile(destFile) ?: extractSystemWallpaperHex(context) ?: "#38BDF8"
                destFile.toURI().toString() to accent
            } catch (_: Exception) {
                null
            }
        }

    suspend fun copyMultipleWallpapers(context: Context, sourceUris: List<Uri>): List<String> =
        withContext(Dispatchers.IO) {
            if (sourceUris.isEmpty()) return@withContext emptyList()
            val dir = File(context.filesDir, "wallpapers").apply { if (!exists()) mkdirs() }
            val stamp = System.currentTimeMillis()
            buildList {
                sourceUris.take(12).forEachIndexed { idx, uri ->
                    try {
                        val dest = File(dir, "wp_${stamp}_$idx.jpg")
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            FileOutputStream(dest).use { output ->
                                input.copyTo(output)
                            }
                            if (dest.length() > 0L) add(dest.toURI().toString())
                        }
                    } catch (_: Exception) {
                    }
                }
            }
        }

    suspend fun extractAccentForLocalUri(context: Context, localUri: String): String =
        withContext(Dispatchers.IO) {
            try {
                val path = Uri.parse(localUri).path
                if (!path.isNullOrBlank()) {
                    val f = File(path)
                    if (f.exists()) {
                        return@withContext extractAccentFromFile(f) ?: extractSystemWallpaperHex(context) ?: "#38BDF8"
                    }
                }
                extractSystemWallpaperHex(context) ?: "#38BDF8"
            } catch (_: Exception) {
                "#38BDF8"
            }
        }

    fun deleteLocalWallpaperFile(localUri: String) {
        try {
            val path = Uri.parse(localUri).path ?: return
            val f = File(path)
            if (f.exists() && f.absolutePath.contains("wallpapers")) {
                f.delete()
            }
        } catch (_: Exception) {
        }
    }

    fun extractSystemWallpaperHex(context: Context): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1) return null
        return try {
            val wm = WallpaperManager.getInstance(context)
            val colors = wm.getWallpaperColors(WallpaperManager.FLAG_SYSTEM) ?: return null
            val primary = colors.primaryColor.toArgb()
            boostForGlassAccent(primary)
        } catch (_: Exception) {
            null
        }
    }

    private fun extractAccentFromFile(file: File): String? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            var sample = 1
            while (bounds.outWidth / sample > 96 || bounds.outHeight / sample > 96) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val bmp = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return null
            var bestColor = Color.parseColor("#38BDF8")
            var bestScore = -1f
            val hsv = FloatArray(3)
            val stepX = (bmp.width / 24).coerceAtLeast(1)
            val stepY = (bmp.height / 24).coerceAtLeast(1)
            var y = 0
            while (y < bmp.height) {
                var x = 0
                while (x < bmp.width) {
                    val px = bmp.getPixel(x, y)
                    Color.colorToHSV(px, hsv)
                    val sat = hsv[1]
                    val value = hsv[2]
                    if (value in 0.28f..0.95f && sat >= 0.22f) {
                        val score = sat * (1f - kotlin.math.abs(value - 0.68f))
                        if (score > bestScore) {
                            bestScore = score
                            bestColor = px
                        }
                    }
                    x += stepX
                }
                y += stepY
            }
            bmp.recycle()
            boostForGlassAccent(bestColor)
        } catch (_: Exception) {
            null
        }
    }

    private fun boostForGlassAccent(rawColor: Int): String {
        val hsv = FloatArray(3)
        Color.colorToHSV(rawColor, hsv)
        hsv[1] = hsv[1].coerceIn(0.45f, 0.85f)
        hsv[2] = hsv[2].coerceIn(0.68f, 0.96f)
        val rgb = Color.HSVToColor(hsv) and 0xFFFFFF
        return String.format("#%06X", rgb)
    }

    data class WallpaperAnalysis(
        val isDark: Boolean,
        val avgLuminance: Float,
        val recommendedDimAlpha: Float
    )

    suspend fun detectLocalWallpaperIsDark(wallpaperUri: String): Boolean =
        analyzeLocalWallpaper(wallpaperUri).isDark

    suspend fun analyzeLocalWallpaper(wallpaperUri: String): WallpaperAnalysis = withContext(Dispatchers.IO) {
        val defaultAnalysis = WallpaperAnalysis(isDark = true, avgLuminance = 0.25f, recommendedDimAlpha = 0.24f)
        if (wallpaperUri.isBlank()) return@withContext defaultAnalysis
        try {
            val path = Uri.parse(wallpaperUri).path ?: return@withContext defaultAnalysis
            val file = File(path)
            if (!file.exists()) return@withContext defaultAnalysis
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            var sample = 1
            while (bounds.outWidth / sample > 64 || bounds.outHeight / sample > 64) {
                sample *= 2
            }
            val bmp = BitmapFactory.decodeFile(
                file.absolutePath,
                BitmapFactory.Options().apply { inSampleSize = sample }
            ) ?: return@withContext defaultAnalysis
            var weightedLumSum = 0.0
            var weightSum = 0.0
            var brightRatioCount = 0
            var sqSum = 0.0
            var rawCount = 0
            val hsv = FloatArray(3)
            val stepX = (bmp.width / 18).coerceAtLeast(1)
            val stepY = (bmp.height / 18).coerceAtLeast(1)
            var y = 0
            while (y < bmp.height) {
                val yFrac = y.toFloat() / bmp.height.coerceAtLeast(1).toFloat()
                // Slightly weight center/upper-middle so luminous subjects (e.g. bright teal/pastel faces) trigger Day mode accurately
                val weight = if (yFrac in 0.15f..0.75f) 1.35 else 1.0
                var x = 0
                while (x < bmp.width) {
                    val px = bmp.getPixel(x, y)
                    val r = Color.red(px) / 255.0
                    val g = Color.green(px) / 255.0
                    val b = Color.blue(px) / 255.0
                    val lum = 0.2126 * r + 0.7152 * g + 0.0722 * b
                    Color.colorToHSV(px, hsv)
                    val effective = lum * 0.72 + hsv[2] * 0.28
                    if (effective >= 0.45) brightRatioCount++
                    weightedLumSum += effective * weight
                    weightSum += weight
                    sqSum += lum * lum
                    rawCount++
                    x += stepX
                }
                y += stepY
            }
            bmp.recycle()
            if (weightSum == 0.0 || rawCount == 0) return@withContext defaultAnalysis
            val avg = (weightedLumSum / weightSum).toFloat().coerceIn(0f, 1f)
            val brightFraction = brightRatioCount.toFloat() / rawCount.toFloat()
            val variance = ((sqSum / rawCount) - (avg * avg)).coerceAtLeast(0.0)
            val stdDev = kotlin.math.sqrt(variance).toFloat()
            // Dark only when genuinely dark overall (so vibrant teal/cyan/pastel wallpapers switch to Day Mode as requested)
            val isDark = avg < 0.40f && brightFraction < 0.42f
            val recommendedDim = when {
                isDark && avg < 0.22f -> 0.16f
                isDark -> 0.24f
                stdDev > 0.22f -> 0.14f
                else -> 0.10f
            }
            WallpaperAnalysis(isDark = isDark, avgLuminance = avg, recommendedDimAlpha = recommendedDim)
        } catch (_: Exception) {
            defaultAnalysis
        }
    }
}

/**
 * Reads active media sessions via MediaSessionManager when Notification Access is enabled,
 * enabling real Play/Pause/Prev/Next controls inside VitroOS Liquid Glass widgets.
 */
class MediaControllerHelper(private val context: Context) {

    private fun listenerComponent(): ComponentName =
        ComponentName(context, VitroNotificationListenerService::class.java)

    private fun activeController(): MediaController? {
        return try {
            val msm = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager ?: return null
            val controllers = msm.getActiveSessions(listenerComponent())
            controllers.firstOrNull {
                it.playbackState?.state == PlaybackState.STATE_PLAYING
            } ?: controllers.firstOrNull()
        } catch (_: SecurityException) {
            null
        } catch (_: Exception) {
            null
        }
    }

    fun readCurrentState(): MediaTrackState {
        val controller = activeController() ?: return MediaTrackState()
        val meta = controller.metadata
        val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty()
            .ifBlank { meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE).orEmpty() }
        val rawArtist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST).orEmpty()
            .ifBlank { meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST).orEmpty() }
        val appLabel = resolveFriendlyAppLabel(controller.packageName)
        val cleanArtist = when {
            rawArtist.isBlank() -> appLabel
            '.' in rawArtist && ' ' !in rawArtist -> resolveFriendlyAppLabel(rawArtist)
            else -> rawArtist
        }
        val playing = controller.playbackState?.state == PlaybackState.STATE_PLAYING
        return MediaTrackState(
            title = title.ifBlank { "Redare activă" },
            artist = cleanArtist,
            packageName = controller.packageName.orEmpty(),
            isPlaying = playing,
            hasActiveController = true
        )
    }

    private fun resolveFriendlyAppLabel(packageName: String?): String {
        val pkg = packageName?.trim().orEmpty()
        if (pkg.isBlank()) return "Redare media"
        return try {
            val pm = context.packageManager
            val appInfo = pm.getApplicationInfo(pkg, 0)
            pm.getApplicationLabel(appInfo).toString().ifBlank { cleanPackageFallback(pkg) }
        } catch (_: Exception) {
            cleanPackageFallback(pkg)
        }
    }

    private fun cleanPackageFallback(pkg: String): String {
        val lower = pkg.lowercase()
        return when {
            "googlequicksearchbox" in lower -> "Google"
            "youtube" in lower && "music" in lower -> "YouTube Music"
            "youtube" in lower -> "YouTube"
            "spotify" in lower -> "Spotify"
            "samsung" in lower && "music" in lower -> "Samsung Music"
            "apple" in lower -> "Apple Music"
            "soundcloud" in lower -> "SoundCloud"
            else -> pkg.substringAfterLast('.').replaceFirstChar { it.uppercase() }.ifBlank { "Media" }
        }
    }

    fun togglePlayPause() {
        val controller = activeController() ?: return
        try {
            if (controller.playbackState?.state == PlaybackState.STATE_PLAYING) {
                controller.transportControls.pause()
            } else {
                controller.transportControls.play()
            }
        } catch (_: Exception) {
        }
    }

    fun skipNext() {
        try {
            activeController()?.transportControls?.skipToNext()
        } catch (_: Exception) {
        }
    }

    fun skipPrevious() {
        try {
            activeController()?.transportControls?.skipToPrevious()
        } catch (_: Exception) {
        }
    }
}

/**
 * Loads real Android app shortcuts (API 25+) when VitroOS is set as the default launcher.
 */
object AppShortcutHelper {

    fun loadShortcuts(context: Context, packageName: String): List<AppShortcutInfo> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return emptyList()
        return try {
            val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps ?: return emptyList()
            val query = LauncherApps.ShortcutQuery().apply {
                setPackage(packageName)
                setQueryFlags(
                    LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED
                )
            }
            val list = launcherApps.getShortcuts(query, Process.myUserHandle()).orEmpty()
            val dpi = context.resources.displayMetrics.densityDpi
            list.take(4).map { sc ->
                val iconDrawable = try {
                    launcherApps.getShortcutIconDrawable(sc, dpi)
                } catch (_: Exception) {
                    null
                }
                AppShortcutInfo(
                    id = sc.id,
                    packageName = sc.getPackage(),
                    label = (sc.shortLabel ?: sc.longLabel ?: sc.id).toString(),
                    iconBitmap = iconDrawable?.toSmallBitmap(72)?.asImageBitmap()
                )
            }
        } catch (_: SecurityException) {
            emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun startShortcut(context: Context, packageName: String, shortcutId: String): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return false
        return try {
            val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps ?: return false
            launcherApps.startShortcut(packageName, shortcutId, null, null, Process.myUserHandle())
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun Drawable.toSmallBitmap(px: Int): Bitmap? {
        return try {
            if (this is BitmapDrawable && bitmap != null && !bitmap.isRecycled) {
                bitmap
            } else {
                val bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                setBounds(0, 0, canvas.width, canvas.height)
                draw(canvas)
                bmp
            }
        } catch (_: Exception) {
            null
        }
    }
}
