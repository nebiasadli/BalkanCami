package com.balkancami.app.presentation.notifications

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.balkancami.app.R
import com.balkancami.app.core.designsystem.BalkanCard
import com.balkancami.app.core.designsystem.GoldSwitch
import com.balkancami.app.core.designsystem.PillTag
import com.balkancami.app.core.designsystem.balkanColors
import com.balkancami.app.domain.model.BulkNotificationSettings
import com.balkancami.app.domain.model.MosqueNotificationSettings
import com.balkancami.app.domain.model.NotificationSoundType
import com.balkancami.app.domain.model.PrayerSoundMode
import com.balkancami.app.domain.model.PrayerType
import com.balkancami.app.domain.model.PreviewAudio
import com.balkancami.app.domain.model.ReminderOptions
import com.balkancami.app.presentation.common.BalkanSubScreen
import com.balkancami.app.presentation.common.icon
import com.balkancami.app.presentation.common.labelRes
import com.balkancami.app.presentation.common.localizedName
import com.balkancami.app.presentation.common.soundIndicatorText

/**
 * The single notification settings screen.
 *
 * Section A: prayer notifications (master switch, all-times template, per-prayer settings).
 * Section B: mosque / Facebook notifications (posts, live, sound, vibration).
 * Section C: system checks (permission, exact alarms, health, test notification).
 *
 * Every editor writes through the same repository, so the home cards, alarms and this screen can
 * never disagree.
 */
@Composable
fun NotificationSettingsScreen(
    focusPrayer: String?,
    onBack: () -> Unit,
    onOpenAudio: () -> Unit,
    onOpenHealth: () -> Unit,
    viewModel: NotificationSettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = balkanColors

    val initial = remember(focusPrayer) { PrayerType.fromNameOrNull(focusPrayer) }
    LaunchedEffect(initial) {
        if (initial != null && initial !in state.expanded) viewModel.toggleExpanded(initial)
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.onResume()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Leaving the screen always releases the preview player.
    DisposableEffect(Unit) {
        onDispose { viewModel.stopPreview() }
    }

    BalkanSubScreen(
        title = stringResource(R.string.notifications_title),
        subtitle = stringResource(R.string.notifications_subtitle),
        onBack = onBack,
    ) {
        // ---------------- A. Prayer notifications ----------------
        SectionLabel(stringResource(R.string.notifications_section_prayer))

        BulkSettingsCard(
            bulk = state.bulk,
            previewing = state.activePreview,
            onEnabled = viewModel::setBulkEnabled,
            onSound = viewModel::setBulkSound,
            onPreview = viewModel::previewSound,
            onStopPreview = viewModel::stopPreview,
            onVibration = viewModel::setBulkVibration,
            onPreReminder = viewModel::setBulkPreReminder,
            onPreMinutes = viewModel::setBulkPreMinutes,
            onApply = viewModel::applyBulkToAll,
        )

        BalkanCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (state.masterEnabled) {
                        Icons.Rounded.NotificationsActive
                    } else {
                        Icons.Rounded.Notifications
                    },
                    contentDescription = null,
                    tint = colors.gold,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_master_switch),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = stringResource(R.string.settings_master_switch_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted,
                    )
                }
                GoldSwitch(
                    checked = state.masterEnabled,
                    onCheckedChange = viewModel::setMasterEnabled,
                )
            }
        }

        state.preferences.keys
            .sortedBy { PrayerType.ordered.indexOf(it) }
            .forEach { type ->
                PrayerNotificationCard(
                    type = type,
                    state = state,
                    expanded = type in state.expanded,
                    onToggleExpand = { viewModel.toggleExpanded(type) },
                    onEnabled = { viewModel.setNotificationEnabled(type, it) },
                    onSound = { viewModel.setSound(type, it) },
                    onVibration = { viewModel.setVibration(type, it) },
                    onPreEnabled = { viewModel.setPreReminderEnabled(type, it) },
                    onPreMinutes = { viewModel.setPreReminderMinutes(type, it) },
                    onPreview = viewModel::previewSound,
                    onStopPreview = viewModel::stopPreview,
                )
            }

        // ---------------- B. Mosque notifications ----------------
        SectionLabel(stringResource(R.string.notifications_section_mosque))
        MosqueSettingsCard(
            mosque = state.mosque,
            onPosts = viewModel::setMosquePosts,
            onLive = viewModel::setMosqueLive,
            onSound = viewModel::setMosqueSound,
            onVibration = viewModel::setMosqueVibration,
            onAllOff = viewModel::disableAllMosqueNotifications,
        )

        // ---------------- C. Notification control ----------------
        SectionLabel(stringResource(R.string.notifications_section_controls))
        ControlCard(
            notificationsGranted = state.system.notificationsGranted,
            exactAlarmsAllowed = state.system.exactAlarmsAllowed,
            onOpenSystemSettings = viewModel::openSystemNotificationSettings,
            onOpenExactAlarmSettings = viewModel::openExactAlarmSettings,
            onTest = viewModel::sendTestNotification,
            onOpenHealth = onOpenHealth,
            onOpenAudio = onOpenAudio,
        )

        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun SectionLabel(text: String) {
    val colors = balkanColors
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = colors.gold,
        modifier = Modifier.padding(start = 4.dp, top = 4.dp),
    )
}

