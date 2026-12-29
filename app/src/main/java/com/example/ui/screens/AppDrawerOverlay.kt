package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppFolder
import com.example.data.IconStyle
import com.example.data.LauncherSettings
import com.example.data.getAppCheckDebugToken
import com.example.launcher.InstalledApp
import com.example.ui.components.AppIconItem
import com.example.ui.components.StyledAppIcon
import androidx.compose.runtime.CompositionLocalProvider
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.LiquidGlassBackdrop
import com.example.ui.theme.LocalGlassConfig
import com.example.ui.theme.LocalInsideOverlay
import com.example.ui.theme.LocalVitroStrings
import kotlinx.coroutines.launch

@Composable
fun AppDrawerOverlay(
    settings: LauncherSettings,
    visibleApps: List<InstalledApp>,
    folders: List<AppFolder>,
    lockedPackages: Set<String>,
    aiLoading: Boolean,
    aiError: String?,
    onClose: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit = {},
    onOrganizeAi: () -> Unit,
    onLocalSort: () -> Unit,
    onCreateFolder: (String, List<String>) -> Unit,
    onOpenFolder: (AppFolder) -> Unit,
    onDeleteFolder: (String) -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onAppLongClick: (InstalledApp) -> Unit,
    onOpenAiKeySettings: () -> Unit = {}
) {
    BackHandler(onBack = onClose)

    val context = LocalContext.current
    val glass = LocalGlassConfig.current
    val strings = LocalVitroStrings.current
    val scope = rememberCoroutineScope()
    val gridState = rememberLazyGridState()
    val iconStyle = IconStyle.fromRaw(settings.activeIconStyle)
    val cols = settings.gridColumns.toInt().coerceIn(3, 6)
    val iconSize = (52f * settings.iconScale.toFloat()).coerceIn(38f, 68f).dp

    var selectedTab by remember { mutableStateOf("SMART") } // SMART, FOLDERS
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var tokenCopied by remember { mutableStateOf(false) }

    val sortedApps = remember(visibleApps) {
        visibleApps.sortedWith(
            compareByDescending<InstalledApp> { it.habitScore }
                .thenBy { it.label.lowercase() }
        )
    }

    val byPkg = remember(visibleApps) { visibleApps.associateBy { it.packageName } }

    CompositionLocalProvider(LocalInsideOverlay provides true) {
        Box(modifier = Modifier.fillMaxSize()) {
            LiquidGlassBackdrop(darkenForOverlay = true)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = strings.drawerTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row {
                    IconButton(
                        onClick = { showCreateFolderDialog = true },
                        modifier = Modifier.testTag("drawer_new_folder_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CreateNewFolder,
                            contentDescription = strings.newFolderTitle,
                            tint = glass.accent
                        )
                    }
                    IconButton(onClick = onOpenSearch, modifier = Modifier.testTag("drawer_search_button")) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = strings.quickSearch,
                            tint = glass.accent
                        )
                    }
                    IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("drawer_settings_button")) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = strings.quickSettings,
                            tint = glass.accent
                        )
                    }
                    IconButton(onClick = onClose, modifier = Modifier.testTag("drawer_close_button")) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = strings.doneBtn,
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Single aligned control bar: Smart | Foldere | Local | Gemini AI
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DrawerPillButton(
                    label = "Smart",
                    selected = selectedTab == "SMART",
                    tag = "drawer_tab_smart",
                    modifier = Modifier.weight(0.85f),
                    onClick = { selectedTab = "SMART" }
                )
                DrawerPillButton(
                    label = "${strings.drawerFoldersTab} (${folders.size})",
                    selected = selectedTab == "FOLDERS",
                    tag = "drawer_tab_folders",
                    modifier = Modifier.weight(1.15f),
                    onClick = { selectedTab = "FOLDERS" }
                )
                DrawerPillButton(
                    label = strings.localShortBtn,
                    selected = false,
                    icon = Icons.Rounded.Category,
                    tag = "drawer_local_sort_button",
                    modifier = Modifier.weight(0.9f),
                    onClick = {
                        onLocalSort()
                        selectedTab = "FOLDERS"
                    }
                )
                DrawerPillButton(
                    label = if (aiLoading) "…" else "Gemini AI",
                    selected = false,
                    loading = aiLoading,
                    icon = Icons.Rounded.AutoAwesome,
                    tag = "drawer_ai_organize_button",
                    modifier = Modifier.weight(1.15f),
                    onClick = { if (!aiLoading) onOrganizeAi() }
                )
            }

            if (!aiError.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                val appCheckToken = remember(context) { getAppCheckDebugToken(context) }
                GlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    tintColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = aiError,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if ("app check" in aiError.lowercase() || "cheia" in aiError.lowercase()) {
                            Button(
                                onClick = onOpenAiKeySettings,
                                colors = ButtonDefaults.buttonColors(containerColor = glass.accent),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().testTag("drawer_open_ai_key_settings")
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Adaugă cheie Google AI Studio")
                            }
                        }
                        if ("app check" in aiError.lowercase() && appCheckToken.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cm?.setPrimaryClip(ClipData.newPlainText("AppCheckDebugToken", appCheckToken))
                                    tokenCopied = true
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().testTag("drawer_copy_appcheck_token")
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (tokenCopied) "Token copiat! Adaugă-l în Firebase App Check" else "Copiază token App Check")
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            if (selectedTab == "FOLDERS") {
                if (folders.isEmpty()) {
                    GlassSurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp)
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Text(
                                text = strings.noFoldersYet,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = strings.noFoldersHint,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        items(folders, key = { it.id.ifBlank { it.name } }) { folder ->
                            val folderApps = folder.packages.mapNotNull { byPkg[it] }
                            GlassSurface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenFolder(folder) },
                                shape = RoundedCornerShape(24.dp)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = folder.name,
                                                style = MaterialTheme.typography.titleLarge,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = when (folder.source) {
                                                    "GEMINI_AI" -> "AI"
                                                    "LOCAL" -> "LOCAL"
                                                    else -> "MANUAL"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = glass.accent
                                            )
                                        }
                                        IconButton(onClick = { onDeleteFolder(folder.id) }) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "Șterge folder",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        items(folderApps, key = { it.packageName }) { app ->
                                            AppIconItem(
                                                app = app,
                                                iconStyle = iconStyle,
                                                iconSize = iconSize,
                                                showLabel = true,
                                                showBadge = settings.showNotificationBadges,
                                                locked = app.packageName in lockedPackages,
                                                onClick = { onLaunchApp(app) },
                                                onLongClick = { onAppLongClick(app) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Fixed(cols),
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(top = 6.dp, bottom = 24.dp)
                ) {
                    items(sortedApps, key = { it.packageName }) { app ->
                        AppIconItem(
                            app = app,
                            iconStyle = iconStyle,
                            iconSize = iconSize,
                            showLabel = true,
                            showBadge = settings.showNotificationBadges,
                            locked = app.packageName in lockedPackages,
                            onClick = { onLaunchApp(app) },
                            onLongClick = { onAppLongClick(app) }
                        )
                    }
                }
            }
        }
        }
    }

    if (showCreateFolderDialog) {
        CreateFolderDialog(
            visibleApps = visibleApps,
            iconStyle = iconStyle,
            onDismiss = { showCreateFolderDialog = false },
            onConfirm = { name, selectedPkgs ->
                onCreateFolder(name, selectedPkgs)
                showCreateFolderDialog = false
                selectedTab = "FOLDERS"
            }
        )
    }
}

