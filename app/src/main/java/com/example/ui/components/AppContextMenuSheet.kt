package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Dock
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Shortcut
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.IconStyle
import com.example.launcher.AppShortcutHelper
import com.example.launcher.InstalledApp
import com.example.ui.theme.LocalGlassConfig
import com.example.ui.theme.LocalVitroStrings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppContextMenuSheet(
    app: InstalledApp,
    iconStyle: IconStyle,
    pinnedHome: Boolean,
    currentHomePage: Int? = null,
    homePageCount: Int = 2,
    inDock: Boolean,
    hidden: Boolean,
    locked: Boolean,
    isDefaultLauncher: Boolean = false,
    customLabel: String = "",
    onRenameApp: (String) -> Unit = {},
    onDismiss: () -> Unit,
    onTogglePinHome: () -> Unit,
    onMoveToHomePage: ((Int) -> Unit)? = null,
    onToggleDock: () -> Unit,
    onToggleHidden: () -> Unit,
    onToggleLocked: () -> Unit,
    onMoveHomeLeft: (() -> Unit)? = null,
    onMoveHomeRight: (() -> Unit)? = null,
    onStartFreeMove: (() -> Unit)? = null,
    onOpenInfo: () -> Unit,
    onUninstall: () -> Unit
) {
    val context = LocalContext.current
    val glass = LocalGlassConfig.current
    val strings = LocalVitroStrings.current
    val shortcuts = remember(app.packageName, isDefaultLauncher) {
        AppShortcutHelper.loadShortcuts(context, app.packageName)
    }
    var renaming by remember(app.packageName) { mutableStateOf(false) }
    var draftLabel by remember(app.packageName, customLabel, app.label) {
        mutableStateOf(customLabel.ifBlank { app.label })
    }
    val effectiveOnHome = pinnedHome || currentHomePage != null

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StyledAppIcon(
                    drawable = app.icon,
                    label = app.label,
                    iconStyle = iconStyle,
                    size = 46.dp,
                    preRendered = app.iconBitmap,
                    foregroundBitmap = app.foregroundBitmap,
                    monochromeBitmap = app.monochromeBitmap
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = app.category,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (shortcuts.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Text(strings.shortcutsTitle, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(6.dp))
                shortcuts.forEach { sc ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                            .clickable {
                                AppShortcutHelper.startShortcut(context, sc.packageName, sc.id)
                                onDismiss()
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (sc.iconBitmap != null) {
                            Image(
                                bitmap = sc.iconBitmap,
                                contentDescription = sc.label,
                                modifier = Modifier.size(22.dp)
                            )
                        } else {
                            Icon(Icons.Rounded.Shortcut, contentDescription = null, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(sc.label, style = MaterialTheme.typography.bodyMedium)
                    }
                    Spacer(Modifier.height(4.dp))
                }
            }

            if (onMoveToHomePage != null && !hidden) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = strings.moveToPageTitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = glass.accentText
                )
                Spacer(Modifier.height(6.dp))
                val pageTotal = homePageCount.coerceIn(1, 5)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (p in 0 until pageTotal) {
                        val isCurrent = currentHomePage == p
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isCurrent) glass.accent.copy(alpha = if (glass.isDarkGlass) 0.34f else 0.24f)
                                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                                )
                                .border(
                                    width = if (isCurrent) 1.2.dp else 0.dp,
                                    color = if (isCurrent) glass.accent else Color.Transparent,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    onMoveToHomePage(p)
                                    onDismiss()
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                .testTag("context_move_page_${p + 1}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "P${p + 1}",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isCurrent) glass.accentText else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    if (pageTotal < 5) {
                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .background(glass.accent.copy(alpha = 0.14f))
                                .clickable {
                                    onMoveToHomePage(pageTotal)
                                    onDismiss()
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("context_move_new_page"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = glass.accentText, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.newPageShort, style = MaterialTheme.typography.labelLarge, color = glass.accentText)
                        }
                    }
                }
            }

            if (effectiveOnHome && onMoveHomeLeft != null && onMoveHomeRight != null) {
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(
                        onClick = { onMoveHomeLeft(); onDismiss() },
                        modifier = Modifier.weight(1f).testTag("context_move_left")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.moveLeft)
                    }
                    TextButton(
                        onClick = { onMoveHomeRight(); onDismiss() },
                        modifier = Modifier.weight(1f).testTag("context_move_right")
                    ) {
                        Text(strings.moveRight)
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            HorizontalDivider()
            Spacer(Modifier.height(6.dp))

            ContextRow(
                icon = Icons.Rounded.Edit,
                label = if (customLabel.isNotBlank()) strings.renameCustomLabel else strings.renameLabel,
                onClick = { renaming = !renaming }
            )
            if (renaming) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = draftLabel,
                        onValueChange = { draftLabel = it.take(28) },
                        label = { Text(strings.displayNameLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("app_rename_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        if (customLabel.isNotBlank()) {
                            TextButton(
                                onClick = {
                                    onRenameApp("")
                                    onDismiss()
                                }
                            ) {
                                Text(strings.resetBtn)
                            }
                            Spacer(Modifier.width(4.dp))
                        }
                        TextButton(onClick = { renaming = false }) {
                            Text(strings.cancelBtn)
                        }
                        Spacer(Modifier.width(4.dp))
                        Button(
                            onClick = {
                                onRenameApp(draftLabel.trim())
                                onDismiss()
                            },
                            modifier = Modifier.testTag("app_rename_save_button")
                        ) {
                            Text(strings.saveBtn)
                        }
                    }
                }
            }
            if (onStartFreeMove != null) {
                ContextRow(
                    icon = Icons.Rounded.OpenWith,
                    label = strings.moveOnHome,
                    onClick = { onStartFreeMove(); onDismiss() }
                )
            }
            ContextRow(
                icon = Icons.Rounded.PushPin,
                label = if (effectiveOnHome) strings.removeFromHome else strings.pinToHome,
                destructive = effectiveOnHome,
                tag = "context_toggle_home_pin",
                onClick = { onTogglePinHome(); onDismiss() }
            )
            ContextRow(
                icon = Icons.Rounded.Dock,
                label = if (inDock) strings.removeFromDock else strings.addToDock,
                onClick = { onToggleDock(); onDismiss() }
            )
            ContextRow(
                icon = if (locked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                label = if (locked) strings.unlockBiometric else strings.lockBiometric,
                onClick = { onToggleLocked(); onDismiss() }
            )
            ContextRow(
                icon = if (hidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                label = if (hidden) strings.restoreFromVault else strings.hideInVault,
                onClick = { onToggleHidden(); onDismiss() }
            )
            ContextRow(
                icon = Icons.Rounded.Info,
                label = strings.appInfo,
                onClick = { onOpenInfo(); onDismiss() }
            )
            ContextRow(
                icon = Icons.Rounded.DeleteOutline,
                label = strings.uninstall,
                destructive = true,
                onClick = { onUninstall(); onDismiss() }
            )
        }
    }
}

@Composable
private fun ContextRow(
    icon: ImageVector,
    label: String,
    destructive: Boolean = false,
    tag: String? = null,
    onClick: () -> Unit
) {
    val tint = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .let { if (tag != null) it.testTag(tag) else it }
            .padding(vertical = 13.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(14.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = tint
        )
    }
}