@Composable
private fun BulkSettingsCard(
    bulk: BulkNotificationSettings,
    previewing: PreviewAudio?,
    onEnabled: (Boolean) -> Unit,
    onSound: (PrayerSoundMode) -> Unit,
    onPreview: (PrayerSoundMode) -> Unit,
    onStopPreview: () -> Unit,
    onVibration: (Boolean) -> Unit,
    onPreReminder: (Boolean) -> Unit,
    onPreMinutes: (Int) -> Unit,
    onApply: () -> Unit,
) {
    val colors = balkanColors
    BalkanCard(modifier = Modifier.fillMaxWidth(), highlighted = true) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceElevated),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = null,
                    tint = colors.gold,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.notifications_bulk_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                )
                Text(
                    text = stringResource(R.string.notifications_bulk_body),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        SwitchRow(
            title = stringResource(R.string.notifications_bulk_enable),
            subtitle = stringResource(R.string.notifications_bulk_enable_body),
            checked = bulk.notificationEnabled,
            onCheckedChange = onEnabled,
        )

        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.notifications_sound_title),
            style = MaterialTheme.typography.labelLarge,
            color = colors.gold,
        )
        SoundModeRows(
            selected = bulk.soundMode,
            previewing = previewing,
            onSelect = onSound,
            onPreview = onPreview,
            onStopPreview = onStopPreview,
        )

        Spacer(Modifier.height(8.dp))
        SwitchRow(
            title = stringResource(R.string.notifications_vibration),
            subtitle = stringResource(R.string.notifications_vibration_body),
            checked = bulk.vibrationEnabled,
            onCheckedChange = onVibration,
        )
        SwitchRow(
            title = stringResource(R.string.notifications_pre_reminder_title),
            subtitle = stringResource(R.string.notifications_pre_reminder_body),
            checked = bulk.preReminderEnabled,
            onCheckedChange = onPreReminder,
        )
        if (bulk.preReminderEnabled) {
            ReminderStepper(
                minutes = bulk.preReminderMinutes,
                onMinutes = onPreMinutes,
            )
        }

        Spacer(Modifier.height(6.dp))
        TextButton(onClick = onApply) {
            Text(
                text = stringResource(R.string.notifications_apply_all),
                color = colors.gold,
            )
        }
    }
}

