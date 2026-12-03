package com.balkancami.app.presentation.audio

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.balkancami.app.R
import com.balkancami.app.core.alarm.PrayerAlarmScheduler
import com.balkancami.app.core.audio.AdhanPlaybackService
import com.balkancami.app.core.audio.AdhanPlaybackStateHolder
import com.balkancami.app.core.audio.AdhanResources
import com.balkancami.app.core.common.Localization
import com.balkancami.app.domain.model.PlaybackState
import com.balkancami.app.domain.model.PrayerNotificationPreference
import com.balkancami.app.domain.model.PrayerSoundMode
import com.balkancami.app.domain.model.PrayerType
import com.balkancami.app.domain.repository.SettingsRepository
import com.balkancami.app.widget.PrayerWidgetUpdater
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AudioUiState(
    val playback: PlaybackState = PlaybackState.Idle,
    val shortAdhanAvailable: Boolean = true,
    val fullAdhanAvailable: Boolean = true,
    val shortDurationMs: Long? = null,
    val fullDurationMs: Long? = null,
    val systemSoundLabel: String = "",
    val preferences: Map<PrayerType, PrayerNotificationPreference> = emptyMap(),
    val masterEnabled: Boolean = false,
)

/**
 * Drives the sound preview screen.
 *
 * Previews go through the same foreground service as the real adhan, so only one player can ever
 * exist and starting a second preview stops the first one.
 */
@HiltViewModel
class AudioSettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val playbackStateHolder: AdhanPlaybackStateHolder,
    private val settingsRepository: SettingsRepository,
    private val scheduler: PrayerAlarmScheduler,
) : ViewModel() {

    private val mutableState = MutableStateFlow(AudioUiState())
    val state: StateFlow<AudioUiState> = mutableState.asStateFlow()

    init {
        viewModelScope.launch {
            val localized = Localization.localizedContext(context)
            mutableState.update {
                it.copy(
                    shortAdhanAvailable = AdhanResources.shortAdhanAvailable(context),
                    fullAdhanAvailable = AdhanResources.fullAdhanAvailable(context),
                    shortDurationMs = AdhanResources.durationMillis(context, R.raw.azan1),
                    fullDurationMs = AdhanResources.durationMillis(context, R.raw.azan2),
                    systemSoundLabel = localized.getString(R.string.sound_system_default_body),
                )
            }
        }
        viewModelScope.launch {
            playbackStateHolder.state.collect { playback ->
                mutableState.update { it.copy(playback = playback) }
            }
        }
        viewModelScope.launch {
            settingsRepository.notificationPreferences.collect { prefs ->
                mutableState.update {
                    it.copy(preferences = prefs.preferences, masterEnabled = prefs.masterEnabled)
                }
            }
        }
    }

    fun play(preview: String) {
        if (!playbackStateHolder.state.value.isPreviewOrPlaying()) {
            AdhanPlaybackService.startPreview(context, preview)
        }
    }

    fun playSystem() = play(AdhanPlaybackService.PREVIEW_SYSTEM)

    fun playShort() = play(AdhanPlaybackService.PREVIEW_SHORT)

    fun playFull() = play(AdhanPlaybackService.PREVIEW_FULL)

    fun stop() {
        AdhanPlaybackService.stop(context)
    }

    /**
     * Applies the chosen exclusive sound mode to every daily entry.
     *
     * The full adhan is only ever written to the five fard prayers, so sunrise keeps the sound it
     * already had instead of receiving an impossible mode.
     */
    fun setDefaultSoundForAll(mode: PrayerSoundMode) {
        viewModelScope.launch {
            PrayerType.entries.forEach { type ->
                if (!mode.isAllowedFor(type)) return@forEach
                settingsRepository.updatePrayerPreference(type) {
                    it.copy(soundMode = mode)
                }
            }
            applyChanges()
        }
    }

    fun setMasterEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setMasterEnabled(enabled)
            applyChanges()
        }
    }

    private suspend fun applyChanges() {
        runCatching { scheduler.rescheduleWindow() }
        runCatching { PrayerWidgetUpdater.updateAll(context) }
    }

    private fun PlaybackState.isPreviewOrPlaying(): Boolean =
        this is PlaybackState.Playing || this is PlaybackState.Preparing
}