@Composable
private fun CreateFolderDialog(
    visibleApps: List<InstalledApp>,
    iconStyle: IconStyle,
    onDismiss: () -> Unit,
    onConfirm: (String, List<String>) -> Unit
) {
    val glass = LocalGlassConfig.current
    var name by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("") }
    val selected = remember { mutableStateListOf<String>() }

    val shownApps = remember(visibleApps, filter) {
        val q = filter.trim().lowercase()
        val sorted = visibleApps.sortedBy { it.label.lowercase() }
        if (q.isEmpty()) sorted else sorted.filter { it.label.lowercase().contains(q) }
    }

    val strings = LocalVitroStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.newFolderTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(strings.folderNameLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("folder_name_input")
                )
                OutlinedTextField(
                    value = filter,
                    onValueChange = { filter = it },
                    label = { Text("${strings.filterAppsLabel} (${selected.size} ${strings.selectedSuffix})") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(shownApps, key = { it.packageName }) { app ->
                        val isPicked = app.packageName in selected
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    if (isPicked) selected.remove(app.packageName)
                                    else if (selected.size < 40) selected.add(app.packageName)
                                }
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StyledAppIcon(
                                drawable = app.icon,
                                label = app.label,
                                iconStyle = iconStyle,
                                size = 32.dp,
                                preRendered = app.iconBitmap,
                                foregroundBitmap = app.foregroundBitmap,
                                monochromeBitmap = app.monochromeBitmap
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = if (isPicked) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (isPicked) glass.accent else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name, selected.toList()) },
                enabled = name.isNotBlank() && selected.isNotEmpty(),
                modifier = Modifier.testTag("folder_create_confirm")
            ) {
                Text(strings.createBtn)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancelBtn)
            }
        }
    )
}

@Composable
private fun DrawerPillButton(
    label: String,
    selected: Boolean,
    tag: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    loading: Boolean = false,
    onClick: () -> Unit
) {
    val glass = LocalGlassConfig.current
    GlassSurface(
        shape = RoundedCornerShape(50),
        elevatedAlphaBoost = if (selected) 0.14f else 0.02f,
        tintColor = if (selected) glass.accent.copy(alpha = 0.28f) else null,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(13.dp),
                    strokeWidth = 2.dp,
                    color = glass.accent
                )
                Spacer(Modifier.width(4.dp))
            } else if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = glass.accent,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(4.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) glass.accent else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