@Composable
private fun MosqueSettingsCard(
    mosque: MosqueNotificationSettings,
    onPosts: (Boolean) -> Unit,
    onLive: (Boolean) -> Unit,
    onSound: (Boolean) -> Unit,
    onVibration: (Boolean) -> Unit,
    onAllOff: () -> Unit,
) {
    val colors = balkanColors
    BalkanCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.Verified,
                contentDescription = null,
                tint = colors.gold,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.notifications_mosque_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                )
                Text(
                    text = stringResource(R.string.notifications_mosque_body),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                )
            }
        }

        Spacer(Modifier.height(6.dp))
        SwitchRow(
            title = stringResource(R.string.notifications_mosque_posts),
            subtitle = stringResource(R.string.notifications_mosque_posts_body),
            checked = mosque.postsEnabled,
            onCheckedChange = onPosts,
        )
        SwitchRow(
            title = stringResource(R.string.notifications_mosque_live),
            subtitle = stringResource(R.string.notifications_mosque_live_body),
            checked = mosque.liveEnabled,
            onCheckedChange = onLive,
        )
        SwitchRow(
            title = stringResource(R.string.notifications_mosque_sound),
            subtitle = stringResource(R.string.notifications_mosque_sound_body),
            checked = mosque.soundEnabled,
            onCheckedChange = onSound,
        )
        SwitchRow(
            title = stringResource(R.string.notifications_vibration),
            subtitle = stringResource(R.string.notifications_mosque_vibration_body),
            checked = mosque.vibrationEnabled,
            onCheckedChange = onVibration,
        )

        Spacer(Modifier.height(4.dp))
        TextButton(
            onClick = onAllOff,
            enabled = mosque.anyEnabled,
        ) {
            Text(
                text = stringResource(R.string.notifications_mosque_disable_all),
                color = if (mosque.anyEnabled) colors.gold else colors.textMuted,
            )
        }
    }
}

@Composable
private fun ControlCard(
    notificationsGranted: Boolean,
    exactAlarmsAllowed: Boolean,
    onOpenSystemSettings: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onTest: () -> Unit,
    onOpenHealth: () -> Unit,
    onOpenAudio: () -> Unit,
) {
    val colors = balkanColors
    BalkanCard(modifier = Modifier.fillMaxWidth()) {
        DiagnosisRow(
            title = stringResource(R.string.notifications_permission_title),
            value = if (notificationsGranted) {
                stringResource(R.string.state_granted)
            } else {
                stringResource(R.string.state_missing)
            },
            good = notificationsGranted,
            onClick = onOpenSystemSettings,
        )
        DiagnosisRow(
            title = stringResource(R.string.notifications_exact_alarm_title),
            value = if (exactAlarmsAllowed) {
                stringResource(R.string.state_granted)
            } else {
                stringResource(R.string.state_missing)
            },
            good = exactAlarmsAllowed,
            onClick = onOpenExactAlarmSettings,
        )
        DiagnosisRow(
            title = stringResource(R.string.settings_notification_health),
            value = stringResource(R.string.settings_notification_health_body),
            good = true,
            onClick = onOpenHealth,
        )
        DiagnosisRow(
            title = stringResource(R.string.settings_audio_preview),
            value = stringResource(R.string.settings_audio_preview_body),
            good = true,
            onClick = onOpenAudio,
        )

        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onTest) {
                Icon(
                    imageVector = Icons.Rounded.Notifications,
                    contentDescription = null,
                    tint = colors.gold,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.health_test_notification),
                    color = colors.gold,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}

@Composable
private fun DiagnosisRow(
    title: String,
    value: String,
    good: Boolean,
    onClick: () -> Unit,
) {
    val colors = balkanColors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .defaultMinSize(minHeight = 52.dp)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textPrimary,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted,
            )
        }
        PillTag(
            text = if (good) {
                stringResource(R.string.state_ok)
            } else {
                stringResource(R.string.state_action_needed)
            },
            emphasised = good,
        )
    }
}

