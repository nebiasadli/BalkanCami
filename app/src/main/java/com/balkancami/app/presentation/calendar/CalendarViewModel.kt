package com.balkancami.app.presentation.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.balkancami.app.core.common.DisplayFormatters
import com.balkancami.app.core.common.PrayerError
import com.balkancami.app.core.time.BrusselsTimeProvider
import com.balkancami.app.domain.model.AppSettings
import com.balkancami.app.domain.model.CalendarCoverage
import com.balkancami.app.domain.model.PrayerTimes
import com.balkancami.app.domain.model.PrayerType
import com.balkancami.app.domain.model.TimeFormatPreference
import com.balkancami.app.domain.repository.PrayerRepository
import com.balkancami.app.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class CalendarMode { DAY, WEEK, MONTH, YEAR }

data class CalendarDayRow(
    val date: LocalDate,
    val hijriText: String,
    val fajr: String,
    val sunrise: String,
    val dhuhr: String,
    val asr: String,
    val maghrib: String,
    val isha: String,
    val hasData: Boolean,
    val isToday: Boolean,
    val isSelected: Boolean,
)

data class CalendarUiState(
    val mode: CalendarMode = CalendarMode.MONTH,
    val month: YearMonth = YearMonth.now(),
    val selectedDate: LocalDate = LocalDate.now(),
    val rows: List<CalendarDayRow> = emptyList(),
    val selectedDay: PrayerTimes? = null,
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val error: PrayerError? = null,
    val coverage: CalendarCoverage = CalendarCoverage(null, null, 0),
    val timeFormat: TimeFormatPreference = TimeFormatPreference.HOUR_24,
)

/**
 * Calendar state for the four views.
 *
 * A month is fetched only when it is genuinely missing from the offline database, so browsing a
 * year never triggers a request per month.
 */
@HiltViewModel
class CalendarViewModel @Inject constructor(
    private val repository: PrayerRepository,
    private val settingsRepository: SettingsRepository,
    private val timeProvider: BrusselsTimeProvider,
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: android.content.Context,
) : ViewModel() {

    private val mutableState = MutableStateFlow(
        CalendarUiState(
            month = YearMonth.from(timeProvider.today()),
            selectedDate = timeProvider.today(),
            timeFormat = TimeFormatPreference.HOUR_24,
        )
    )
    val state: StateFlow<CalendarUiState> = mutableState.asStateFlow()

    private var loadJob: Job? = null

    init {
        viewModelScope.launch {
            val settings = settingsRepository.currentSettings()
            mutableState.update { it.copy(timeFormat = settings.timeFormat) }
            load()
        }
        viewModelScope.launch {
            repository.observeCoverage().collect { coverage ->
                mutableState.update { it.copy(coverage = coverage) }
            }
        }
    }

    fun setMode(mode: CalendarMode) {
        mutableState.update { it.copy(mode = mode) }
        load()
    }

    fun selectDate(date: LocalDate) {
        mutableState.update {
            it.copy(
                selectedDate = date,
                month = YearMonth.from(date),
                mode = if (it.mode == CalendarMode.MONTH || it.mode == CalendarMode.YEAR) {
                    it.mode
                } else {
                    CalendarMode.DAY
                },
            )
        }
        load()
    }

    fun nextMonth() = shiftMonth(1)

    fun previousMonth() = shiftMonth(-1)

    fun nextYear() {
        mutableState.update { it.copy(month = it.month.plusYears(1)) }
        load()
    }

    fun previousYear() {
        mutableState.update { it.copy(month = it.month.minusYears(1)) }
        load()
    }

    fun goToToday() {
        val today = timeProvider.today()
        mutableState.update {
            it.copy(month = YearMonth.from(today), selectedDate = today)
        }
        load()
    }

    fun refresh() {
        viewModelScope.launch {
            mutableState.update { it.copy(refreshing = true, error = null) }
            val result = repository.refresh()
            mutableState.update {
                it.copy(refreshing = false, error = if (result.success) null else result.error)
            }
            load()
        }
    }

    private fun shiftMonth(delta: Long) {
        mutableState.update {
            val newMonth = it.month.plusMonths(delta)
            it.copy(
                month = newMonth,
                selectedDate = newMonth.atDay(
                    it.selectedDate.dayOfMonth.coerceAtMost(newMonth.lengthOfMonth())
                ),
            )
        }
        load()
    }

    private fun load() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val snapshot = mutableState.value
            mutableState.update { it.copy(loading = true) }
            val locale = com.balkancami.app.core.common.Localization
                .localizedContext(context).resources.configuration.locales[0]
                ?: Locale.getDefault()
            val use24 = snapshot.timeFormat == TimeFormatPreference.HOUR_24
            val range = visibleRange(snapshot)
            var days = repository.getRange(range.first, range.second)
            var error = snapshot.error

            if (days.isEmpty()) {
                val result = repository.refresh()
                if (result.success) {
                    days = repository.getRange(range.first, range.second)
                    error = null
                } else {
                    error = result.error
                }
            }

            val byDate = days.associateBy { it.date }
            val today = timeProvider.today()
            val rows = when (snapshot.mode) {
                CalendarMode.YEAR -> emptyList()
                else -> generateSequence(range.first) { date ->
                    if (date.isBefore(range.second)) date.plusDays(1) else null
                }.map { date ->
                    val day = byDate[date]
                    CalendarDayRow(
                        date = date,
                        hijriText = day?.hijriDate?.let { DisplayFormatters.hijri(it, locale) }
                            .orEmpty(),
                        fajr = time(day, PrayerType.FAJR, use24, locale),
                        sunrise = time(day, PrayerType.SUNRISE, use24, locale),
                        dhuhr = time(day, PrayerType.DHUHR, use24, locale),
                        asr = time(day, PrayerType.ASR, use24, locale),
                        maghrib = time(day, PrayerType.MAGHRIB, use24, locale),
                        isha = time(day, PrayerType.ISHA, use24, locale),
                        hasData = day != null,
                        isToday = date == today,
                        isSelected = date == snapshot.selectedDate,
                    )
                }.toList()
            }

            mutableState.update {
                it.copy(
                    rows = rows,
                    loading = false,
                    error = error,
                    selectedDay = byDate[snapshot.selectedDate],
                )
            }
        }
    }

    private fun visibleRange(state: CalendarUiState): Pair<LocalDate, LocalDate> =
        when (state.mode) {
            CalendarMode.DAY -> state.selectedDate to state.selectedDate
            CalendarMode.WEEK -> {
                val start = state.selectedDate.with(
                    TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)
                )
                start to start.plusDays(6)
            }

            CalendarMode.MONTH -> state.month.atDay(1) to state.month.atEndOfMonth()
            CalendarMode.YEAR -> LocalDate.of(state.month.year, 1, 1) to
                LocalDate.of(state.month.year, 12, 31)
        }

    private fun time(
        day: PrayerTimes?,
        type: PrayerType,
        use24: Boolean,
        locale: Locale,
    ): String = day?.localTimeOf(type)?.let { DisplayFormatters.time(it, use24, locale) } ?: "--:--"
}
