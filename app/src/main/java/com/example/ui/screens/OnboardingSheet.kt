package com.example.ui.screens

import android.app.ActivityManager
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.launcher.DeviceStatus
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.LiquidGlassBackdrop
import com.example.ui.theme.LocalGlassConfig
import com.example.ui.theme.LocalVitroStrings

/**
 * Compact 3-step Liquid Glass welcome wizard designed for multi-device,
 * multi-Android-version (API 24–37) Beta onboarding.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingSheet(
    appLanguage: String,
    deviceStatus: DeviceStatus,
    onSelectLanguage: (String) -> Unit,
    onApplyVisualPreset: (String) -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onOpenUsageAccess: () -> Unit,
    onOpenDefaultLauncherFallback: () -> Unit,
    onComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val glass = LocalGlassConfig.current
    val strings = LocalVitroStrings.current
    var step by remember { mutableIntStateOf(0) }

    val roleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { }

    val requestSetDefaultLauncher: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val rm = context.getSystemService(RoleManager::class.java)
                if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME) && !rm.isRoleHeld(RoleManager.ROLE_HOME)) {
                    roleLauncher.launch(rm.createRequestRoleIntent(RoleManager.ROLE_HOME))
                } else {
                    onOpenDefaultLauncherFallback()
                }
            } catch (_: Exception) {
                onOpenDefaultLauncherFallback()
            }
        } else {
            try {
                val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                    addCategory(Intent.CATEGORY_HOME)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(Intent.createChooser(homeIntent, strings.defaultLauncherLabel))
            } catch (_: Exception) {
                try {
                    context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                } catch (_: Exception) {
                    onOpenDefaultLauncherFallback()
                }
            }
        }
    }

    val deviceInfo = remember(context) {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val lowRam = am?.isLowRamDevice == true
        val saver = pm?.isPowerSaveMode == true
        val model = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}"
        val extra = buildList {
            if (lowRam) add("Low-RAM")
            if (saver) add("Battery Saver")
        }.joinToString(" • ")
        "$model • Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})" +
            if (extra.isNotBlank()) " • $extra" else ""
    }

    BackHandler {
        if (step > 0) step -= 1 else onComplete()
    }

    Box(modifier = modifier.fillMaxSize()) {
        LiquidGlassBackdrop(darkenForOverlay = true)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .widthIn(max = 560.dp)
                .align(Alignment.Center),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        repeat(3) { idx ->
                            Box(
                                modifier = Modifier
                                    .height(5.dp)
                                    .width(if (idx == step) 28.dp else 10.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        if (idx <= step) glass.accent
                                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f)
                                    )
                            )
                        }
                    }
                    TextButton(
                        onClick = onComplete,
                        modifier = Modifier.testTag("onboarding_skip_button")
                    ) {
                        Text(strings.skip, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(glass.accent.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = glass.accentText,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = strings.welcomeTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Text(
                        text = strings.welcomeSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                AnimatedContent(targetState = step, label = "onboarding_step") { currentStep ->
                    when (currentStep) {
                        0 -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            GlassSurface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Language, contentDescription = null, tint = glass.accentText, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(strings.languageTitle, style = MaterialTheme.typography.titleMedium)
                                    }
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        AppLanguage.entries.forEach { lang ->
                                            val sel = AppLanguage.fromCode(appLanguage) == lang
                                            Box(
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(
                                                        if (sel) glass.accent.copy(alpha = if (glass.isDarkGlass) 0.34f else 0.22f)
                                                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                                                    )
                                                    .border(
                                                        width = if (sel) 1.2.dp else 0.dp,
                                                        color = if (sel) glass.accent else Color.Transparent,
                                                        shape = RoundedCornerShape(14.dp)
                                                    )
                                                    .clickable { onSelectLanguage(lang.code) }
                                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                                                    .testTag("onboarding_lang_${lang.code.lowercase()}"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = lang.label,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = if (sel) glass.accentText else MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            GlassSurface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(strings.stepLangStyle, style = MaterialTheme.typography.titleMedium)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OnboardingPresetTile(
                                            title = "Minimal",
                                            icon = Icons.Rounded.Tune,
                                            colors = listOf(Color(0xFF93C5FD), Color(0xFFE2E8F0)),
                                            onClick = { onApplyVisualPreset("ULTRA_MINIMAL") },
                                            modifier = Modifier.weight(1f)
                                        )
                                        OnboardingPresetTile(
                                            title = "Neon Night",
                                            icon = Icons.Rounded.DarkMode,
                                            colors = listOf(Color(0xFF0F172A), Color(0xFF06B6D4)),
                                            onClick = { onApplyVisualPreset("NEON_NIGHT") },
                                            modifier = Modifier.weight(1f)
                                        )
                                        OnboardingPresetTile(
                                            title = "Crystal Day",
                                            icon = Icons.Rounded.LightMode,
                                            colors = listOf(Color(0xFFFFFFFF), Color(0xFF38BDF8)),
                                            onClick = { onApplyVisualPreset("CRYSTAL_DAY") },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }

                        1 -> GlassSurface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(strings.stepPermissions, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = strings.optionalNote,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OnboardingPermissionTile(
                                    icon = Icons.Rounded.Home,
                                    title = strings.defaultLauncherLabel,
                                    active = deviceStatus.isDefaultLauncher,
                                    activeText = strings.activeBadge,
                                    enableText = strings.enableBadge,
                                    onClick = requestSetDefaultLauncher
                                )
                                OnboardingPermissionTile(
                                    icon = Icons.Rounded.NotificationsActive,
                                    title = strings.notifAccessLabel,
                                    active = deviceStatus.hasNotificationAccess,
                                    activeText = strings.activeBadge,
                                    enableText = strings.enableBadge,
                                    onClick = onOpenNotificationAccess
                                )
                                OnboardingPermissionTile(
                                    icon = Icons.Rounded.QueryStats,
                                    title = strings.usageAccessLabel,
                                    active = deviceStatus.hasUsageStatsAccess,
                                    activeText = strings.activeBadge,
                                    enableText = strings.enableBadge,
                                    onClick = onOpenUsageAccess
                                )
                            }
                        }

                        else -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            GlassSurface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, tint = glass.accentText, modifier = Modifier.size(20.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(strings.compatBadgePrefix, style = MaterialTheme.typography.titleMedium)
                                    }
                                    Text(
                                        text = deviceInfo,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                            GlassSurface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(strings.privacyTitle, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = strings.privacyBody,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (step > 0) {
                    OutlinedButton(
                        onClick = { step -= 1 },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f).testTag("onboarding_back_button")
                    ) {
                        Text(strings.back)
                    }
                }
                Button(
                    onClick = {
                        if (step < 2) step += 1 else onComplete()
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = glass.accent),
                    modifier = Modifier.weight(if (step > 0) 1.4f else 1f).testTag("onboarding_next_button")
                ) {
                    Text(
                        text = if (step < 2) strings.next else strings.getStarted,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingPresetTile(
    title: String,
    icon: ImageVector,
    colors: List<Color>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
            .clickable(onClick = onClick)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Brush.linearGradient(colors)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (colors.first() == Color(0xFF0F172A)) Color.White else Color(0xFF0F172A),
                modifier = Modifier.size(18.dp)
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun OnboardingPermissionTile(
    icon: ImageVector,
    title: String,
    active: Boolean,
    activeText: String,
    enableText: String,
    onClick: () -> Unit
) {
    val glass = LocalGlassConfig.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(
                        if (active) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.22f)
                        else glass.accent.copy(alpha = 0.18f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (active) Icons.Rounded.CheckCircle else icon,
                    contentDescription = null,
                    tint = if (active) MaterialTheme.colorScheme.tertiary else glass.accentText,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = if (active) activeText else enableText,
            style = MaterialTheme.typography.labelMedium,
            color = if (active) MaterialTheme.colorScheme.tertiary else glass.accentText
        )
    }
}