@Composable
private fun PrayerNotificationCard(
    type: PrayerType,
    state: NotificationSettingsUiState,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onEnabled: (Boolean) -> Unit,
    onSound: (PrayerSoundMode) -> Unit,
    onVibration: (Boolean) -> Unit,
    onPreEnabled: (Boolean) -> Unit,
    onPreMinutes: (Int) -> Unit,
    onPreview: (PrayerSoundMode) -> Unit,
    onStopPreview: () -> Unit,
) {
    val colors = balkanColors
    val preference = state.preference(type)
    BalkanCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceElevated),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = type.icon(),
                    contentDescription = null,
                    tint = colors.gold,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = type.localizedName(),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                )
                Text(
                    text = preference.soundIndicatorText(),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                )
            }
            GoldSwitch(
                checked = preference.notificationEnabled,
                onCheckedChange = onEnabled,
            )
            IconButton(onClick = onToggleExpand) {
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = stringResource(
                        if (expanded) R.string.action_collapse else R.string.action_expand
                    ),
                    tint = colors.gold,
                )
            }
        }

        if (expanded) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.notifications_sound_title),
                style = MaterialTheme.typography.labelLarge,
                color = colors.gold,
            )
            SoundModeRows(
                selected = preference.effectiveSoundMode,
                previewing = state.activePreview,
                showFullAdhan = type.isFardPrayer,
                onSelect = onSound,
                onPreview = onPreview,
                onStopPreview = onStopPreview,
            )
            if (!type.isFardPrayer) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.notifications_full_adhan_unavailable),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                )
            }

            Spacer(Modifier.height(8.dp))
            SwitchRow(
                title = stringResource(R.string.notifications_vibration),
                subtitle = stringResource(R.string.notifications_vibration_body),
                checked = preference.vibrationEnabled,
                onCheckedChange = onVibration,
            )

            Spacer(Modifier.height(8.dp))
            SwitchRow(
                title = stringResource(R.string.notifications_pre_reminder_title),
                subtitle = stringResource(R.string.notifications_pre_reminder_body),
                checked = preference.preReminderEnabled,
                onCheckedChange = onPreEnabled,
            )
            if (preference.preReminderEnabled) {
                ReminderStepper(
                    minutes = preference.preReminderMinutes,
                    onMinutes = onPreMinutes,
                )
            }

            Spacer(Modifier.height(10.dp))
            ExplanationBox(type = type, preference = preference)
        }
    }
}

