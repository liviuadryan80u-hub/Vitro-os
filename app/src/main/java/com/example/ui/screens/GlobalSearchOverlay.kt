package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.IconStyle
import com.example.launcher.InstalledApp
import com.example.launcher.evaluateInlineMath
import com.example.ui.components.StyledAppIcon
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.LiquidGlassBackdrop
import com.example.ui.theme.LocalGlassConfig

import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.CircularProgressIndicator
import com.example.launcher.LiveNotificationItem
import com.example.launcher.SearchEnhancer
import androidx.compose.ui.platform.LocalContext

@Composable
fun GlobalSearchOverlay(
    visibleApps: List<InstalledApp>,
    notifications: List<LiveNotificationItem> = emptyList(),
    secretVaultCode: String = "",
    iconStyle: IconStyle,
    searchAiLoading: Boolean = false,
    searchAiAnswer: String? = null,
    searchAiError: String? = null,
    onAskGemini: (String) -> Unit = {},
    onClearGemini: () -> Unit = {},
    onClose: () -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onWebSearch: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenVault: () -> Unit,
    onSecretVaultUnlock: (String) -> Boolean = { false }
) {
    BackHandler(onBack = onClose)

    val context = LocalContext.current
    val glass = LocalGlassConfig.current
    var query by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        try {
            focusRequester.requestFocus()
        } catch (_: Exception) {
        }
    }

    val mathResult by remember(query) {
        derivedStateOf { evaluateInlineMath(query) }
    }

    val conversionResult by remember(query) {
        derivedStateOf { SearchEnhancer.convertInlineQuery(query) }
    }

    val settingMatches by remember(query) {
        derivedStateOf { SearchEnhancer.matchSettings(query) }
    }

    val notificationMatches by remember(query, notifications) {
        derivedStateOf {
            val q = query.trim().lowercase()
            if (q.length < 2) emptyList()
            else notifications.filter {
                it.title.lowercase().contains(q) || it.text.lowercase().contains(q) || it.appName.lowercase().contains(q)
            }.take(4)
        }
    }

    LaunchedEffect(query, secretVaultCode) {
        if (secretVaultCode.isNotBlank() && query.trim() == secretVaultCode) {
            query = ""
            onSecretVaultUnlock(secretVaultCode)
        }
    }

    val filteredApps by remember(query, visibleApps) {
        derivedStateOf {
            val q = query.trim().lowercase()
            if (q.isEmpty()) {
                visibleApps.sortedByDescending { it.habitScore }.take(8)
            } else {
                visibleApps
                    .filter {
                        it.label.lowercase().contains(q) ||
                            it.category.lowercase().contains(q) ||
                            it.packageName.lowercase().contains(q)
                    }
                    .sortedByDescending { app ->
                        val starts = if (app.label.lowercase().startsWith(q)) 100.0 else 0.0
                        starts + app.habitScore
                    }
                    .take(20)
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LiquidGlassBackdrop(darkenForOverlay = true)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = {
                        query = it
                        onClearGemini()
                    },
                    placeholder = { Text(stringResource(R.string.search_placeholder)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = glass.accent
                        )
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = ""; onClearGemini() }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Șterge")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester)
                        .testTag("global_search_input")
                )
                Spacer(Modifier.width(6.dp))
                IconButton(onClick = onClose, modifier = Modifier.testTag("global_search_close")) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Închide căutarea",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                conversionResult?.let { conv ->
                    item(key = "conversion_result") {
                        GlassSurface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            tintColor = glass.accent.copy(alpha = 0.20f)
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = glass.accent)
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text("${conv.inputLabel} = ${conv.outputText}", style = MaterialTheme.typography.titleMedium)
                                    Text(conv.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }

                if (settingMatches.isNotEmpty()) {
                    items(settingMatches, key = { "sys_${it.id}" }) { act ->
                        GlassSurface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    SearchEnhancer.openSettingAction(context, act.action)
                                    onClose()
                                },
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Settings, contentDescription = null, tint = glass.accent, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(act.title, style = MaterialTheme.typography.titleMedium)
                                    Text(act.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }

                if (notificationMatches.isNotEmpty()) {
                    items(notificationMatches, key = { "notif_${it.key}" }) { n ->
                        GlassSurface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    visibleApps.firstOrNull { it.packageName == n.packageName }?.let(onLaunchApp)
                                },
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Notifications, contentDescription = null, tint = glass.accent, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${n.appName} • ${n.title}", style = MaterialTheme.typography.labelLarge)
                                    if (n.text.isNotBlank()) {
                                        Text(n.text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }

                if (!mathResult.isNullOrBlank()) {
                    item(key = "math_result") {
                        GlassSurface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            tintColor = glass.accent.copy(alpha = 0.22f)
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Calculate,
                                    contentDescription = null,
                                    tint = glass.accent,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = query.trim(),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "= $mathResult",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                if (query.isBlank()) {
                    item(key = "quick_actions") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GlassSurface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onClose(); onOpenSettings() },
                                shape = RoundedCornerShape(18.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.Tune, contentDescription = null, tint = glass.accent, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Teme & Setări", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                            GlassSurface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onClose(); onOpenVault() },
                                shape = RoundedCornerShape(18.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.Fingerprint, contentDescription = null, tint = glass.accent, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Seif Privat", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }

                items(filteredApps, key = { it.packageName }) { app ->
                    GlassSurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onLaunchApp(app); onClose() },
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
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
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = app.category,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (app.notificationCount > 0) {
                                GlassSurface(
                                    shape = RoundedCornerShape(50),
                                    tintColor = MaterialTheme.colorScheme.error.copy(alpha = 0.24f)
                                ) {
                                    Text(
                                        text = if (app.notificationCount > 9) "9+" else app.notificationCount.toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (query.trim().isNotEmpty() && filteredApps.isEmpty()) {
                    item(key = "no_matches") {
                        GlassSurface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Text(
                                text = "Nicio aplicație nu se potrivește cu „${query.trim()}”. Poți căuta direct pe web mai jos.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }

                if (query.trim().length >= 3) {
                    item(key = "gemini_ask_card") {
                        GlassSurface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !searchAiLoading) { onAskGemini(query.trim()) }
                                .testTag("search_ask_gemini_button"),
                            shape = RoundedCornerShape(18.dp),
                            tintColor = glass.accent.copy(alpha = 0.18f)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (searchAiLoading) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = glass.accent
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = null,
                                            tint = glass.accent,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = if (searchAiLoading) "Gemini AI gândește…" else "Întreabă Gemini AI: „${query.trim()}”",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = glass.accent
                                    )
                                }
                                if (!searchAiAnswer.isNullOrBlank()) {
                                    Text(
                                        text = searchAiAnswer,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                } else if (!searchAiError.isNullOrBlank()) {
                                    Text(
                                        text = searchAiError,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }

                if (query.trim().isNotEmpty()) {
                    item(key = "web_search") {
                        GlassSurface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onWebSearch(query.trim()); onClose() },
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Public,
                                    contentDescription = null,
                                    tint = glass.accent,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = "Caută pe web: „${query.trim()}”",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
