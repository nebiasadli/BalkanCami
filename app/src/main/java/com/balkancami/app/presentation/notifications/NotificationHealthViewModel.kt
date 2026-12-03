package com.balkancami.app.presentation.notifications

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.balkancami.app.R
import com.balkancami.app.core.alarm.PrayerAlarmScheduler
import com.balkancami.app.core.audio.AdhanPlaybackService
import com.balkancami.app.core.audio.AdhanPlaybackStateHolder
import com.balkancami.app.core.audio.AdhanResources
import com.balkancami.app.core.common.DisplayFormatters
import com.balkancami.app.core.common.Localization
import com.balkancami.app.core.common.SystemSnapshot
import com.balkancami.app.core.common.SystemStateProvider
import com.balkancami.app.core.database.NotificationHistoryDao
import com.balkancami.app.core.diagnostics.DiagnosticsStore
import com.balkancami.app.core.notifications.NotificationChannels
import com.balkancami.app.core.notifications.PrayerNotificationEngine
import com.balkancami.app.core.notifications.PrayerText
import com.balkancami.app.core.time.BrusselsTimeProvider
import com.balkancami.app.core.time.NextPrayerResolver
import com.balkancami.app.domain.model.PlaybackState
import com.balkancami.app.domain.model.PrayerType
import com.balkancami.app.domain.repository.PrayerRepository
import com.balkancami.app.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import java.time.ZoneId
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HealthUiState(
    val loading: Boolean = true,
    val system: SystemSnapshot = SystemSnapshot(false, false, false, false, false),
    val masterEnabled: Boolean = false,
    val nextPrayer: String = "",
    val nextScheduled: String = "",
    val pendingAlarms: Int = 0,
    val soundSummary: String = "",
    val fullAdhanSummary: String = "",
    val lastAlarm: String = "",
    val lastPlayback: String = "",
    val lastSync: String = "",
    val coverage: String = "",
    val shortAdhanAvailable: Boolean = false,
    val fullAdhanAvailable: Boolean = false,
    val disabledChannels: List<String> = emptyList(),
    val playback: PlaybackState = PlaybackState.Idle,
)

/**
 * Diagnostics built exclusively from real system state. A scheduled alarm is reported as
 * "scheduled", never as delivered, because Android gives no delivery guarantee.
 */
