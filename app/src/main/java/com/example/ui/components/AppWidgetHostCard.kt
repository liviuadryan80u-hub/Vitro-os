package com.example.ui.components

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.LocalGlassConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val VITRO_APPWIDGET_HOST_ID = 0x564954 // "VIT"

private data class WidgetProviderEntry(
    val info: AppWidgetProviderInfo,
    val label: String,
    val appLabel: String,
    val sizeLabel: String,
    val previewBitmap: ImageBitmap?
)

/**
 * Crash-safe Android AppWidgetHost card with a built-in Liquid Glass widget picker.
 * Uses bindAppWidgetIdIfAllowed + ACTION_APPWIDGET_BIND (instead of ACTION_APPWIDGET_PICK)
 * so Calendar, Weather, Clock, Spotify, and any installed widget bind cleanly without force-closing.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NativeAppWidgetCard(
    widgetIds: List<Int>,
    onWidgetAdded: (Int) -> Unit,
    onWidgetRemoved: (Int) -> Unit,
    widgetHeights: Map<Int, Int> = emptyMap(),
    homeWidgetIds: List<Int> = emptyList(),
    onResizeWidget: (widgetId: Int, deltaDp: Int) -> Unit = { _, _ -> },
    onTogglePinHome: (widgetId: Int) -> Unit = {},
    showHeader: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val density = LocalDensity.current
    val glass = LocalGlassConfig.current
    val appWidgetManager = remember(appContext) { AppWidgetManager.getInstance(appContext) }
    val appWidgetHost = remember(appContext) { AppWidgetHost(appContext, VITRO_APPWIDGET_HOST_ID) }

    var showPicker by remember { mutableStateOf(false) }
    var widgetError by remember { mutableStateOf<String?>(null) }
    var pendingWidgetId by remember { mutableIntStateOf(AppWidgetManager.INVALID_APPWIDGET_ID) }
    var pendingProvider by remember { mutableStateOf<AppWidgetProviderInfo?>(null) }

    DisposableEffect(appWidgetHost) {
        try {
            appWidgetHost.startListening()
        } catch (_: Exception) {
        }
        onDispose {
            try {
                appWidgetHost.stopListening()
            } catch (_: Exception) {
            }
        }
    }

    fun cleanupId(id: Int) {
        if (id != AppWidgetManager.INVALID_APPWIDGET_ID) {
            try {
                appWidgetHost.deleteAppWidgetId(id)
            } catch (_: Exception) {
            }
        }
    }

    val configureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val id = pendingWidgetId
        pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
        pendingProvider = null
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) return@rememberLauncherForActivityResult
        if (result.resultCode == Activity.RESULT_OK) {
            widgetError = null
            onWidgetAdded(id)
        } else {
            // Some widgets cancel configure only because user tapped back — clean up safely.
            cleanupId(id)
        }
    }

    fun finalizeOrConfigure(widgetId: Int, info: AppWidgetProviderInfo) {
        val cfg = info.configure
        if (cfg != null) {
            val cfgIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                component = cfg
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
            }
            val canLaunch = try {
                cfgIntent.resolveActivity(appContext.packageManager) != null
            } catch (_: Exception) {
                false
            }
            if (canLaunch) {
                pendingWidgetId = widgetId
                pendingProvider = info
                try {
                    configureLauncher.launch(cfgIntent)
                    return
                } catch (_: Exception) {
                    // Fall through to adding widget directly without config screen
                }
            }
        }
        pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
        pendingProvider = null
        widgetError = null
        onWidgetAdded(widgetId)
    }

    val bindLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val id = pendingWidgetId
        val info = pendingProvider
        if (result.resultCode == Activity.RESULT_OK && id != AppWidgetManager.INVALID_APPWIDGET_ID && info != null) {
            finalizeOrConfigure(id, info)
        } else {
            cleanupId(id)
            pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
            pendingProvider = null
            if (result.resultCode != Activity.RESULT_CANCELED) {
                widgetError = "Permisiunea pentru acest widget nu a fost acordată."
            }
        }
    }

    fun bindProvider(info: AppWidgetProviderInfo) {
        widgetError = null
        showPicker = false
        val newId = try {
            appWidgetHost.allocateAppWidgetId()
        } catch (e: Exception) {
            widgetError = "Nu s-a putut aloca spațiu pentru widget."
            return
        }

        val boundDirectly = try {
            appWidgetManager.bindAppWidgetIdIfAllowed(newId, info.provider)
        } catch (_: Exception) {
            false
        }

        if (boundDirectly) {
            finalizeOrConfigure(newId, info)
            return
        }

        pendingWidgetId = newId
        pendingProvider = info
        try {
            val bindIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, newId)
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, info.profile)
            }
            bindLauncher.launch(bindIntent)
        } catch (e: Exception) {
            cleanupId(newId)
            pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
            pendingProvider = null
            widgetError = "Android nu permite fixarea acestui widget aici."
        }
    }

    GlassSurface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        elevatedAlphaBoost = 0.04f
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = if (showHeader) 14.dp else 4.dp,
                vertical = if (showHeader) 14.dp else 6.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (showHeader) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Widgets, contentDescription = null, tint = glass.accent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Widgeturi Android native", style = MaterialTheme.typography.titleMedium)
                    }
                    FilledTonalButton(
                        onClick = {
                            widgetError = null
                            showPicker = true
                        },
                        modifier = Modifier.testTag("add_native_widget_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Adaugă")
                    }
                }
            }

            if (!widgetError.isNullOrBlank()) {
                Text(
                    text = widgetError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            if (widgetIds.isEmpty()) {
                Text(
                    text = "Atinge „Adaugă” pentru a alege orice widget instalat (Calendar, Vreme, Ceas, Spotify, Samsung etc.).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                widgetIds.forEach { widgetId ->
                    val info = remember(widgetId) {
                        try {
                            appWidgetManager.getAppWidgetInfo(widgetId)
                        } catch (_: Exception) {
                            null
                        }
                    }
                    if (info != null) {
                        val defaultHeight = with(density) {
                            info.minHeight.toDp().value.coerceIn(104f, 260f).toInt()
                        }
                        val heightDp = (widgetHeights[widgetId] ?: defaultHeight).coerceIn(96, 320).dp
                        val pinnedHome = widgetId in homeWidgetIds
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            AndroidView(
                                factory = { ctx ->
                                    val safeCtx = ctx.findActivity() ?: ctx
                                    try {
                                        appWidgetHost.createView(safeCtx, widgetId, info).apply {
                                            setAppWidget(widgetId, info)
                                            setPadding(0, 0, 0, 0)
                                        }
                                    } catch (_: Exception) {
                                        AppWidgetHostView(safeCtx)
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(heightDp)
                            )
                            if (showHeader) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${heightDp.value.toInt()} dp",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f).padding(start = 6.dp)
                                    )
                                    IconButton(
                                        onClick = { onResizeWidget(widgetId, -32) },
                                        modifier = Modifier.testTag("widget_shrink_$widgetId")
                                    ) {
                                        Icon(Icons.Rounded.Remove, contentDescription = "Micșorează widget", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        onClick = { onResizeWidget(widgetId, +32) },
                                        modifier = Modifier.testTag("widget_grow_$widgetId")
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = "Mărește widget", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        onClick = { onTogglePinHome(widgetId) },
                                        modifier = Modifier.testTag("widget_pin_home_$widgetId")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PushPin,
                                            contentDescription = if (pinnedHome) "Scoate widgetul de pe Home" else "Afișează widgetul pe Home",
                                            tint = if (pinnedHome) glass.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            cleanupId(widgetId)
                                            onWidgetRemoved(widgetId)
                                        },
                                        modifier = Modifier.testTag("widget_remove_$widgetId")
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Elimină widget", modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Widget indisponibil (aplicația a fost actualizată).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { onWidgetRemoved(widgetId) }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Elimină widget")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPicker) {
        WidgetPickerBottomSheet(
            appWidgetManager = appWidgetManager,
            onSelect = ::bindProvider,
            onDismiss = { showPicker = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WidgetPickerBottomSheet(
    appWidgetManager: AppWidgetManager,
    onSelect: (AppWidgetProviderInfo) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val densityDpi = context.resources.displayMetrics.densityDpi
    val density = LocalDensity.current.density
    var query by remember { mutableStateOf("") }
    var providers by remember { mutableStateOf<List<WidgetProviderEntry>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }

    androidx.compose.runtime.LaunchedEffect(appWidgetManager) {
        providers = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val raw = try {
                appWidgetManager.installedProviders.orEmpty()
            } catch (_: Exception) {
                emptyList()
            }
            raw.mapNotNull { info ->
                try {
                    val label = info.loadLabel(pm).orEmpty().ifBlank { info.provider.shortClassName }
                    val appLabel = try {
                        val ai = pm.getApplicationInfo(info.provider.packageName, 0)
                        pm.getApplicationLabel(ai).toString()
                    } catch (_: Exception) {
                        info.provider.packageName
                    }
                    val cols = ((info.minWidth / density + 30f) / 70f).toInt().coerceIn(1, 5)
                    val rows = ((info.minHeight / density + 30f) / 70f).toInt().coerceIn(1, 5)
                    val drawable = try {
                        info.loadPreviewImage(context, densityDpi) ?: info.loadIcon(context, densityDpi)
                    } catch (_: Exception) {
                        null
                    }
                    WidgetProviderEntry(
                        info = info,
                        label = label,
                        appLabel = appLabel,
                        sizeLabel = "${cols}×${rows}",
                        previewBitmap = drawable?.toPreviewBitmap(200)
                    )
                } catch (_: Exception) {
                    null
                }
            }.sortedWith(compareBy({ it.appLabel.lowercase() }, { it.label.lowercase() }))
        }
        loading = false
    }

    val filtered = remember(providers, query) {
        val q = query.trim().lowercase()
        if (q.isBlank()) providers else providers.filter {
            it.label.lowercase().contains(q) || it.appLabel.lowercase().contains(q)
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Alege un widget", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Caută widget…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            when {
                loading -> Text(
                    text = "Se încarcă widgeturile disponibile…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
                filtered.isEmpty() -> Text(
                    text = "Nu s-au găsit widgeturi instalate.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
                else -> LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 12.dp)
                ) {
                    items(
                        filtered,
                        key = { "${it.info.provider.packageName}/${it.info.provider.className}" }
                    ) { entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
                                .clickable { onSelect(entry.info) }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (entry.previewBitmap != null) {
                                    Image(
                                        bitmap = entry.previewBitmap,
                                        contentDescription = entry.label,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.size(48.dp)
                                    )
                                } else {
                                    Icon(Icons.Rounded.Widgets, contentDescription = null)
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${entry.appLabel} • ${entry.sizeLabel}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun Drawable.toPreviewBitmap(maxPx: Int): ImageBitmap? {
    return try {
        val bmp = if (this is BitmapDrawable && bitmap != null && !bitmap.isRecycled) {
            bitmap
        } else {
            val w = if (intrinsicWidth > 0) intrinsicWidth.coerceAtMost(maxPx) else 96
            val h = if (intrinsicHeight > 0) intrinsicHeight.coerceAtMost(maxPx) else 96
            val created = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(created)
            setBounds(0, 0, canvas.width, canvas.height)
            draw(canvas)
            created
        }
        bmp.asImageBitmap()
    } catch (_: Exception) {
        null
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
