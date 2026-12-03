package com.balkancami.app.presentation.notifications

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.balkancami.app.core.alarm.PrayerAlarmScheduler
import com.balkancami.app.core.audio.AdhanPlaybackService
import com.balkancami.app.core.audio.AdhanPlaybackStateHolder
import com.balkancami.app.core.common.SystemSnapshot
import com.balkancami.app.core.common.SystemStateProvider
import com.balkancami.app.core.notifications.PermissionStatus
import com.balkancami.app.core.notifications.PrayerNotificationEngine
import com.balkancami.app.core.push.NotificationTopics
import com.balkancami.app.domain.model.AppSettings
import com.balkancami.app.domain.model.BulkNotificationSettings
import com.balkancami.app.domain.model.MosqueNotificationSettings
import com.balkancami.app.domain.model.NotificationSoundType
import com.balkancami.app.domain.model.PlaybackState
import com.balkancami.app.domain.model.PrayerNotificationPreference
import com.balkancami.app.domain.model.PrayerSoundMode
import com.balkancami.app.domain.model.PrayerType
import com.balkancami.app.domain.model.PreviewAudio
import com.balkancami.app.domain.model.ReminderOptions
import com.balkancami.app.domain.repository.SettingsRepository
import com.balkancami.app.widget.PrayerWidgetUpdater
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class NotificationSettingsUiState(
    val masterEnabled: Boolean = false,
    val preferences: Map<PrayerType, PrayerNotificationPreference> = emptyMap(),
    val bulk: BulkNotificationSettings = BulkNotificationSettings(),
    val mosque: MosqueNotificationSettings = MosqueNotificationSettings(),
    val expanded: Set<PrayerType> = emptySet(),
    val settings: AppSettings = AppSettings.DEFAULT,
    val system: SystemSnapshot = SystemSnapshot(false, false, false, false, false),
    val playback: PlaybackState = PlaybackState.Idle,
    val preparing: Boolean = false,
    /** The preview currently owned by this screen, if any. */
    val activePreview: PreviewAudio? = null,
) {
    fun preference(type: PrayerType): PrayerNotificationPreference =
        preferences[type] ?: PrayerNotificationPreference.default(type)

    fun isPreviewing(preview: PreviewAudio): Boolean =
        activePreview == preview && (playback is PlaybackState.Playing || playback is PlaybackState.Preparing)
}

/**
 * Owns every notification preference write. Each change is persisted and immediately re-applied to
 * the real AlarmManager schedule, so a switch never stays cosmetic.
 */
