package com.example.ui.components

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material3.minimumInteractiveComponentSize
import com.example.data.DailyThemeConfig
import com.example.data.IconStyle
import com.example.data.SmartInsight
import com.example.data.VitroDefaults
import com.example.launcher.DeviceStatus
import com.example.launcher.InstalledApp
import com.example.launcher.LiveNotificationItem
import com.example.launcher.WeatherState
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.LocalGlassConfig
import com.example.ui.theme.LocalVitroStrings
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GlassClockHeader(
    todayTheme: DailyThemeConfig,
    deviceStatus: DeviceStatus,
    batterySaverGlass: Boolean,
    weatherState: WeatherState = WeatherState(),
    onRefreshWeather: () -> Unit = {},
    onToggleBatterySaver: () -> Unit,
    onClockLongClick: () -> Unit = {},
    clockScale: Float = 1.0f,
    clockAlignment: String = "START",
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassConfig.current
    val strings = LocalVitroStrings.current
    var now by remember { mutableStateOf(Date()) }
    var showHourlyForecast by remember { mutableStateOf(false) }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onRefreshWeather()
    }

    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            delay(2_000L)
        }
    }
    val timeText = remember(now) { SimpleDateFormat("HH:mm", Locale.getDefault()).format(now) }
    val dateText = remember(now, strings.localeTag) {
        SimpleDateFormat("EEEE, d MMMM", Locale.forLanguageTag(strings.localeTag)).format(now)
            .replaceFirstChar { it.uppercase() }
    }
    val textAlignHoriz = when (clockAlignment) {
        "CENTER" -> Alignment.CenterHorizontally
        "END" -> Alignment.End
        else -> Alignment.Start
    }
    val useLightText = glass.useLightTextOnWallpaper
    val textShadow = Shadow(
        color = if (useLightText) Color.Black.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.70f),
        offset = Offset(0f, 2f),
        blurRadius = 8f
    )

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val widthFactor = (maxWidth.value / 340f).coerceIn(0.62f, 1.15f)
        val scaledSp = (46f * clockScale * widthFactor).coerceIn(24f, 68f).sp
        val compactMode = maxWidth < 235.dp

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (clockAlignment == "END" && !compactMode) {
                    BatteryStatusBadge(
                        deviceStatus = deviceStatus,
                        batterySaverGlass = batterySaverGlass,
                        onToggleBatterySaver = onToggleBatterySaver
                    )
                    Spacer(Modifier.width(10.dp))
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .combinedClickable(
                            onClick = {},
                            onLongClick = onClockLongClick
                        ),
                    horizontalAlignment = textAlignHoriz
                ) {
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontFeatureSettings = "tnum",
                            fontSize = scaledSp,
                            lineHeight = scaledSp * 1.04f,
                            shadow = textShadow
                        ),
                        color = if (useLightText) Color.White else MaterialTheme.colorScheme.onBackground,
                        maxLines = 1
                    )
                    Text(
                        text = dateText,
                        style = MaterialTheme.typography.bodyMedium.copy(shadow = textShadow),
                        color = if (useLightText) Color.White.copy(alpha = 0.88f) else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    ClockWeatherPill(
                        weatherState = weatherState,
                        expanded = showHourlyForecast,
                        onClick = {
                            when {
                                !weatherState.hasPermission -> locationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                                weatherState.loaded -> showHourlyForecast = !showHourlyForecast
                                else -> onRefreshWeather()
                            }
                        }
                    )
                }

                if (clockAlignment != "END" && !compactMode) {
                    Spacer(Modifier.width(10.dp))
                    BatteryStatusBadge(
                        deviceStatus = deviceStatus,
                        batterySaverGlass = batterySaverGlass,
                        onToggleBatterySaver = onToggleBatterySaver
                    )
                }
            }

        AnimatedVisibility(visible = showHourlyForecast && weatherState.loaded && weatherState.hourly.isNotEmpty()) {
            GlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                elevatedAlphaBoost = 0.06f
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${weatherState.cityName} • ${weatherState.conditionLabel}",
                            style = MaterialTheme.typography.labelLarge,
                            color = glass.accentText
                        )
                        IconButton(onClick = onRefreshWeather) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Actualizează vremea",
                                tint = glass.accentText,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        weatherState.hourly.take(5).forEach { point ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = point.hourLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Icon(
                                    imageVector = weatherIconFor(point.weatherCode, weatherState.isDay),
                                    contentDescription = null,
                                    tint = glass.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "${point.tempC}°",
                                    style = MaterialTheme.typography.labelLarge,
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
}

@Composable
private fun ClockWeatherPill(
    weatherState: WeatherState,
    expanded: Boolean,
    onClick: () -> Unit
) {
    val glass = LocalGlassConfig.current
    val strings = LocalVitroStrings.current
    GlassSurface(
        shape = RoundedCornerShape(50),
        elevatedAlphaBoost = 0.04f,
        modifier = Modifier
            .clickable(onClick = onClick)
            .testTag("clock_weather_pill")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = if (weatherState.loaded) weatherIconFor(weatherState.weatherCode, weatherState.isDay) else Icons.Rounded.WbSunny,
                contentDescription = strings.refreshWeather,
                tint = glass.accent,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = when {
                    !weatherState.hasPermission -> strings.activateWeatherLive
                    weatherState.loading && !weatherState.loaded -> strings.loadingWeather
                    weatherState.loaded -> "${weatherState.currentTempC}°C • ${weatherState.cityName}"
                    else -> weatherState.error ?: strings.refreshWeather
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (weatherState.loaded && weatherState.hourly.isNotEmpty()) {
                Icon(
                    imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                    contentDescription = if (expanded) "Ascunde prognoza" else "Arată prognoza orară",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

private fun weatherIconFor(code: Int, isDay: Boolean) = when (code) {
    0 -> if (isDay) Icons.Rounded.WbSunny else Icons.Rounded.NightsStay
    1, 2, 3, 45, 48 -> Icons.Rounded.Cloud
    in 51..67, in 80..82 -> Icons.Rounded.WaterDrop
    in 71..77, in 85..86 -> Icons.Rounded.AcUnit
    in 95..99 -> Icons.Rounded.Thunderstorm
    else -> Icons.Rounded.Cloud
}

@Composable
private fun BatteryStatusBadge(
    deviceStatus: DeviceStatus,
    batterySaverGlass: Boolean,
    onToggleBatterySaver: () -> Unit
) {
    val glass = LocalGlassConfig.current
    GlassSurface(
        modifier = Modifier
            .clickable(onClick = onToggleBatterySaver)
            .testTag("battery_saver_pill"),
        shape = RoundedCornerShape(18.dp),
        elevatedAlphaBoost = 0.06f
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (deviceStatus.charging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                    contentDescription = "Nivel baterie",
                    tint = if (batterySaverGlass) MaterialTheme.colorScheme.tertiary else glass.accent,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "${deviceStatus.batteryPercent}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (glass.isDarkGlass) Icons.Rounded.NightsStay else Icons.Rounded.WbSunny,
                    contentDescription = null,
                    tint = glass.accent,
                    modifier = Modifier.size(12.dp)
                )
                Spacer(Modifier.width(3.dp))
                Text(
                    text = when {
                        deviceStatus.charging -> LocalVitroStrings.current.statusCharging
                        batterySaverGlass -> LocalVitroStrings.current.statusEco
                        else -> LocalVitroStrings.current.statusFluid
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun SmartWidgetStack(
    insight: SmartInsight?,
    recommendedApps: List<InstalledApp>,
    iconStyle: IconStyle,
    aiLoading: Boolean,
    aiError: String?,
    notifications: List<LiveNotificationItem>,
    hasNotificationAccess: Boolean,
    deviceStatus: DeviceStatus,
    onRefreshAi: () -> Unit,
    onLocalSort: () -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onOpenNotificationApp: (String) -> Unit,
    onGrantNotificationAccess: () -> Unit,
    compactScale: Float = 1.0f,
    insightLangCode: String = "",
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassConfig.current
    var activeTab by remember { mutableStateOf(0) } // 0=AI Focus, 1=Notificări, 2=Sistem
    val innerPad = (10f * compactScale).coerceIn(7f, 16f).dp
    val cardInk = if (glass.isDarkGlass) Color(0xFFF8FAFC) else Color(0xFF040914)

    GlassSurface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        elevatedAlphaBoost = 0.14f
    ) {
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.material3.LocalContentColor provides cardInk
        ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val isNarrow = maxWidth < 250.dp
            val maxRecApps = if (maxWidth < 210.dp) 2 else if (maxWidth < 280.dp) 3 else 4
            Column(modifier = Modifier.padding(innerPad)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(if (isNarrow) 4.dp else 6.dp)
                    ) {
                        WidgetTabChip(
                            selected = activeTab == 0,
                            label = if (isNarrow) "AI" else "Gemini AI",
                            tag = "widget_tab_ai",
                            onClick = { activeTab = 0 }
                        )
                        WidgetTabChip(
                            selected = activeTab == 1,
                            label = if (notifications.isNotEmpty()) "${LocalVitroStrings.current.tabLive} (${notifications.size})" else LocalVitroStrings.current.tabLive,
                            tag = "widget_tab_live",
                            onClick = { activeTab = 1 }
                        )
                        WidgetTabChip(
                            selected = activeTab == 2,
                            label = LocalVitroStrings.current.tabSystemShort,
                            tag = "widget_tab_system",
                            onClick = { activeTab = 2 }
                        )
                    }
                    IconButton(
                        onClick = onRefreshAi,
                        modifier = Modifier.testTag("widget_ai_refresh_button")
                    ) {
                        if (aiLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = glass.accent
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Actualizează widget inteligent",
                                tint = glass.accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height((6f * compactScale).coerceIn(4f, 10f).dp))

                AnimatedContent(targetState = activeTab, label = "smart_widget_content") { tab ->
                    when (tab) {
                        0 -> AiFocusWidgetBody(
                            insight = insight,
                            recommendedApps = recommendedApps.take(maxRecApps),
                            iconStyle = iconStyle,
                            aiLoading = aiLoading,
                            aiError = aiError,
                            onRefreshAi = onRefreshAi,
                            onLocalSort = onLocalSort,
                            onLaunchApp = onLaunchApp,
                            insightLangCode = insightLangCode
                        )
                        1 -> LiveNotificationsWidgetBody(
                            notifications = notifications,
                            hasAccess = hasNotificationAccess,
                            onOpenApp = onOpenNotificationApp,
                            onGrantAccess = onGrantNotificationAccess
                        )
                        else -> SystemPulseWidgetBody(deviceStatus = deviceStatus)
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun WidgetTabChip(
    selected: Boolean,
    label: String,
    tag: String,
    onClick: () -> Unit
) {
    val glass = LocalGlassConfig.current
    val chipInk = if (glass.isDarkGlass) Color(0xFFF8FAFC) else Color(0xFF040914)
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(50))
            .background(
                when {
                    selected -> glass.accent.copy(alpha = if (glass.isDarkGlass) 0.34f else 0.24f)
                    !glass.isDarkGlass -> Color.White.copy(alpha = 0.56f)
                    else -> Color.White.copy(alpha = 0.12f)
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 7.dp)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) glass.accentText else chipInk
        )
    }
}

@Composable
private fun AiFocusWidgetBody(
    insight: SmartInsight?,
    recommendedApps: List<InstalledApp>,
    iconStyle: IconStyle,
    aiLoading: Boolean,
    aiError: String?,
    onRefreshAi: () -> Unit,
    onLocalSort: () -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    insightLangCode: String = ""
) {
    val glass = LocalGlassConfig.current
    val strings = LocalVitroStrings.current
    val effectiveInsightLang = insightLangCode.ifBlank { "RO" }
    val insightMatchesLanguage = insight != null && effectiveInsightLang.equals(strings.langCode, ignoreCase = true)
    val primaryInk = if (glass.isDarkGlass) Color(0xFFF8FAFC) else Color(0xFF040914)
    val secondaryInk = if (glass.isDarkGlass) Color(0xFFE2E8F0) else Color(0xFF1E293B)
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onRefreshAi)
                .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(glass.accent.copy(alpha = if (glass.isDarkGlass) 0.28f else 0.20f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = glass.accentText,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when {
                        aiLoading -> strings.aiAnalyzing
                        !aiError.isNullOrBlank() -> strings.localSortReady
                        insightMatchesLanguage -> insight!!.headline
                        else -> strings.aiReadyTitle
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = primaryInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = when {
                        !aiError.isNullOrBlank() -> aiError
                        insightMatchesLanguage -> insight!!.summary
                        else -> strings.aiReadySubtitle
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (!aiError.isNullOrBlank()) {
                        if (glass.isDarkGlass) Color(0xFFFF8A9B) else Color(0xFFB91C1C)
                    } else {
                        secondaryInk
                    },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (recommendedApps.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                recommendedApps.take(4).forEach { app ->
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (glass.isDarkGlass) Color.White.copy(alpha = 0.10f)
                                else Color.White.copy(alpha = 0.56f)
                            )
                            .clickable { onLaunchApp(app) }
                            .padding(6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        StyledAppIcon(
                            drawable = app.icon,
                            label = app.label,
                            iconStyle = iconStyle,
                            size = 30.dp,
                            preRendered = app.iconBitmap,
                            foregroundBitmap = app.foregroundBitmap,
                            monochromeBitmap = app.monochromeBitmap,
                            isLightForeground = app.isLightForeground
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(50))
                        .background(glass.accent.copy(alpha = if (glass.isDarkGlass) 0.30f else 0.22f))
                        .clickable(onClick = onLocalSort)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("widget_local_sort_button"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Category,
                        contentDescription = "Sortează local",
                        tint = glass.accentText,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = strings.localShortBtn,
                        style = MaterialTheme.typography.labelMedium,
                        color = glass.accentText
                    )
                }
            }
        } else if (insightMatchesLanguage && aiError.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(glass.accent.copy(alpha = 0.12f))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = null,
                    tint = glass.accent,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = insight.focusTip,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun LiveNotificationsWidgetBody(
    notifications: List<LiveNotificationItem>,
    hasAccess: Boolean,
    onOpenApp: (String) -> Unit,
    onGrantAccess: () -> Unit
) {
    val glass = LocalGlassConfig.current
    if (!hasAccess) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(glass.accent.copy(alpha = 0.12f))
                .clickable(onClick = onGrantAccess)
                .padding(12.dp)
                .testTag("grant_notifications_cta"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.NotificationsActive,
                contentDescription = null,
                tint = glass.accent,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = LocalVitroStrings.current.enableNotifTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = LocalVitroStrings.current.enableNotifSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        return
    }
    if (notifications.isEmpty()) {
        Text(
            text = LocalVitroStrings.current.noNotificationsQuiet,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 8.dp)
        )
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        notifications.take(2).forEach { notif ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
                    .clickable { onOpenApp(notif.packageName) }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(glass.accent)
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${notif.appName} • ${notif.title}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (notif.text.isNotBlank()) {
                        Text(
                            text = notif.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SystemPulseWidgetBody(deviceStatus: DeviceStatus) {
    val glass = LocalGlassConfig.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = LocalVitroStrings.current.batteryAndPerf,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${deviceStatus.batteryPercent}%",
                style = MaterialTheme.typography.labelSmall,
                color = glass.accentText
            )
        }
        LinearProgressIndicator(
            progress = { deviceStatus.batteryPercent / 100f },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50)),
            color = glass.accent,
            trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (deviceStatus.isDefaultLauncher) LocalVitroStrings.current.launcherActive else LocalVitroStrings.current.launcherPreview,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = if (deviceStatus.hasUsageStatsAccess) LocalVitroStrings.current.statsOn else LocalVitroStrings.current.statsLocal,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
