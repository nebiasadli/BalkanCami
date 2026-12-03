package com.balkancami.app.presentation.audio

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.balkancami.app.R
import com.balkancami.app.core.common.DisplayFormatters
import com.balkancami.app.core.designsystem.BalkanCard
import com.balkancami.app.core.designsystem.GoldSwitch
import com.balkancami.app.core.designsystem.PillTag
import com.balkancami.app.core.designsystem.balkanColors
import com.balkancami.app.domain.model.PlaybackState
import com.balkancami.app.domain.model.PrayerSoundMode
import com.balkancami.app.presentation.common.BalkanSubScreen

/** Sound preview screen for the phone sound, the short adhan and the full adhan. */
@Composable
fun AudioSettingsScreen(
    onBack: () -> Unit,
    viewModel: AudioSettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = balkanColors
    val playback = state.playback

    // Leaving the screen always releases the preview player and its audio focus.
    DisposableEffect(Unit) {
        onDispose { viewModel.stop() }
    }

    BalkanSubScreen(
        title = stringResource(R.string.audio_title),
        subtitle = stringResource(R.string.audio_subtitle),
        onBack = onBack,
    ) {
        AudioOptionCard(
            title = stringResource(R.string.sound_system_default),
            description = stringResource(R.string.audio_system_body),
            icon = Icons.Rounded.VolumeUp,
            selected = false,
            playing = playback.isPlayingSystem(),
            playback = playback,
            durationMs = null,
            onPlay = viewModel::playSystem,
            onStop = viewModel::stop,
            onSelect = { viewModel.setDefaultSoundForAll(PrayerSoundMode.SYSTEM_NOTIFICATION) },
            selectLabel = stringResource(R.string.audio_use_as_notification),
        )

        AudioOptionCard(
            title = stringResource(R.string.sound_short_adhan),
            description = stringResource(R.string.audio_short_body),
            icon = Icons.Rounded.MusicNote,
            selected = false,
            playing = playback.isPlayingShort(),
            playback = playback,
            durationMs = state.shortDurationMs ?: 20_200L,
            onPlay = viewModel::playShort,
            onStop = viewModel::stop,
            onSelect = { viewModel.setDefaultSoundForAll(PrayerSoundMode.SHORT_ADHAN) },
            selectLabel = stringResource(R.string.audio_use_as_notification),
            available = state.shortAdhanAvailable,
        )

        AudioOptionCard(
            title = stringResource(R.string.preview_full_adhan_title),
            description = stringResource(R.string.audio_full_body),
            icon = Icons.Rounded.MusicNote,
            selected = false,
            playing = playback.isPlayingFull(),
            playback = playback,
            durationMs = state.fullDurationMs ?: 179_360L,
            onPlay = viewModel::playFull,
            onStop = viewModel::stop,
            onSelect = { viewModel.setDefaultSoundForAll(PrayerSoundMode.FULL_ADHAN) },
            selectLabel = stringResource(R.string.audio_use_as_notification),
            available = state.fullAdhanAvailable,
        )

        AudioOptionCard(
            title = stringResource(R.string.sound_silent),
            description = stringResource(R.string.audio_silent_body),
            icon = Icons.Rounded.VolumeOff,
            selected = false,
            playing = false,
            playback = PlaybackState.Idle,
            durationMs = null,
            onPlay = null,
            onStop = null,
            onSelect = { viewModel.setDefaultSoundForAll(PrayerSoundMode.SILENT) },
            selectLabel = stringResource(R.string.audio_use_as_notification),
        )

        BalkanCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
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

        Text(
            text = stringResource(R.string.audio_note_offline),
            style = MaterialTheme.typography.labelSmall,
            color = colors.textMuted,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}

@Composable
private fun AudioOptionCard(
    title: String,
    description: String,
    icon: ImageVector,
    selected: Boolean,
    playing: Boolean,
    playback: PlaybackState,
    durationMs: Long?,
    onPlay: (() -> Unit)?,
    onStop: (() -> Unit)?,
    onSelect: () -> Unit,
    selectLabel: String,
    available: Boolean = true,
) {
    val colors = balkanColors
    BalkanCard(modifier = Modifier.fillMaxWidth(), highlighted = playing) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceElevated),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.gold,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                )
            }
            if (!available) {
                PillTag(text = stringResource(R.string.audio_unavailable))
            } else if (onPlay != null && onStop != null) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button) { if (playing) onStop() else onPlay() },
                    contentAlignment = Alignment.Center,
                ) {
                    if (playback is PlaybackState.Preparing && playing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = colors.gold,
                        )
                    } else {
                        Icon(
                            imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(
                                if (playing) R.string.audio_stop else R.string.audio_play
                            ),
                            tint = colors.gold,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
            }
        }

        if (playing && playback is PlaybackState.Playing) {
            Spacer(Modifier.height(10.dp))
            val total = playback.durationMs.takeIf { it > 0 } ?: durationMs ?: 1L
            val fraction = (playback.positionMs.toFloat() / total.toFloat()).coerceIn(0f, 1f)
            LinearProgressIndicator(
                progress = { fraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = colors.gold,
                trackColor = colors.surfaceElevated,
            )
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = DisplayFormatters.durationMinutes(playback.positionMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSecondary,
                )
                Text(
                    text = "-" + DisplayFormatters.durationMinutes((total - playback.positionMs).coerceAtLeast(0)),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onSelect) {
                Text(text = selectLabel, color = colors.gold)
            }
            if (selected) {
                PillTag(text = stringResource(R.string.state_selected), emphasised = true)
            }
        }
    }
}

private fun PlaybackState.isPlayingSystem(): Boolean =
    this is PlaybackState.Playing && label?.let {
        it.contains("system", ignoreCase = true) || it.contains("telefon", ignoreCase = true)
    } == true

private fun PlaybackState.isPlayingShort(): Boolean =
    this is PlaybackState.Playing && label?.let {
        it.contains("kısa", ignoreCase = true) || it.contains("short", ignoreCase = true)
    } == true

private fun PlaybackState.isPlayingFull(): Boolean =
    this is PlaybackState.Playing && isFullAdhan
