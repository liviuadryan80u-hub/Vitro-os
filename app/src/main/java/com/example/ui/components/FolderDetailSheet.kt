package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AppFolder
import com.example.data.IconStyle
import com.example.launcher.InstalledApp
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.CompositionLocalProvider
import com.example.ui.theme.LocalGlassConfig
import com.example.ui.theme.LocalInsideOverlay
import com.example.ui.theme.parseHexColor

private val folderAccentPalette = listOf("#38BDF8", "#60A5FA", "#A78BFA", "#34D399", "#FB7185", "#FB923C", "#FBBF24")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FolderDetailSheet(
    folder: AppFolder,
    allApps: List<InstalledApp>,
    iconStyle: IconStyle,
    pinnedOnHome: Boolean,
    lockedPackages: Set<String>,
    accentHex: String = "",
    onChangeAccentColor: (String) -> Unit = {},
    onDismiss: () -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onAppLongClick: (InstalledApp) -> Unit,
    onSaveFolder: (name: String, packages: List<String>) -> Unit,
    onTogglePinHome: () -> Unit,
    onDeleteFolder: () -> Unit
) {
    val glass = LocalGlassConfig.current
    val byPkg = remember(allApps) { allApps.associateBy { it.packageName } }
    val folderApps = remember(folder.packages, byPkg) { folder.packages.mapNotNull { byPkg[it] } }

    var editing by remember(folder.id) { mutableStateOf(false) }
    var draftName by remember(folder.id, folder.name) { mutableStateOf(folder.name) }
    var draftPackages by remember(folder.id, folder.packages) { mutableStateOf(folder.packages.toSet()) }
    var filterQuery by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        CompositionLocalProvider(LocalInsideOverlay provides true) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (editing) "Editează folderul" else folder.name,
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "${folderApps.size} aplicații",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onTogglePinHome,
                    modifier = Modifier.testTag("folder_pin_home_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = if (pinnedOnHome) "Scoate folderul de pe Home" else "Fixează folderul pe Home",
                        tint = if (pinnedOnHome) glass.accent else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = { editing = !editing },
                    modifier = Modifier.testTag("folder_edit_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Editează folderul",
                        tint = if (editing) glass.accent else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = {
                        onDeleteFolder()
                        onDismiss()
                    },
                    modifier = Modifier.testTag("folder_delete_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Șterge folderul",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            HorizontalDivider()

            if (!editing) {
                if (folderApps.isEmpty()) {
                    Text(
                        text = "Folder gol. Apasă pe creion pentru a adăuga aplicații.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(4),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp)
                    ) {
                        items(folderApps, key = { it.packageName }) { app ->
                            AppIconItem(
                                app = app,
                                iconStyle = iconStyle,
                                iconSize = 48.dp,
                                showLabel = true,
                                showBadge = true,
                                locked = app.packageName in lockedPackages,
                                onClick = {
                                    onDismiss()
                                    onLaunchApp(app)
                                },
                                onLongClick = { onAppLongClick(app) }
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    FilledTonalButton(onClick = onTogglePinHome) {
                        Text(if (pinnedOnHome) "Scoate de pe Home" else "Pune pe Home")
                    }
                    TextButton(onClick = onDismiss) {
                        Text("Închide")
                    }
                }
            } else {
                OutlinedTextField(
                    value = draftName,
                    onValueChange = { draftName = it.take(40) },
                    label = { Text("Nume folder") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Culoare folder", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        folderAccentPalette.forEach { hex ->
                            val selected = accentHex.equals(hex, ignoreCase = true)
                            val swatch = parseHexColor(hex)
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(if (selected) 34.dp else 28.dp)
                                    .clip(CircleShape)
                                    .background(swatch)
                                    .then(
                                        if (selected) Modifier.border(2.dp, Color.White, CircleShape)
                                        else Modifier
                                    )
                                    .clickable { onChangeAccentColor(hex) }
                                    .testTag("folder_color_${hex.removePrefix("#").lowercase()}")
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = filterQuery,
                    onValueChange = { filterQuery = it },
                    placeholder = { Text("Caută aplicații...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                val filtered = remember(allApps, filterQuery) {
                    val q = filterQuery.trim().lowercase()
                    if (q.isBlank()) allApps else allApps.filter { it.label.lowercase().contains(q) }
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(filtered, key = { it.packageName }) { app ->
                        val selected = app.packageName in draftPackages
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (selected) glass.accent.copy(alpha = 0.16f)
                                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f)
                                )
                                .clickable {
                                    draftPackages = if (selected) draftPackages - app.packageName else draftPackages + app.packageName
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StyledAppIcon(
                                drawable = app.icon,
                                label = app.label,
                                iconStyle = iconStyle,
                                size = 34.dp,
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
                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(glass.accent),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = "Selectată",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = { editing = false }) {
                        Text("Anulează")
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        enabled = draftName.isNotBlank() && draftPackages.isNotEmpty(),
                        onClick = {
                            onSaveFolder(draftName.trim(), draftPackages.toList())
                            editing = false
                        },
                        modifier = Modifier.testTag("folder_save_button")
                    ) {
                        Text("Salvează (${draftPackages.size})")
                    }
                }
            }
        }
        }
    }
}
