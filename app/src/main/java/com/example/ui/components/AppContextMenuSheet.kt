package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Dock
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.example.data.IconStyle
import com.example.launcher.InstalledApp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppContextMenuSheet(
    app: InstalledApp,
    iconStyle: IconStyle,
    pinnedHome: Boolean,
    inDock: Boolean,
    hidden: Boolean,
    locked: Boolean,
    onDismiss: () -> Unit,
    onTogglePinHome: () -> Unit,
    onToggleDock: () -> Unit,
    onToggleHidden: () -> Unit,
    onToggleLocked: () -> Unit,
    onOpenInfo: () -> Unit,
    onUninstall: () -> Unit
) {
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
                    size = 46.dp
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

            Spacer(Modifier.height(14.dp))
            HorizontalDivider()
            Spacer(Modifier.height(6.dp))

            ContextRow(
                icon = Icons.Rounded.PushPin,
                label = if (pinnedHome) "Elimină de pe ecranul principal" else "Fixează pe ecranul principal",
                onClick = { onTogglePinHome(); onDismiss() }
            )
            ContextRow(
                icon = Icons.Rounded.Dock,
                label = if (inDock) "Elimină din dock" else "Adaugă în dock",
                onClick = { onToggleDock(); onDismiss() }
            )
            ContextRow(
                icon = if (locked) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                label = if (locked) "Deblochează biometric" else "Blochează cu amprentă / față",
                onClick = { onToggleLocked(); onDismiss() }
            )
            ContextRow(
                icon = if (hidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                label = if (hidden) "Restaurează din Seiful Privat" else "Ascunde în Seiful Privat",
                onClick = { onToggleHidden(); onDismiss() }
            )
            ContextRow(
                icon = Icons.Rounded.Info,
                label = "Informații aplicație",
                onClick = { onOpenInfo(); onDismiss() }
            )
            ContextRow(
                icon = Icons.Rounded.DeleteOutline,
                label = "Dezinstalează",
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
    onClick: () -> Unit
) {
    val tint = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp, horizontal = 4.dp),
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
