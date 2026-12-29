package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.launcher.CalendarEventItem
import com.example.launcher.CalendarReader
import com.example.launcher.CountdownEvent
import com.example.launcher.UsageSummaryItem
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.LocalGlassConfig
import com.example.ui.theme.LocalVitroStrings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun QuickActionsBar(
    torchOn: Boolean,
    onToggleTorch: () -> Unit,
    onOpenCamera: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalVitroStrings.current
    GlassSurface(modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp), elevatedAlphaBoost = 0.05f) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            QuickActionTile(
                icon = if (torchOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                label = if (torchOn) strings.quickTorchOn else strings.quickTorch,
                active = torchOn,
                onClick = onToggleTorch,
                tag = "quick_action_torch"
            )
            QuickActionTile(Icons.Rounded.CameraAlt, strings.quickCamera, false, onOpenCamera, "quick_action_camera")
            QuickActionTile(Icons.Rounded.Search, strings.quickSearch, false, onOpenSearch, "quick_action_search")
            QuickActionTile(Icons.Rounded.Settings, strings.quickSettings, false, onOpenSettings, "quick_action_settings")
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    tag: String
) {
    val glass = LocalGlassConfig.current
    Column(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .background(
                when {
                    active -> glass.accent.copy(alpha = 0.28f)
                    !glass.isDarkGlass -> androidx.compose.ui.graphics.Color.White.copy(alpha = 0.28f)
                    else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = label, tint = if (active) glass.accent else MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(20.dp))
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

/**
 * Swipeable vertical Widget Stack (like One UI / iOS Stacks) combining
 * Screen Time, Today's Calendar, and Countdown Events in one compact glass slot.
 */
@Composable
fun MiniGlassWidgetStack(
    usageItems: List<UsageSummaryItem>,
    hasUsageAccess: Boolean,
    calendarEvents: List<CalendarEventItem>,
    countdowns: List<CountdownEvent>,
    onGrantUsageAccess: () -> Unit,
    onRefreshCalendar: () -> Unit,
    onAddCountdown: (title: String, days: Int) -> Unit,
    onDeleteCountdown: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val glass = LocalGlassConfig.current
    val strings = LocalVitroStrings.current
    val pagerState = rememberPagerState(pageCount = { 3 })
    var hasCalendarPerm by remember { mutableStateOf(CalendarReader.hasPermission(context)) }
    val calPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCalendarPerm = granted
        if (granted) onRefreshCalendar()
    }

    var cdTitle by remember { mutableStateOf("") }
    var cdDays by remember { mutableStateOf("7") }

    GlassSurface(modifier = modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), elevatedAlphaBoost = 0.10f) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val (icon, title) = when (pagerState.currentPage) {
                    0 -> Icons.Rounded.BarChart to strings.screenTimeTitle
                    1 -> Icons.Rounded.CalendarToday to strings.calendarTitle
                    else -> Icons.Rounded.Timer to strings.countdownTitle
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(icon, contentDescription = null, tint = glass.accent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(title, style = MaterialTheme.typography.titleMedium)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(3) { idx ->
                        Box(
                            modifier = Modifier
                                .size(if (pagerState.currentPage == idx) 8.dp else 5.dp)
                                .clip(CircleShape)
                                .background(
                                    if (pagerState.currentPage == idx) glass.accent
                                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.28f)
                                )
                        )
                    }
                }
            }

            VerticalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
            ) { page ->
                when (page) {
                    0 -> {
                        if (!hasUsageAccess) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    strings.screenTimeDesc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(onClick = onGrantUsageAccess) {
                                    Text(strings.enableBadge)
                                }
                            }
                        } else if (usageItems.isEmpty()) {
                            Text(
                                strings.screenTimeEmpty,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            val maxMins = (usageItems.maxOfOrNull { it.minutesToday } ?: 1).coerceAtLeast(1)
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                usageItems.take(4).forEach { item ->
                                    Column {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(item.label, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("${item.minutesToday} min", style = MaterialTheme.typography.labelSmall, color = glass.accentText)
                                        }
                                        LinearProgressIndicator(
                                            progress = { (item.minutesToday.toFloat() / maxMins.toFloat()).coerceIn(0.05f, 1f) },
                                            color = glass.accent,
                                            trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f),
                                            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(50))
                                        )
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        if (!hasCalendarPerm) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    strings.calendarDesc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(onClick = { calPermLauncher.launch(android.Manifest.permission.READ_CALENDAR) }) {
                                    Text(strings.calendarEnableBtn)
                                }
                            }
                        } else if (calendarEvents.isEmpty()) {
                            Text(
                                strings.calendarEmpty,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            val fmt = remember(strings.localeTag) { SimpleDateFormat("EEE, d MMM • HH:mm", Locale.forLanguageTag(strings.localeTag)) }
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                calendarEvents.take(3).forEach { ev ->
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Event, contentDescription = null, tint = glass.accent, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Column {
                                            Text(ev.title, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                if (ev.allDay) strings.allDay else fmt.format(Date(ev.startMs)),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedTextField(
                                    value = cdTitle,
                                    onValueChange = { cdTitle = it.take(28) },
                                    placeholder = { Text(strings.eventPlaceholder) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = cdDays,
                                    onValueChange = { cdDays = it.filter(Char::isDigit).take(3) },
                                    placeholder = { Text(strings.daysPlaceholder) },
                                    singleLine = true,
                                    modifier = Modifier.width(68.dp)
                                )
                                IconButton(
                                    onClick = {
                                        val d = cdDays.toIntOrNull() ?: 0
                                        if (cdTitle.isNotBlank() && d > 0) {
                                            onAddCountdown(cdTitle, d)
                                            cdTitle = ""
                                        }
                                    }
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = strings.addBtn, tint = glass.accent)
                                }
                            }
                            if (countdowns.isEmpty()) {
                                Text(strings.swipeWidgetsHint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                countdowns.take(2).forEach { cd ->
                                    val daysLeft = ((cd.targetDateMs - System.currentTimeMillis()) / 86_400_000L).coerceAtLeast(0L)
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Text(cd.title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f), maxLines = 1)
                                        Text("${strings.inDaysPrefix} $daysLeft ${strings.daysSuffix}", style = MaterialTheme.typography.labelMedium, color = glass.accentText)
                                        IconButton(onClick = { onDeleteCountdown(cd.id) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = strings.deleteBtn, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
