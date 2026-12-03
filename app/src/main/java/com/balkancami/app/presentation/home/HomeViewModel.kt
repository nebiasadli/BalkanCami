package com.balkancami.app.presentation.home

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.balkancami.app.core.alarm.PrayerAlarmScheduler
import com.balkancami.app.core.common.DisplayFormatters
import com.balkancami.app.core.common.PrayerError
import com.balkancami.app.core.common.SystemStateProvider
import com.balkancami.app.core.database.SyncMetadataEntity
import com.balkancami.app.core.notifications.PrayerNotificationEngine
import com.balkancami.app.core.time.BrusselsTimeProvider
import com.balkancami.app.core.time.NextPrayerResolver
import com.balkancami.app.domain.model.AppSettings
import com.balkancami.app.domain.model.GlobalNotificationPreference
import com.balkancami.app.domain.model.MosqueNotification
import com.balkancami.app.domain.model.PrayerTimes
import com.balkancami.app.domain.model.PrayerType
import com.balkancami.app.domain.repository.MosqueNotificationRepository
import com.balkancami.app.domain.repository.PrayerRepository
import com.balkancami.app.domain.repository.SettingsRepository
import com.balkancami.app.widget.PrayerWidgetUpdater
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import java.time.LocalDate
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Home screen state.
 *
 * The countdown is derived from the real clock on every tick (never decremented), and the day is
 * re-read from the database as soon as the Brussels date changes, so midnight rollover and the
 * Isha to next-Fajr transition happen without any user action.
 */
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: PrayerRepository,
    private val settingsRepository: SettingsRepository,
    private val mosqueRepository: MosqueNotificationRepository,
    private val alarmScheduler: PrayerAlarmScheduler,
    private val notificationEngine: PrayerNotificationEngine,
    private val timeProvider: BrusselsTimeProvider,
    private val resolver: NextPrayerResolver,
    private val systemState: SystemStateProvider,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val refreshTick = MutableStateFlow(0L)
    private val syncing = MutableStateFlow(false)
    private val syncError = MutableStateFlow<PrayerError?>(null)

    private val ticker = flow {
        while (true) {
            emit(timeProvider.instant())
            delay(TICK_MILLIS)
        }
    }.flowOn(Dispatchers.Default)

    private val dayFlow = ticker
        .map { timeProvider.dateOf(it) }
        .distinctUntilChanged()
        .flatMapLatest { date: LocalDate ->
            combine(
                repository.observeDay(date),
                repository.observeDay(date.plusDays(1)),
            ) { today, tomorrow -> DaySnapshot(date, today, tomorrow) }
        }

    private val flagsFlow = combine(syncing, syncError) { isSyncing, error ->
        UiFlags(isSyncing, error)
    }

    private val mosqueFlow = combine(
        settingsRepository.mosqueNotifications,
        mosqueRepository.observeLatest(MosqueNotificationRepository.HOME_LIMIT),
        mosqueRepository.observeUnreadCount(),
    ) { settings, items, unread ->
        MosqueSnapshot(settings.anyEnabled, items, unread)
    }

    private val prefsFlow = combine(
        settingsRepository.notificationPreferences,
        repository.observeSyncMetadata(),
        refreshTick,
        flagsFlow,
        mosqueFlow,
    ) { prefs, meta, _, flags, mosque -> PrefsSnapshot(prefs, meta, flags, mosque) }

    val uiState: StateFlow<HomeUiState> = combine(
        ticker,
        dayFlow,
        settingsRepository.settings,
        prefsFlow,
    ) { now, days, settings, snapshot ->
        buildState(now, days, settings, snapshot)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(),
    )

    init {
        // Only fetch when the local calendar is genuinely missing; local data is shown instantly.
        viewModelScope.launch {
            val today = timeProvider.today()
            if (repository.getDay(today) == null) {
                syncing.value = true
                val result = repository.ensureCalendar()
                syncError.value = result.error
                syncing.value = false
            }
            runCatching { alarmScheduler.rescheduleWindow() }
            runCatching { mosqueRepository.refreshFromServer() }
        }
    }

    fun onResume() {
        refreshTick.value = refreshTick.value + 1
        refreshMosqueNotifications()
    }

    /** Merges the Cloudflare history; the Room cache is shown immediately meanwhile. */
    fun refreshMosqueNotifications() {
        viewModelScope.launch {
            runCatching { mosqueRepository.refreshFromServer() }
        }
    }

    fun markMosqueNotificationRead(eventId: String) {
        viewModelScope.launch { runCatching { mosqueRepository.markRead(eventId) } }
    }

    fun togglePrayerNotification(type: PrayerType) {
        viewModelScope.launch {
            settingsRepository.updatePrayerPreference(type) {
                it.copy(notificationEnabled = !it.notificationEnabled)
            }
            applyScheduleChanges()
        }
    }

    fun enableNotifications() {
        viewModelScope.launch {
            settingsRepository.setMasterEnabled(true)
            settingsRepository.setOnboarded(true)
            applyScheduleChanges()
            refreshTick.value = refreshTick.value + 1
        }
    }

    fun dismissOnboarding() {
        viewModelScope.launch { settingsRepository.setOnboarded(true) }
    }

    fun refreshCalendar() {
        if (syncing.value) return
        viewModelScope.launch {
            syncing.value = true
            syncError.value = null
            val result = repository.ensureCalendar(force = true)
            syncError.value = result.error
            if (result.success) {
                runCatching { alarmScheduler.rescheduleWindow() }
                runCatching { PrayerWidgetUpdater.updateAll(context) }
            }
            syncing.value = false
            refreshTick.value = refreshTick.value + 1
        }
    }

    fun sendTestNotification() {
        viewModelScope.launch {
            val settings = settingsRepository.currentSettings()
            notificationEngine.showTest(settings)
        }
    }

    private suspend fun applyScheduleChanges() {
        runCatching { alarmScheduler.rescheduleWindow() }
        runCatching { PrayerWidgetUpdater.updateAll(context) }
    }

    private fun buildState(
        now: Instant,
        days: DaySnapshot,
        settings: AppSettings,
        snapshot: PrefsSnapshot,
    ): HomeUiState {
        val locale = com.balkancami.app.core.common.Localization
            .localizedContext(context).resources.configuration.locales[0]
            ?: Locale.getDefault()
        val zone = timeProvider.zone
        val use24 = settings.timeFormat == com.balkancami.app.domain.model.TimeFormatPreference.HOUR_24
        val today = days.today
        val next = resolver.resolve(now, today, days.tomorrow)
        val system = systemState.snapshot()

        val rows = PrayerType.ordered.map { type ->
            val timeText = today?.localTimeOf(type)?.let {
                DisplayFormatters.time(it, use24, locale)
            } ?: "--:--"
            val imsakText = if (type == PrayerType.FAJR) {
                today?.imsak?.let {
                    DisplayFormatters.time(it, zone, use24, locale)
                }
            } else {
                null
            }
            PrayerRowUi(
                type = type,
                timeText = timeText,
                imsakText = imsakText,
                preference = snapshot.preferences.forPrayer(type),
                isNext = next?.type == type,
            )
        }

        return HomeUiState(
            loading = false,
            settings = settings,
            preferences = snapshot.preferences,
            today = today,
            nextPrayer = next,
            rows = rows,
            progress = next?.let { resolver.progress(now, it) } ?: 0f,
            clockText = DisplayFormatters.time(now, zone, use24, locale),
            dateText = DisplayFormatters.fullDate(timeProvider.dateOf(now), locale),
            hijriText = today?.hijriDate?.let { DisplayFormatters.hijri(it, locale) }.orEmpty(),
            coverage = snapshot.metadata?.let { meta ->
                com.balkancami.app.domain.model.CalendarCoverage(
                    from = meta.coveredFromIso?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
                    to = meta.coveredToIso?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
                    days = 0,
                )
            },
            lastSyncAtMillis = snapshot.metadata?.lastSyncAtEpochMillis,
            syncing = snapshot.flags.syncing,
            syncError = snapshot.flags.error,
            notificationsGranted = system.notificationsGranted,
            postNotificationPermissionGranted = system.postNotificationPermission,
            exactAlarmsAllowed = system.exactAlarmsAllowed,
            isOnline = system.isOnline,
            showOnboarding = !settings.onboarded,
            mosqueNotificationsEnabled = snapshot.mosque.enabled,
            mosqueNotifications = snapshot.mosque.items,
            mosqueUnreadCount = snapshot.mosque.unread,
        )
    }

    private data class DaySnapshot(
        val date: LocalDate,
        val today: PrayerTimes?,
        val tomorrow: PrayerTimes?,
    )

    private data class PrefsSnapshot(
        val preferences: GlobalNotificationPreference,
        val metadata: SyncMetadataEntity?,
        val flags: UiFlags,
        val mosque: MosqueSnapshot,
    )

    private data class MosqueSnapshot(
        val enabled: Boolean,
        val items: List<MosqueNotification>,
        val unread: Int,
    )

    private data class UiFlags(
        val syncing: Boolean,
        val error: PrayerError?,
    )

    private companion object {
        const val TICK_MILLIS = 1_000L
    }
}
