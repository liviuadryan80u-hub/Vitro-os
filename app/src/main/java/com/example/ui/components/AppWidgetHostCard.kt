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
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.LocalGlassConfig
import com.example.ui.theme.LocalVitroStrings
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
 * Properly calls updateAppWidgetSize so Samsung/Google/System widgets lay out edge-to-edge,
 * and hides resize/pin chrome behind an optional Edit pill for clean visual polish.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NativeAppWidgetCard(
    widgetIds: List<Int>,
    onWidgetAdded: (Int) -> Unit,
    onWidgetRemoved: (Int) -> Unit,
    widgetHeights: Map<Int, Int> = emptyMap(),
    homeWidgetIds: List<Int> = emptyList(),
    onSetWidgetHeight: (widgetId: Int, heightDp: Int) -> Unit = { _, _ -> },
    onTogglePinHome: (widgetId: Int) -> Unit = {},
    showHeader: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val density = LocalDensity.current
    val glass = LocalGlassConfig.current
    val strings = LocalVitroStrings.current
    val appWidgetManager = remember(appContext) { AppWidgetManager.getInstance(appContext) }
    val appWidgetHost = remember(appContext) { AppWidgetHost(appContext, VITRO_APPWIDGET_HOST_ID) }

    var showPicker by remember { mutableStateOf(false) }
    var editingWidgets by remember { mutableStateOf(false) }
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

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (showHeader) {
            GlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                elevatedAlphaBoost = 0.10f
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Widgets, contentDescription = null, tint = glass.accentText, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (widgetIds.isEmpty()) strings.androidWidgetsTitle else "${strings.androidWidgetsTitle} (${widgetIds.size})",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (widgetIds.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        if (editingWidgets) glass.accent.copy(alpha = if (glass.isDarkGlass) 0.34f else 0.24f)
                                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)
                                    )
                                    .clickable { editingWidgets = !editingWidgets }
                                    .padding(horizontal = 11.dp, vertical = 7.dp)
                                    .testTag("toggle_edit_native_widgets"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (editingWidgets) Icons.Rounded.Check else Icons.Rounded.Edit,
                                    contentDescription = if (editingWidgets) strings.doneBtn else strings.editBtn,
                                    tint = glass.accentText,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (editingWidgets) strings.doneBtn else strings.editBtn,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (editingWidgets) glass.accentText else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(50))
                                .background(glass.accent.copy(alpha = if (glass.isDarkGlass) 0.32f else 0.22f))
                                .clickable {
                                    widgetError = null
                                    showPicker = true
                                }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                                .testTag("add_native_widget_button"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = glass.accentText, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.addBtn, style = MaterialTheme.typography.labelMedium, color = glass.accentText)
                        }
                    }
                }
            }
        }

        if (!widgetError.isNullOrBlank()) {
            Text(
                text = widgetError.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        if (widgetIds.isEmpty()) {
            GlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                elevatedAlphaBoost = 0.02f
            ) {
                Text(
                    text = strings.widgetsEmptyHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp)
                )
            }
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
                        info.minHeight.toDp().value.coerceIn(112f, 220f).toInt()
                    }
                    val heightInt = (widgetHeights[widgetId] ?: defaultHeight).coerceIn(88, 340)
                    val heightDp = heightInt.dp
                    val pinnedHome = widgetId in homeWidgetIds
                    var measuredWidthDp by remember(widgetId) { mutableIntStateOf(340) }

                    GlassSurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        elevatedAlphaBoost = 0.04f
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = if (showHeader) 8.dp else 4.dp, vertical = if (showHeader) 8.dp else 4.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            AndroidView(
                                factory = { ctx ->
                                    val safeCtx = ctx.findActivity() ?: ctx
                                    try {
                                        appWidgetHost.createView(safeCtx, widgetId, info).apply {
                                            setAppWidget(widgetId, info)
                                            setPadding(0, 0, 0, 0)
                                            updateAppWidgetSize(Bundle(), measuredWidthDp, heightInt, measuredWidthDp, heightInt)
                                        }
                                    } catch (_: Exception) {
                                        AppWidgetHostView(safeCtx)
                                    }
                                },
                                update = { hostView ->
                                    try {
                                        hostView.updateAppWidgetSize(Bundle(), measuredWidthDp, heightInt, measuredWidthDp, heightInt)
                                    } catch (_: Exception) {
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(heightDp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .onSizeChanged { sz ->
                                        val wDp = with(density) { sz.width.toDp().value.toInt() }.coerceAtLeast(160)
                                        if (wDp != measuredWidthDp) {
                                            measuredWidthDp = wDp
                                        }
                                    }
                            )

                            AnimatedVisibility(visible = showHeader && editingWidgets) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp, start = 6.dp, end = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${info.loadLabel(context.packageManager)} • ${heightInt}dp",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(
                                                onClick = { onTogglePinHome(widgetId) },
                                                modifier = Modifier.testTag("widget_pin_home_$widgetId")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.PushPin,
                                                    contentDescription = if (pinnedHome) "Scoate widgetul de pe Home" else "Afișează widgetul pe Home",
                                                    tint = if (pinnedHome) glass.accentText else MaterialTheme.colorScheme.onSurfaceVariant,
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
                                                Icon(
                                                    Icons.Rounded.Close,
                                                    contentDescription = "Elimină widget",
                                                    tint = MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                    Slider(
                                        value = heightInt.toFloat(),
                                        onValueChange = { onSetWidgetHeight(widgetId, it.toInt()) },
                                        valueRange = 84f..360f,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("widget_height_slider_$widgetId")
                                    )
                                }
                            }
                        }
                    }
                } else {
                    GlassSurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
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

/**
 * Renders a single native Android AppWidget inside a Liquid Glass card at any free DIY width/height.
 */
@Composable
fun SingleNativeWidgetBox(
    widgetId: Int,
    heightDp: Int,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val density = LocalDensity.current
    val appWidgetManager = remember(appContext) { AppWidgetManager.getInstance(appContext) }
    val appWidgetHost = remember(appContext) { AppWidgetHost(appContext, VITRO_APPWIDGET_HOST_ID) }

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

    val info = remember(widgetId) {
        try {
            appWidgetManager.getAppWidgetInfo(widgetId)
        } catch (_: Exception) {
            null
        }
    } ?: return

    val safeHeight = heightDp.coerceIn(84, 380)
    var measuredWidthDp by remember(widgetId) { mutableIntStateOf(300) }

    GlassSurface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        elevatedAlphaBoost = 0.04f
    ) {
        AndroidView(
            factory = { ctx ->
                val safeCtx = ctx.findActivity() ?: ctx
                try {
                    appWidgetHost.createView(safeCtx, widgetId, info).apply {
                        setAppWidget(widgetId, info)
                        setPadding(0, 0, 0, 0)
                        updateAppWidgetSize(Bundle(), measuredWidthDp, safeHeight, measuredWidthDp, safeHeight)
                    }
                } catch (_: Exception) {
                    AppWidgetHostView(safeCtx)
                }
            },
            update = { hostView ->
                try {
                    hostView.updateAppWidgetSize(Bundle(), measuredWidthDp, safeHeight, measuredWidthDp, safeHeight)
                } catch (_: Exception) {
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp)
                .height(safeHeight.dp)
                .clip(RoundedCornerShape(18.dp))
                .onSizeChanged { sz ->
                    val wDp = with(density) { sz.width.toDp().value.toInt() }.coerceAtLeast(110)
                    if (wDp != measuredWidthDp) {
                        measuredWidthDp = wDp
                    }
                }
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
            val strings = LocalVitroStrings.current
            Text(strings.chooseWidgetTitle, style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(strings.searchWidgetPlaceholder) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            when {
                loading -> Text(
                    text = strings.loadingWidgets,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
                filtered.isEmpty() -> Text(
                    text = strings.noWidgetsFound,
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
