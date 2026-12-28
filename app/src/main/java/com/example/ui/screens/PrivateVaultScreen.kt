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
    onUnlockSuccess: () -> Unit,
    onLockNow: () -> Unit,
    onClose: () -> Unit,
    onToggleHidden: (String) -> Unit,
    onToggleLocked: (String) -> Unit,
    onUpdateVaultConfig: (VaultConfig) -> Unit,
    onLaunchApp: (InstalledApp) -> Unit
) {
    BackHandler(onBack = onClose)

    val context = LocalContext.current
    val glass = LocalGlassConfig.current
    var authError by remember { mutableStateOf<String?>(null) }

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
                    }
                }

                Spacer(Modifier.height(12.dp))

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
                    items(allApps, key = { it.packageName }) { app ->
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
                                StyledAppIcon(app.icon, app.label, iconStyle, 40.dp)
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
