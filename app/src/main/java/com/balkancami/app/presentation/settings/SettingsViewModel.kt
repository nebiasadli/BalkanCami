package com.balkancami.app.presentation.settings

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.balkancami.app.BuildConfig
import com.balkancami.app.core.alarm.PrayerAlarmScheduler
import com.balkancami.app.core.common.PrayerError
import com.balkancami.app.core.common.SystemSnapshot
import com.balkancami.app.core.common.SystemStateProvider
import com.balkancami.app.core.database.SyncMetadataEntity
import com.balkancami.app.core.time.BrusselsTimeProvider
import com.balkancami.app.domain.model.AppLanguage
import com.balkancami.app.domain.model.AppSettings
import com.balkancami.app.domain.model.CalendarCoverage
import com.balkancami.app.domain.model.ThemeMode
import com.balkancami.app.domain.model.TimeFormatPreference
import com.balkancami.app.domain.repository.PrayerRepository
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

data class SettingsUiState(
    val settings: AppSettings = AppSettings.DEFAULT,
    val masterEnabled: Boolean = false,
    val syncMetadata: SyncMetadataEntity? = null,
    val coverage: CalendarCoverage = CalendarCoverage(null, null, 0),
    val methodLabel: String? = null,
    val licenseLabel: String? = null,
    val system: SystemSnapshot = SystemSnapshot(false, false, false, false, false),
    val refreshing: Boolean = false,
    val lastRefreshError: PrayerError? = null,
    val versionName: String = BuildConfig.VERSION_NAME,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: PrayerRepository,
    private val settingsRepository: SettingsRepository,
    private val scheduler: PrayerAlarmScheduler,
    private val systemState: SystemStateProvider,
    private val timeProvider: BrusselsTimeProvider,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val refreshTick = MutableStateFlow(0L)
    private val refreshing = MutableStateFlow(false)
    private val lastError = MutableStateFlow<PrayerError?>(null)

    val state: StateFlow<SettingsUiState> = combine(
        settingsRepository.settings,
        settingsRepository.notificationPreferences,
        repository.observeSyncMetadata(),
        repository.observeCoverage(),
        combine(refreshTick, refreshing, lastError) { _, isRefreshing, error -> isRefreshing to error },
    ) { settings, prefs, metadata, coverage, refresh ->
        SettingsUiState(
            settings = settings,
            masterEnabled = prefs.masterEnabled,
            syncMetadata = metadata,
            coverage = coverage,
            methodLabel = metadata?.methodLabel,
            licenseLabel = metadata?.licenseLabel,
            system = systemState.snapshot(),
            refreshing = refresh.first,
            lastRefreshError = refresh.second,
            versionName = BuildConfig.VERSION_NAME,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(),
    )

    fun onResume() {
        refreshTick.value = refreshTick.value + 1
    }

    fun setTheme(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            settingsRepository.setLanguage(language)
            val locales = language.tag?.let { LocaleListCompat.forLanguageTags(it) }
                ?: LocaleListCompat.getEmptyLocaleList()
            AppCompatDelegate.setApplicationLocales(locales)
            runCatching { PrayerWidgetUpdater.updateAll(context) }
        }
    }

    fun setTimeFormat(format: TimeFormatPreference) {
        viewModelScope.launch {
            settingsRepository.setTimeFormat(format)
            runCatching { PrayerWidgetUpdater.updateAll(context) }
        }
    }

    fun setAnimationsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setAnimationsEnabled(enabled) }
    }

    fun setMasterEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setMasterEnabled(enabled)
            if (!enabled) {
                runCatching { scheduler.cancelAll() }
            } else {
                runCatching { scheduler.rescheduleWindow() }
            }
            runCatching { PrayerWidgetUpdater.updateAll(context) }
            refreshTick.value = refreshTick.value + 1
        }
    }

    fun refreshCalendar() {
        if (refreshing.value) return
        viewModelScope.launch {
            refreshing.value = true
            lastError.value = null
            val result = repository.ensureCalendar(force = true)
            lastError.value = result.error
            if (result.success) {
                runCatching { scheduler.rescheduleWindow() }
                runCatching { PrayerWidgetUpdater.updateAll(context) }
            }
            refreshing.value = false
            refreshTick.value = refreshTick.value + 1
        }
    }

    fun pruneOldDays() {
        viewModelScope.launch {
            repository.prune(timeProvider.today().minusDays(45))
            refreshTick.value = refreshTick.value + 1
        }
    }
}