/** [−] 10 dk [+] stepper bound to the persisted per-prayer / bulk reminder lead time. */
@Composable
private fun ReminderStepper(
    minutes: Int,
    onMinutes: (Int) -> Unit,
) {
    val colors = balkanColors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        StepperButton(
            icon = Icons.Rounded.Remove,
            enabled = minutes > ReminderOptions.MIN_MINUTES,
            description = stringResource(R.string.notifications_minutes_decrease),
            onClick = {
                onMinutes((minutes - 1).coerceAtLeast(ReminderOptions.MIN_MINUTES))
            },
        )
        Text(
            text = stringResource(R.string.minutes_value, minutes),
            style = MaterialTheme.typography.titleMedium,
            color = colors.goldLight,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .defaultMinSize(minWidth = 84.dp)
                .padding(horizontal = 4.dp),
        )
        StepperButton(
            icon = Icons.Rounded.Add,
            enabled = minutes < ReminderOptions.MAX_MINUTES,
            description = stringResource(R.string.notifications_minutes_increase),
            onClick = {
                onMinutes((minutes + 1).coerceAtMost(ReminderOptions.MAX_MINUTES))
            },
        )
        Spacer(Modifier.width(2.dp))
        Text(
            text = stringResource(R.string.notifications_minutes_hint),
            style = MaterialTheme.typography.labelSmall,
            color = colors.textMuted,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun StepperButton(
    icon: ImageVector,
    enabled: Boolean,
    description: String,
    onClick: () -> Unit,
) {
    val colors = balkanColors
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(colors.surface)
            .border(1.dp, if (enabled) colors.gold else colors.border, CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = if (enabled) colors.gold else colors.textMuted,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun SoundModeRows(
    selected: PrayerSoundMode,
    previewing: PreviewAudio?,
    onSelect: (PrayerSoundMode) -> Unit,
    onPreview: (PrayerSoundMode) -> Unit,
    onStopPreview: () -> Unit,
    showFullAdhan: Boolean = true,
) {
    PrayerSoundMode.entries
        .filter { showFullAdhan || it != PrayerSoundMode.FULL_ADHAN }
        .forEach { option ->
            val preview = PreviewAudio.of(option)
            SoundOptionRow(
                option = option,
                selected = selected == option,
                onSelect = { onSelect(option) },
                onPreview = preview?.let { { onPreview(option) } },
                onStopPreview = onStopPreview,
                playing = preview != null && previewing == preview,
            )
        }
}

@Composable
private fun SoundOptionRow(
    option: PrayerSoundMode,
    selected: Boolean,
    onSelect: () -> Unit,
    onPreview: (() -> Unit)?,
    onStopPreview: () -> Unit,
    playing: Boolean,
) {
    val colors = balkanColors
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .clip(shape)
            .background(if (selected) colors.gold.copy(alpha = 0.14f) else colors.surface)
            .border(1.dp, if (selected) colors.gold else colors.border, shape)
            .clickable(role = Role.RadioButton, onClick = onSelect)
            .defaultMinSize(minHeight = 48.dp)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = soundIcon(option),
            contentDescription = null,
            tint = if (selected) colors.gold else colors.textMuted,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(option.labelRes()),
                style = MaterialTheme.typography.bodyMedium,
                color = if (selected) colors.goldLight else colors.textPrimary,
            )
            Text(
                text = stringResource(
                    when (option) {
                        PrayerSoundMode.SYSTEM_NOTIFICATION -> R.string.sound_system_default_body
                        PrayerSoundMode.SHORT_ADHAN -> R.string.sound_short_adhan_body
                        PrayerSoundMode.FULL_ADHAN -> R.string.sound_full_adhan_body
                        PrayerSoundMode.SILENT -> R.string.sound_silent_body
                    }
                ),
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted,
            )
        }
        if (onPreview != null) {
            IconButton(onClick = { if (playing) onStopPreview() else onPreview() }) {
                Icon(
                    imageVector = if (playing) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                    contentDescription = stringResource(
                        if (playing) R.string.audio_stop else R.string.audio_play
                    ),
                    tint = colors.gold,
                )
            }
        }
        if (selected) {
            PillTag(text = stringResource(R.string.state_selected), emphasised = true)
        }
    }
}

private fun soundIcon(option: PrayerSoundMode): ImageVector = when (option) {
    PrayerSoundMode.SYSTEM_NOTIFICATION -> Icons.Rounded.VolumeUp
    PrayerSoundMode.SHORT_ADHAN -> Icons.Rounded.MusicNote
    PrayerSoundMode.FULL_ADHAN -> Icons.Rounded.NotificationsActive
    PrayerSoundMode.SILENT -> Icons.Rounded.VolumeOff
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
) {
    val colors = balkanColors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (enabled) colors.textPrimary else colors.textMuted,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted,
            )
        }
        GoldSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
        )
    }
}

@Composable
private fun ExplanationBox(
    type: PrayerType,
    preference: com.balkancami.app.domain.model.PrayerNotificationPreference,
) {
    val colors = balkanColors
    val sound = stringResource(preference.effectiveSoundMode.labelRes())
    val text = when {
        !preference.notificationEnabled -> stringResource(
            R.string.explanation_disabled,
            type.localizedName(),
        )

        preference.effectiveFullAdhan ->
            stringResource(R.string.explanation_full_only, type.localizedName())

        else -> stringResource(R.string.explanation_sound_only, type.localizedName(), sound)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surfaceElevated)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.Notifications,
            contentDescription = null,
            tint = colors.gold,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
        )
    }
}

@Composable
private fun WarningCard(text: String) {
    val colors = balkanColors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surfaceElevated)
            .border(1.dp, colors.gold.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.Warning,
            contentDescription = null,
            tint = colors.gold,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
        )
    }
}
