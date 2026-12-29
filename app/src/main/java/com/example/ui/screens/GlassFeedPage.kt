package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.IconStyle
import com.example.launcher.CalendarEventItem
import com.example.launcher.CountdownEvent
import com.example.launcher.FocusProfile
import com.example.launcher.InstalledApp
import com.example.launcher.LiveNotificationItem
import com.example.launcher.MediaTrackState
import com.example.launcher.QuickNoteItem
import com.example.launcher.UsageSummaryItem
import com.example.ui.components.MiniGlassWidgetStack
import com.example.ui.components.NativeAppWidgetCard
import com.example.ui.components.QuickActionsBar
import com.example.ui.components.StyledAppIcon
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.LocalGlassConfig
import com.example.ui.theme.LocalVitroStrings

/**
 * Left-side "Glass Feed" pane: Focus Profile switcher, live Mini Media Player,
 * Quick Notes / Mini Todo, Notification Digest, top apps, and native AppWidget slot.
 */
@Composable
fun GlassFeedPage(
    activeProfile: FocusProfile,
    mediaState: MediaTrackState,
    notes: List<QuickNoteItem>,
    notifications: List<LiveNotificationItem>,
    topApps: List<InstalledApp>,
    nativeWidgetIds: List<Int>,
    nativeWidgetHeights: Map<Int, Int> = emptyMap(),
    homeWidgetIds: List<Int> = emptyList(),
    usageItems: List<UsageSummaryItem> = emptyList(),
    hasUsageAccess: Boolean = false,
    calendarEvents: List<CalendarEventItem> = emptyList(),
    countdowns: List<CountdownEvent> = emptyList(),
    torchOn: Boolean = false,
    iconStyle: IconStyle,
    hasNotificationAccess: Boolean,
    onSelectProfile: (FocusProfile) -> Unit,
    onToggleTorch: () -> Unit = {},
    onOpenCamera: () -> Unit = {},
    onOpenSearch: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onGrantUsageAccess: () -> Unit = {},
    onRefreshCalendar: () -> Unit = {},
    onAddCountdown: (String, Int) -> Unit = { _, _ -> },
    onDeleteCountdown: (String) -> Unit = {},
    onMediaPlayPause: () -> Unit,
    onMediaPrev: () -> Unit,
    onMediaNext: () -> Unit,
    onAddNote: (String) -> Unit,
    onToggleNote: (String) -> Unit,
    onDeleteNote: (String) -> Unit,
    onGrantNotifications: () -> Unit,
    onLaunchApp: (InstalledApp) -> Unit,
    onWidgetAdded: (Int) -> Unit,
    onWidgetRemoved: (Int) -> Unit,
    onSetWidgetHeight: (Int, Int) -> Unit = { _, _ -> },
    onToggleWidgetHome: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassConfig.current
    val strings = LocalVitroStrings.current
    var noteInput by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val titleShadow = Shadow(
            color = if (glass.useLightTextOnWallpaper) Color.Black.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.72f),
            offset = Offset(0f, 2f),
            blurRadius = 8f
        )
        Text(
            text = "Glass Feed",
            style = MaterialTheme.typography.headlineMedium.copy(shadow = titleShadow),
            color = if (glass.useLightTextOnWallpaper) Color.White else MaterialTheme.colorScheme.onBackground
        )

        // Search bar moved into Glass Feed cleanly
        GlassSurface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenSearch)
                .testTag("feed_search_pill"),
            shape = RoundedCornerShape(50),
            elevatedAlphaBoost = 0.08f
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = strings.quickSearch,
                    tint = glass.accentText,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = strings.feedSearchPlaceholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.90f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = glass.accentText,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        QuickActionsBar(
            torchOn = torchOn,
            onToggleTorch = onToggleTorch,
            onOpenCamera = onOpenCamera,
            onOpenSearch = onOpenSearch,
            onOpenSettings = onOpenSettings
        )

        // Focus Profile selector
        GlassSurface(shape = RoundedCornerShape(24.dp), elevatedAlphaBoost = 0.10f) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("${strings.focusActivePrefix}: ${strings.focusLabel(activeProfile.name)}", style = MaterialTheme.typography.titleMedium)
                Text(
                    strings.focusDesc(activeProfile.name),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.84f)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                        .drawWithContent {
                            drawContent()
                            drawRect(
                                brush = Brush.horizontalGradient(
                                    0.0f to Color.Black,
                                    0.86f to Color.Black,
                                    1.0f to Color.Transparent
                                ),
                                blendMode = BlendMode.DstIn
                            )
                        }
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FocusProfile.entries.forEach { profile ->
                        val selected = profile == activeProfile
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
                                .clickable { onSelectProfile(profile) }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                                .testTag("focus_profile_${profile.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = strings.focusLabel(profile.name),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) glass.accentText else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                }
            }
        }

        // Mini Media Player card
        GlassSurface(shape = RoundedCornerShape(24.dp), elevatedAlphaBoost = 0.09f) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(glass.accent.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = glass.accent)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (mediaState.hasActiveController) mediaState.title else strings.mediaNoneActive,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = when {
                                mediaState.hasActiveController -> mediaState.artist
                                !hasNotificationAccess -> strings.mediaNeedNotif
                                else -> strings.mediaHint
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onMediaPrev,
                        enabled = mediaState.hasActiveController,
                        modifier = Modifier.testTag("media_prev_button")
                    ) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "Piesa anterioară")
                    }
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(glass.accent.copy(alpha = if (mediaState.hasActiveController) 0.28f else 0.10f))
                            .clickable(enabled = mediaState.hasActiveController, onClick = onMediaPlayPause)
                            .testTag("media_play_pause_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (mediaState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (mediaState.isPlaying) "Pauză" else "Redare",
                            tint = glass.accentText
                        )
                    }
                    IconButton(
                        onClick = onMediaNext,
                        enabled = mediaState.hasActiveController,
                        modifier = Modifier.testTag("media_next_button")
                    ) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "Piesa următoare")
                    }
                }
            }
        }

        // Quick Notes / Mini Todo card
        GlassSurface(shape = RoundedCornerShape(24.dp), elevatedAlphaBoost = 0.09f) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(strings.quickNotesTitle, style = MaterialTheme.typography.titleMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = noteInput,
                        onValueChange = { noteInput = it.take(120) },
                        placeholder = { Text(strings.quickNotePlaceholder) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_note_input")
                    )
                    Spacer(Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            if (noteInput.isNotBlank()) {
                                onAddNote(noteInput)
                                noteInput = ""
                            }
                        },
                        modifier = Modifier.testTag("quick_note_add_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = strings.addBtn, tint = glass.accentText)
                    }
                }
                if (notes.isEmpty()) {
                    Text(
                        text = strings.quickNotesEmpty,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    notes.take(8).forEach { note ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onToggleNote(note.id) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (note.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                contentDescription = if (note.completed) "Completat" else "Necompletat",
                                tint = if (note.completed) glass.accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = note.text,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    textDecoration = if (note.completed) TextDecoration.LineThrough else TextDecoration.None
                                ),
                                color = if (note.completed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            IconButton(onClick = { onDeleteNote(note.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Șterge notița", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        MiniGlassWidgetStack(
            usageItems = usageItems,
            hasUsageAccess = hasUsageAccess,
            calendarEvents = calendarEvents,
            countdowns = countdowns,
            onGrantUsageAccess = onGrantUsageAccess,
            onRefreshCalendar = onRefreshCalendar,
            onAddCountdown = onAddCountdown,
            onDeleteCountdown = onDeleteCountdown
        )

        // Top apps summary
        if (topApps.isNotEmpty()) {
            GlassSurface(shape = RoundedCornerShape(24.dp), elevatedAlphaBoost = 0.04f) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.topAppsTitle, style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        topApps.take(4).forEach { app ->
                            Column(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onLaunchApp(app) }
                                    .padding(6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                StyledAppIcon(
                                    drawable = app.icon,
                                    label = app.label,
                                    iconStyle = iconStyle,
                                    size = 44.dp,
                                    preRendered = app.iconBitmap,
                                    foregroundBitmap = app.foregroundBitmap,
                                    monochromeBitmap = app.monochromeBitmap,
                                    isLightForeground = app.isLightForeground
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Notification digest
        GlassSurface(shape = RoundedCornerShape(24.dp), elevatedAlphaBoost = 0.10f) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Notifications, contentDescription = null, tint = glass.accentText, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("${strings.notifDigestTitle} (${notifications.size})", style = MaterialTheme.typography.titleMedium)
                    }
                    if (!hasNotificationAccess) {
                        Text(
                            text = strings.enableBadge,
                            style = MaterialTheme.typography.labelLarge,
                            color = glass.accentText,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable(onClick = onGrantNotifications)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                if (notifications.isEmpty()) {
                    Text(
                        text = if (hasNotificationAccess) strings.notifDigestClean else strings.notifDigestNeedPerm,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    notifications.take(4).forEach { n ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                                .padding(10.dp)
                        ) {
                            Text(n.appName, style = MaterialTheme.typography.labelSmall, color = glass.accentText)
                            Text(n.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (n.text.isNotBlank()) {
                                Text(
                                    n.text,
                                    style = MaterialTheme.typography.bodySmall,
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

        // Real Native Android AppWidget Host slot
        NativeAppWidgetCard(
            widgetIds = nativeWidgetIds,
            onWidgetAdded = onWidgetAdded,
            onWidgetRemoved = onWidgetRemoved,
            widgetHeights = nativeWidgetHeights,
            homeWidgetIds = homeWidgetIds,
            onSetWidgetHeight = onSetWidgetHeight,
            onTogglePinHome = onToggleWidgetHome
        )

        Spacer(Modifier.height(16.dp))
    }
}
