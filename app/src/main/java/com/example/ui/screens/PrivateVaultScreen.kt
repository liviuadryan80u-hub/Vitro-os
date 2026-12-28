package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.IconStyle
import com.example.data.VaultConfig
import com.example.launcher.BiometricAuthHelper
import com.example.launcher.InstalledApp
import com.example.ui.components.StyledAppIcon
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.LiquidGlassBackdrop
import com.example.ui.theme.LocalGlassConfig

@Composable
fun PrivateVaultScreen(
    allApps: List<InstalledApp>,
    vaultConfig: VaultConfig,
    biometricLabel: String,
    unlocked: Boolean,
    iconStyle: IconStyle,
    secretVaultCode: String = "",
    failedAttempts: Int = 0,
    onUnlockSuccess: () -> Unit,
    onLockNow: () -> Unit,
    onClose: () -> Unit,
    onToggleHidden: (String) -> Unit,
    onToggleLocked: (String) -> Unit,
    onUpdateVaultConfig: (VaultConfig) -> Unit,
    onSetSecretCode: (String) -> Unit = {},
    onVerifySecretCode: (String) -> Boolean = { false },
    onLaunchApp: (InstalledApp) -> Unit
) {
    BackHandler(onBack = onClose)

    val context = LocalContext.current
    val glass = LocalGlassConfig.current
    var authError by remember { mutableStateOf<String?>(null) }
    var vaultQuery by remember { mutableStateOf("") }
    var pinInput by remember { mutableStateOf("") }
    var newPinDraft by remember(secretVaultCode) { mutableStateOf(secretVaultCode) }
    val filteredVaultApps = remember(allApps, vaultQuery) {
        val q = vaultQuery.trim().lowercase()
        val base = allApps.sortedBy { it.label.lowercase() }
        if (q.isEmpty()) base else base.filter { it.label.lowercase().contains(q) }
    }

    val previewPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_vault_glass) else null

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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.vault_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row {
                    if (unlocked) {
                        IconButton(onClick = onLockNow) {
                            Icon(Icons.Rounded.Lock, contentDescription = "Blochează acum", tint = glass.accent)
                        }
                    }
                    IconButton(onClick = onClose, modifier = Modifier.testTag("vault_close_button")) {
                        Icon(Icons.Rounded.Close, contentDescription = "Închide seiful", tint = MaterialTheme.colorScheme.onBackground)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            if (!unlocked && vaultConfig.requireBiometric) {
                GlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    elevatedAlphaBoost = 0.08f
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AsyncImage(
                            model = R.drawable.img_vault_glass,
                            contentDescription = "Seif Biometric VitroOS",
                            placeholder = previewPainter,
                            error = previewPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(20.dp))
                        )
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = stringResource(R.string.vault_subtitle),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Metodă detectată: $biometricLabel",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!authError.isNullOrBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = authError.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = {
                                authError = null
                                BiometricAuthHelper.authenticate(
                                    context = context,
                                    title = "Deblocare Seif Privat",
                                    subtitle = "Confirmă amprenta, fața sau PIN-ul dispozitivului",
                                    onSuccess = onUnlockSuccess,
                                    onError = { authError = it }
                                )
                            },
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = glass.accent,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("vault_unlock_button")
                        ) {
                            Icon(Icons.Rounded.Fingerprint, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.vault_unlock_button), style = MaterialTheme.typography.labelLarge)
                        }

                        if (secretVaultCode.isNotBlank()) {
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = pinInput,
                                    onValueChange = { pinInput = it.filter(Char::isDigit).take(6) },
                                    placeholder = { Text("Cod secret (4–6 cifre)") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = {
                                        if (onVerifySecretCode(pinInput)) {
                                            pinInput = ""
                                            authError = null
                                        } else {
                                            authError = "Cod secret incorect."
                                        }
                                    },
                                    enabled = pinInput.length >= 4
                                ) {
                                    Text("Intră")
                                }
                            }
                        }

                        if (failedAttempts >= 3) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Atenție: $failedAttempts încercări eșuate înregistrate.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            } else {
                // Unlocked Private Vault management
                GlassSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Protecție biometrică activă", style = MaterialTheme.typography.titleMedium)
                                Text(biometricLabel, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = vaultConfig.requireBiometric,
                                onCheckedChange = { onUpdateVaultConfig(vaultConfig.copy(requireBiometric = it)) }
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Ascunde shortcut-ul Seif", style = MaterialTheme.typography.titleMedium)
                                Text("Acces doar prin gest (2 degete sus)", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = vaultConfig.disguiseIcon,
                                onCheckedChange = { onUpdateVaultConfig(vaultConfig.copy(disguiseIcon = it)) }
                            )
                        }
                        Text("Blocare automată", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            val options = listOf(0L to "Imediat", 30L to "30s", 60L to "60s", 300L to "5 min")
                            items(options, key = { it.first }) { (sec, label) ->
                                val active = vaultConfig.autoLockSeconds == sec
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            if (active) glass.accent.copy(alpha = 0.25f)
                                            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                                        )
                                        .clickable { onUpdateVaultConfig(vaultConfig.copy(autoLockSeconds = sec)) }
                                        .padding(horizontal = 12.dp, vertical = 7.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (active) glass.accent else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                        Text("Cod secret discret (opțional)", style = MaterialTheme.typography.labelLarge)
                        Text(
                            text = "Tastează acest cod în Căutare globală pentru a deschide Seiful instant.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = newPinDraft,
                                onValueChange = { newPinDraft = it.filter(Char::isDigit).take(6) },
                                placeholder = { Text("4–6 cifre") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = { onSetSecretCode(newPinDraft) },
                                enabled = newPinDraft.isBlank() || newPinDraft.length in 4..6
                            ) {
                                Text(if (newPinDraft.isBlank()) "Șterge" else "Salvează")
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = vaultQuery,
                    onValueChange = { vaultQuery = it },
                    placeholder = { Text("Caută aplicații în seif…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = glass.accent) },
                    trailingIcon = {
                        if (vaultQuery.isNotEmpty()) {
                            IconButton(onClick = { vaultQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Șterge")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth().testTag("vault_search_input")
                )

                Spacer(Modifier.height(10.dp))

                Text(
                    text = "Aplicații ascunse (${vaultConfig.hiddenPackages.size}) & blocate (${vaultConfig.lockedPackages.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(8.dp))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(filteredVaultApps, key = { it.packageName }) { app ->
                        val isHidden = app.packageName in vaultConfig.hiddenPackages
                        val isLocked = app.packageName in vaultConfig.lockedPackages
                        GlassSurface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onLaunchApp(app) },
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StyledAppIcon(
                                    drawable = app.icon,
                                    label = app.label,
                                    iconStyle = iconStyle,
                                    size = 40.dp,
                                    preRendered = app.iconBitmap,
                                    foregroundBitmap = app.foregroundBitmap,
                                    monochromeBitmap = app.monochromeBitmap
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(app.label, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = when {
                                            isHidden && isLocked -> "Ascunsă + Blocată"
                                            isHidden -> "Ascunsă în seif"
                                            isLocked -> "Blocată biometric"
                                            else -> "Vizibilă"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isHidden || isLocked) glass.accent else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onToggleLocked(app.packageName) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = "Comută blocarea biometrică",
                                        tint = if (isLocked) glass.accent else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onToggleHidden(app.packageName) }) {
                                    Icon(
                                        imageVector = if (isHidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = "Ascunde sau restaurează",
                                        tint = if (isHidden) glass.accent else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
