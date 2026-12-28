package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppFolder
import com.example.data.IconStyle
import com.example.data.LauncherSettings
import com.example.launcher.InstalledApp
import com.example.ui.components.AppIconItem
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.LiquidGlassBackdrop
import com.example.ui.theme.LocalGlassConfig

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
    onOrganizeAi: () -> Unit,
    onDeleteFolder: (String) -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onAppLongClick: (InstalledApp) -> Unit
) {
    BackHandler(onBack = onClose)

    val glass = LocalGlassConfig.current
    val iconStyle = IconStyle.fromRaw(settings.activeIconStyle)
    val cols = settings.gridColumns.toInt().coerceIn(4, 5)
    val iconSize = (52f * settings.iconScale.toFloat()).coerceIn(44f, 64f).dp

    var selectedTab by remember { mutableStateOf("SMART") } // SMART, FOLDERS, ALL
    val sortedApps = remember(visibleApps, selectedTab) {
        when (selectedTab) {
            "SMART" -> visibleApps.sortedByDescending { it.habitScore }
            else -> visibleApps.sortedBy { it.label.lowercase() }
        }
    }
    val byPkg = remember(visibleApps) { visibleApps.associateBy { it.packageName } }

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
                    text = stringResource(R.string.drawer_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row {
                    IconButton(onClick = onOpenSearch, modifier = Modifier.testTag("drawer_search_button")) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Căutare",
                            tint = glass.accent
                        )
                    }
                    IconButton(onClick = onClose, modifier = Modifier.testTag("drawer_close_button")) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Închide sertarul",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DrawerFilterChip("Smart", selectedTab == "SMART", "drawer_tab_smart") { selectedTab = "SMART" }
                DrawerFilterChip("Foldere (${folders.size})", selectedTab == "FOLDERS", "drawer_tab_folders") { selectedTab = "FOLDERS" }
                DrawerFilterChip("A–Z (${visibleApps.size})", selectedTab == "ALL", "drawer_tab_all") { selectedTab = "ALL" }
            }

            Spacer(Modifier.height(10.dp))

            Button(
                onClick = onOrganizeAi,
                enabled = !aiLoading,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = glass.accent.copy(alpha = 0.24f),
                    contentColor = MaterialTheme.colorScheme.onBackground
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("drawer_ai_organize_button")
            ) {
                if (aiLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = glass.accent
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Gemini AI grupează aplicațiile…", style = MaterialTheme.typography.labelLarge)
                } else {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = glass.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.ai_organize_button), style = MaterialTheme.typography.labelLarge)
                }
            }

            if (!aiError.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = aiError,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(Modifier.height(12.dp))

            if (selectedTab == "FOLDERS") {
                if (folders.isEmpty()) {
                    GlassSurface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp)
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Text(
                                text = "Niciun folder smart încă",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Apasă „Optimizează cu Gemini AI” pentru a crea automat foldere contextuale bazate pe obiceiurile tale.",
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
                                modifier = Modifier.fillMaxWidth(),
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
                                                text = if (folder.source == "GEMINI_AI") "AI" else "MANUAL",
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
                    columns = GridCells.Fixed(cols),
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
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

@Composable
private fun DrawerFilterChip(
    label: String,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    val glass = LocalGlassConfig.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(
                if (selected) glass.accent.copy(alpha = 0.25f)
                else MaterialTheme.colorScheme.surface.copy(alpha = 0.35f)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) glass.accent else MaterialTheme.colorScheme.onSurface
        )
    }
}