@HiltViewModel
class NotificationHealthViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: PrayerRepository,
    private val settingsRepository: SettingsRepository,
    private val scheduler: PrayerAlarmScheduler,
    private val historyDao: NotificationHistoryDao,
    private val diagnosticsStore: DiagnosticsStore,
    private val systemState: SystemStateProvider,
    private val timeProvider: BrusselsTimeProvider,
    private val resolver: NextPrayerResolver,
    private val engine: PrayerNotificationEngine,
    private val playbackStateHolder: AdhanPlaybackStateHolder,
) : ViewModel() {

    private val mutableState = MutableStateFlow(HealthUiState())
    val state: StateFlow<HealthUiState> = mutableState.asStateFlow()

    init {
        viewModelScope.launch {
            playbackStateHolder.state.collect { playback ->
                mutableState.update { it.copy(playback = playback) }
            }
        }
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            val localized = Localization.localizedContext(context)
            val locale = localized.resources.configuration.locales[0] ?: Locale.getDefault()
            val zone = ZoneId.of("Europe/Brussels")
            val prefs = settingsRepository.currentNotificationPreferences()
            val settings = settingsRepository.currentSettings()
            val use24 = settings.timeFormat == com.balkancami.app.domain.model.TimeFormatPreference.HOUR_24

            val today = repository.getDay(timeProvider.today())
            val tomorrow = repository.getDay(timeProvider.today().plusDays(1))
            val next = resolver.resolve(timeProvider.instant(), today, tomorrow)
            val nextSchedule = scheduler.nextSchedule()
            val history = runCatching { historyDao.latest() }.getOrNull()
            val diagnostics = diagnosticsStore.current()
            val coverage = repository.coverage()
            val disabledChannels = NotificationChannels.prayerChannelIds().filterNot {
                NotificationChannels.isEnabled(context, it)
            }

            val enabledPrayers = PrayerType.ordered.map { prefs.forPrayer(it) }.filter {
                it.notificationEnabled
            }
            val soundSummary = enabledPrayers
                .groupBy { localized.getString(soundLabel(it.effectiveSoundMode)) }
                .entries
                .joinToString(", ") { (sound, list) -> "${list.size}× $sound" }
                .ifEmpty { localized.getString(R.string.health_no_prayers_enabled) }
            val fullAdhanTypes = enabledPrayers.filter { it.effectiveFullAdhan }
                .map { PrayerText.name(localized, it.prayerType) }
            val fullAdhanSummary = if (fullAdhanTypes.isEmpty()) {
                localized.getString(R.string.health_full_adhan_off)
            } else {
                fullAdhanTypes.joinToString(", ")
            }

            mutableState.update {
                it.copy(
                    loading = false,
                    system = systemState.snapshot(),
                    masterEnabled = prefs.masterEnabled,
                    nextPrayer = next?.let { nextPrayer ->
                        val name = PrayerText.name(localized, nextPrayer.type)
                        "$name · " + DisplayFormatters.time(
                            nextPrayer.instant,
                            zone,
                            use24,
                            locale,
                        ) + " · " + DisplayFormatters.countdown(nextPrayer.remainingSeconds)
                    } ?: localized.getString(R.string.health_unknown),
                    nextScheduled = nextSchedule?.let { schedule ->
                        val type = PrayerType.fromNameOrNull(schedule.prayerType)
                        val name = type?.let { PrayerText.name(localized, it) }.orEmpty()
                        "$name · " + DisplayFormatters.time(
                            Instant.ofEpochMilli(schedule.triggerAtEpochMillis),
                            zone,
                            use24,
                            locale,
                        ) + if (schedule.exact) {
                            " · " + localized.getString(R.string.health_exact)
                        } else {
                            " · " + localized.getString(R.string.health_inexact)
                        }
                    } ?: localized.getString(R.string.health_none_scheduled),
                    pendingAlarms = runCatching {
                        scheduler.nextSchedule()?.let { 1 } ?: 0
                    }.getOrDefault(0),
                    soundSummary = soundSummary,
                    fullAdhanSummary = fullAdhanSummary,
                    lastAlarm = diagnostics.lastAlarmLabel?.let { label ->
                        label + " · " + diagnostics.lastAlarmAtEpochMillis?.let {
                            DisplayFormatters.time(
                                Instant.ofEpochMilli(it),
                                zone,
                                use24,
                                locale,
                            )
                        }.orEmpty()
                    } ?: localized.getString(R.string.health_never),
                    lastPlayback = diagnostics.lastPlaybackState ?: localized.getString(R.string.health_never),
                    lastSync = runCatching { repository.syncMetadata() }.getOrNull()
                        ?.lastSyncAtEpochMillis?.let {
                            DisplayFormatters.time(
                                Instant.ofEpochMilli(it),
                                zone,
                                use24,
                                locale,
                            )
                        } ?: localized.getString(R.string.health_never),
                    coverage = localized.getString(
                        R.string.health_coverage_value,
                        coverage.from?.toString() ?: "-",
                        coverage.to?.toString() ?: "-",
                        coverage.days,
                    ),
                    shortAdhanAvailable = AdhanResources.shortAdhanAvailable(context),
                    fullAdhanAvailable = AdhanResources.fullAdhanAvailable(context),
                    disabledChannels = disabledChannels,
                )
            }

            // Keep the history record visible for the health screen even if unused elsewhere.
            if (history != null) {
                mutableState.update { current ->
                    if (current.lastAlarm == localized.getString(R.string.health_never)) {
                        current.copy(
                            lastAlarm = "${history.prayerType} · ${history.outcome}",
                        )
                    } else {
                        current
                    }
                }
            }
        }
    }

    fun sendTestNotification() {
        viewModelScope.launch {
            engine.showTest(settingsRepository.currentSettings())
            refresh()
        }
    }

    fun playAdhanTest() {
        AdhanPlaybackService.startPreview(context, AdhanPlaybackService.PREVIEW_FULL)
    }

    fun stopPlayback() {
        AdhanPlaybackService.stop(context)
    }

    fun rescheduleNow() {
        viewModelScope.launch {
            runCatching { scheduler.rescheduleWindow() }
            refresh()
        }
    }

    private fun soundLabel(
        mode: com.balkancami.app.domain.model.PrayerSoundMode,
    ): Int = when (mode) {
        com.balkancami.app.domain.model.PrayerSoundMode.SYSTEM_NOTIFICATION ->
            R.string.sound_system_default
        com.balkancami.app.domain.model.PrayerSoundMode.SHORT_ADHAN ->
            R.string.sound_short_adhan
        com.balkancami.app.domain.model.PrayerSoundMode.FULL_ADHAN ->
            R.string.sound_full_adhan
        com.balkancami.app.domain.model.PrayerSoundMode.SILENT -> R.string.sound_silent
    }
}
