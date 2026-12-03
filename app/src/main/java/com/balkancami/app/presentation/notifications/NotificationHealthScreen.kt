package com.balkancami.app.presentation.notifications

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.balkancami.app.R
import com.balkancami.app.core.designsystem.BalkanCard
import com.balkancami.app.core.designsystem.DiagnosticRow
import com.balkancami.app.core.designsystem.balkanColors
import com.balkancami.app.core.notifications.NotificationChannels
import com.balkancami.app.core.notifications.PermissionStatus
import com.balkancami.app.domain.model.PlaybackState
import com.balkancami.app.presentation.common.BalkanSubScreen

@Composable
fun NotificationHealthScreen(
    onBack: () -> Unit,
    onOpenAudio: () -> Unit,
    viewModel: NotificationHealthViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = balkanColors
    val context = LocalContext.current

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.refresh()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BalkanSubScreen(
        title = stringResource(R.string.health_title),
        subtitle = stringResource(R.string.health_subtitle),
        onBack = onBack,
        actions = {
            androidx.compose.material3.IconButton(onClick = viewModel::refresh) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.home_refresh),
                    tint = colors.gold,
                )
            }
        },
    ) {
        Text(
            text = stringResource(R.string.health_disclaimer),
            style = MaterialTheme.typography.labelSmall,
            color = colors.textMuted,
        )

        BalkanCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.health_permissions_title),
                style = MaterialTheme.typography.titleSmall,
                color = colors.gold,
            )
            Spacer(Modifier.height(4.dp))
            DiagnosticRow(
                label = stringResource(R.string.health_notification_permission),
                value = if (state.system.notificationsGranted) {
                    stringResource(R.string.health_granted)
                } else {
                    stringResource(R.string.health_denied)
                },
                good = state.system.notificationsGranted,
            )
            DiagnosticRow(
                label = stringResource(R.string.health_exact_alarm_permission),
                value = if (state.system.exactAlarmsAllowed) {
                    stringResource(R.string.health_granted)
                } else {
                    stringResource(R.string.health_denied)
                },
                good = state.system.exactAlarmsAllowed,
            )
            DiagnosticRow(
                label = stringResource(R.string.health_battery),
                value = if (state.system.batteryOptimizationIgnored) {
                    stringResource(R.string.health_unrestricted)
                } else {
                    stringResource(R.string.health_optimized)
                },
                good = state.system.batteryOptimizationIgnored,
            )
            DiagnosticRow(
                label = stringResource(R.string.health_network),
                value = if (state.system.isOnline) {
                    stringResource(R.string.health_online)
                } else {
                    stringResource(R.string.health_offline)
                },
                good = state.system.isOnline,
            )
            DiagnosticRow(
                label = stringResource(R.string.health_master_switch),
                value = if (state.masterEnabled) {
                    stringResource(R.string.health_enabled)
                } else {
                    stringResource(R.string.health_disabled)
                },
                good = state.masterEnabled,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = {
                    runCatching {
                        context.startActivity(PermissionStatus.appNotificationSettingsIntent(context))
                    }
                }) {
                    Text(
                        text = stringResource(R.string.health_open_notification_settings),
                        color = colors.gold,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
                TextButton(onClick = {
                    PermissionStatus.exactAlarmSettingsIntent(context)?.let {
                        runCatching { context.startActivity(it) }
                    }
                }) {
                    Text(
                        text = stringResource(R.string.health_open_alarm_settings),
                        color = colors.gold,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        }

        BalkanCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.health_schedule_title),
                style = MaterialTheme.typography.titleSmall,
                color = colors.gold,
            )
            Spacer(Modifier.height(4.dp))
            DiagnosticRow(
                label = stringResource(R.string.health_next_prayer),
                value = state.nextPrayer,
            )
            DiagnosticRow(
                label = stringResource(R.string.health_next_scheduled),
                value = state.nextScheduled,
            )
            DiagnosticRow(
                label = stringResource(R.string.health_sound_summary),
                value = state.soundSummary,
            )
            DiagnosticRow(
                label = stringResource(R.string.health_full_adhan_summary),
                value = state.fullAdhanSummary,
            )
            DiagnosticRow(
                label = stringResource(R.string.health_last_alarm),
                value = state.lastAlarm,
            )
            DiagnosticRow(
                label = stringResource(R.string.health_last_playback),
                value = state.lastPlayback,
            )
            DiagnosticRow(
                label = stringResource(R.string.health_last_sync),
                value = state.lastSync,
            )
            DiagnosticRow(
                label = stringResource(R.string.health_coverage),
                value = state.coverage,
            )
            TextButton(onClick = viewModel::rescheduleNow) {
                Text(
                    text = stringResource(R.string.health_reschedule),
                    color = colors.gold,
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }

        BalkanCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.health_audio_title),
                style = MaterialTheme.typography.titleSmall,
                color = colors.gold,
            )
            Spacer(Modifier.height(4.dp))
            DiagnosticRow(
                label = stringResource(R.string.health_short_asset),
                value = if (state.shortAdhanAvailable) {
                    stringResource(R.string.health_available)
                } else {
                    stringResource(R.string.health_unavailable)
                },
                good = state.shortAdhanAvailable,
            )
            DiagnosticRow(
                label = stringResource(R.string.health_full_asset),
                value = if (state.fullAdhanAvailable) {
                    stringResource(R.string.health_available)
                } else {
                    stringResource(R.string.health_unavailable)
                },
                good = state.fullAdhanAvailable,
            )
            DiagnosticRow(
                label = stringResource(R.string.health_playback_state),
                value = state.playback.describe(),
            )
            if (state.disabledChannels.isNotEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Warning,
                        contentDescription = null,
                        tint = colors.gold,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.size(6.dp))
                    Text(
                        text = stringResource(
                            R.string.health_channels_disabled,
                            state.disabledChannels.size,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = viewModel::sendTestNotification,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.gold,
                        contentColor = colors.onGold,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Notifications,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.size(6.dp))
                    Text(
                        text = stringResource(R.string.health_test_notification),
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
                Button(
                    onClick = {
                        if (state.playback is PlaybackState.Playing) {
                            viewModel.stopPlayback()
                        } else {
                            viewModel.playAdhanTest()
                        }
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.surfaceElevated,
                        contentColor = colors.goldLight,
                    ),
                ) {
                    Icon(
                        imageVector = if (state.playback is PlaybackState.Playing) {
                            Icons.Rounded.Stop
                        } else {
                            Icons.Rounded.PlayArrow
                        },
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.size(6.dp))
                    Text(
                        text = stringResource(R.string.health_test_adhan),
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        }

        Text(
            text = stringResource(
                R.string.health_channel_names,
                NotificationChannels.PRAYER_SYSTEM_SOUND,
                NotificationChannels.PRAYER_SHORT_ADHAN,
                NotificationChannels.PRAYER_SILENT,
            ),
            style = MaterialTheme.typography.labelSmall,
            color = colors.textMuted,
        )
        TextButton(onClick = onOpenAudio) {
            Text(
                text = stringResource(R.string.settings_audio_preview),
                color = colors.gold,
                style = MaterialTheme.typography.labelMedium,
            )
        }
        Spacer(Modifier.height(8.dp))

        Column {
            Text(
                text = stringResource(R.string.health_limitations),
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted,
            )
        }
        @Suppress("UNUSED_EXPRESSION")
        Color.Unspecified
    }
}

@Composable
private fun PlaybackState.describe(): String = when (this) {
    is PlaybackState.Idle -> stringResource(R.string.playback_idle)
    is PlaybackState.Preparing -> stringResource(R.string.playback_preparing)
    is PlaybackState.Playing -> stringResource(R.string.playback_playing, label ?: "")
    is PlaybackState.Paused -> stringResource(R.string.playback_paused)
    is PlaybackState.Stopping -> stringResource(R.string.playback_stopping)
    is PlaybackState.Completed -> stringResource(R.string.playback_completed)
    is PlaybackState.Error -> stringResource(R.string.playback_error)
}