@HiltViewModel
class NotificationSettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val scheduler: PrayerAlarmScheduler,
    private val engine: PrayerNotificationEngine,
    private val systemState: SystemStateProvider,
    private val playbackStateHolder: AdhanPlaybackStateHolder,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val refreshTick = MutableStateFlow(0L)
    private val expanded = MutableStateFlow<Set<PrayerType>>(emptySet())
    private val activePreview = MutableStateFlow<PreviewAudio?>(null)

    private val expandedAndBulk = combine(
        refreshTick,
        expanded,
        settingsRepository.bulkNotification,
    ) { _, expandedSet, bulk -> expandedSet to bulk }

    private val playbackAndPreview = combine(
        playbackStateHolder.state,
        activePreview,
    ) { playback, preview -> playback to preview }

    val state: StateFlow<NotificationSettingsUiState> = combine(
        settingsRepository.notificationPreferences,
        settingsRepository.settings,
        playbackAndPreview,
        expandedAndBulk,
        settingsRepository.mosqueNotifications,
    ) { prefs, settings, playbackPair, extras, mosque ->
        NotificationSettingsUiState(
            masterEnabled = prefs.masterEnabled,
            preferences = prefs.preferences,
            bulk = extras.second,
            mosque = mosque,
            expanded = extras.first,
            settings = settings,
            system = systemState.snapshot(),
            playback = playbackPair.first,
            preparing = playbackPair.first is PlaybackState.Preparing,
            activePreview = playbackPair.second,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = NotificationSettingsUiState(),
    )

    init {
        // A finished / stopped preview must not leave a stale "stop" icon behind.
        viewModelScope.launch {
            playbackStateHolder.state.collect { playback ->
                if (playback is PlaybackState.Idle ||
                    playback is PlaybackState.Completed ||
                    playback is PlaybackState.Error
                ) {
                    activePreview.value = null
                }
            }
        }
    }

    fun onResume() {
        refreshTick.value = refreshTick.value + 1
    }

    fun toggleExpanded(type: PrayerType) {
        expanded.value = if (type in expanded.value) {
            expanded.value - type
        } else {
            expanded.value + type
        }
    }

    fun setMasterEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setMasterEnabled(enabled)
            applyChanges()
        }
    }

    fun setNotificationEnabled(type: PrayerType, enabled: Boolean) =
        update(type) { it.copy(notificationEnabled = enabled) }

    /** Selecting a mode is the only way to change the sound; no second switch exists. */
    fun setSound(type: PrayerType, mode: PrayerSoundMode) {
        if (!mode.isAllowedFor(type)) return
        update(type) { it.copy(soundMode = mode) }
    }

    fun setVibration(type: PrayerType, enabled: Boolean) =
        update(type) { it.copy(vibrationEnabled = enabled) }

    fun setPreReminderEnabled(type: PrayerType, enabled: Boolean) =
        update(type) { it.copy(preReminderEnabled = enabled) }

    fun setPreReminderMinutes(type: PrayerType, minutes: Int) {
        val safe = minutes.coerceIn(ReminderOptions.MIN_MINUTES, ReminderOptions.MAX_MINUTES)
        update(type) { it.copy(preReminderMinutes = safe) }
    }

    fun setPreReminderSound(type: PrayerType, sound: NotificationSoundType) =
        update(type) { it.copy(preReminderSoundType = sound) }

    fun setBulkEnabled(enabled: Boolean) = updateBulk { it.copy(notificationEnabled = enabled) }

    fun setBulkSound(mode: PrayerSoundMode) = updateBulk { it.copy(soundMode = mode) }

    fun setBulkVibration(enabled: Boolean) = updateBulk { it.copy(vibrationEnabled = enabled) }

    fun setBulkPreReminder(enabled: Boolean) = updateBulk {
        it.copy(preReminderEnabled = enabled)
    }

    fun setBulkPreMinutes(minutes: Int) = updateBulk {
        it.copy(
            preReminderMinutes = minutes.coerceIn(
                ReminderOptions.MIN_MINUTES,
                ReminderOptions.MAX_MINUTES,
            )
        )
    }

    fun setMosquePosts(enabled: Boolean) = updateMosque { it.copy(postsEnabled = enabled) }

    fun setMosqueLive(enabled: Boolean) = updateMosque { it.copy(liveEnabled = enabled) }

    fun setMosqueSound(enabled: Boolean) = updateMosque { it.copy(soundEnabled = enabled) }

    fun setMosqueVibration(enabled: Boolean) = updateMosque { it.copy(vibrationEnabled = enabled) }

    fun disableAllMosqueNotifications() = updateMosque {
        it.copy(postsEnabled = false, liveEnabled = false)
    }

    /** Opens the system notification settings for this app. */
    fun openSystemNotificationSettings() {
        runCatching { context.startActivity(PermissionStatus.appNotificationSettingsIntent(context)) }
    }

    /** Opens the exact alarm settings page (Android 12+). */
    fun openExactAlarmSettings() {
        PermissionStatus.exactAlarmSettingsIntent(context)?.let { intent ->
            runCatching { context.startActivity(intent) }
        }
    }

    private fun updateMosque(transform: (MosqueNotificationSettings) -> MosqueNotificationSettings) {
        viewModelScope.launch {
            settingsRepository.updateMosqueNotifications(transform)
            runCatching {
                NotificationTopics.sync(settingsRepository.currentMosqueNotifications())
            }
            refreshTick.value = refreshTick.value + 1
        }
    }

    private fun updateBulk(transform: (BulkNotificationSettings) -> BulkNotificationSettings) {
        viewModelScope.launch {
            settingsRepository.updateBulkNotification(transform)
            refreshTick.value = refreshTick.value + 1
        }
    }

    /** Copies the persisted bulk template to every prayer and re-plans the real alarms. */
    fun applyBulkToAll() {
        viewModelScope.launch {
            settingsRepository.applyBulkToAllPrayers()
            applyChanges()
        }
    }

    fun sendTestNotification() {
        viewModelScope.launch {
            engine.showTest(settingsRepository.currentSettings())
        }
    }

    /**
     * Plays one preview through the same single player used by the real adhan.
     *
     * Starting a second preview replaces the first one; this method never writes a preference,
     * never schedules an alarm and never posts a prayer notification.
     */
    fun previewSound(mode: PrayerSoundMode) {
        val preview = PreviewAudio.of(mode) ?: return
        activePreview.value = preview
        AdhanPlaybackService.startPreview(
            context,
            when (preview) {
                PreviewAudio.SYSTEM_DEFAULT -> AdhanPlaybackService.PREVIEW_SYSTEM
                PreviewAudio.SHORT_ADHAN -> AdhanPlaybackService.PREVIEW_SHORT
                PreviewAudio.FULL_ADHAN -> AdhanPlaybackService.PREVIEW_FULL
            },
        )
    }

    fun stopPreview() {
        activePreview.value = null
        AdhanPlaybackService.stop(context)
    }

    private fun update(
        type: PrayerType,
        transform: (PrayerNotificationPreference) -> PrayerNotificationPreference,
    ) {
        viewModelScope.launch {
            settingsRepository.updatePrayerPreference(type, transform)
            applyChanges()
        }
    }

    private fun applyChanges() {
        viewModelScope.launch {
            runCatching { scheduler.rescheduleWindow() }
            runCatching { PrayerWidgetUpdater.updateAll(context) }
            refreshTick.value = refreshTick.value + 1
        }
    }
}
