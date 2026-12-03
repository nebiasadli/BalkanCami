package com.balkancami.app.widget

import android.content.Context
import com.balkancami.app.R
import com.balkancami.app.core.common.DisplayFormatters
import com.balkancami.app.core.common.Localization
import com.balkancami.app.core.notifications.PrayerText
import com.balkancami.app.core.time.BrusselsTimeProvider
import com.balkancami.app.core.time.NextPrayerResolver
import com.balkancami.app.domain.model.MosqueInfo
import com.balkancami.app.domain.model.PrayerType
import com.balkancami.app.domain.model.TimeFormatPreference
import com.balkancami.app.domain.repository.PrayerRepository
import com.balkancami.app.domain.repository.SettingsRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.util.Locale

/** Snapshot rendered by the home screen widgets. Read from Room, so widgets work offline. */
data class PrayerWidgetData(
    val mosqueName: String,
    val city: String,
    val dateText: String,
    val hijriText: String,
    val nextType: PrayerType?,
    val nextName: String,
    val nextTime: String,
    val remaining: String,
    val clock: String,
    val prayers: List<WidgetPrayer>,
    val hasData: Boolean,
    val emptyText: String,
) {
    data class WidgetPrayer(
        val type: PrayerType,
        val label: String,
        val time: String,
        val isNext: Boolean,
    )
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface WidgetEntryPoint {
    fun prayerRepository(): PrayerRepository
    fun settingsRepository(): SettingsRepository
    fun timeProvider(): BrusselsTimeProvider
    fun nextPrayerResolver(): NextPrayerResolver
}

object WidgetDataLoader {

    suspend fun load(context: Context): PrayerWidgetData {
        val entry = EntryPointAccessors.fromApplication(
            context.applicationContext,
            WidgetEntryPoint::class.java,
        )
        val repository = entry.prayerRepository()
        val settingsRepository = entry.settingsRepository()
        val timeProvider = entry.timeProvider()
        val resolver = entry.nextPrayerResolver()

        val localized = Localization.localizedContext(context)
        val settings = settingsRepository.currentSettings()
        val use24 = settings.timeFormat == TimeFormatPreference.HOUR_24
        val locale = localized.resources.configuration.locales[0] ?: Locale.getDefault()
        val now = timeProvider.instant()
        val today = timeProvider.today()
        val todayTimes = repository.getDay(today)
        val tomorrowTimes = repository.getDay(today.plusDays(1))
        val next = resolver.resolve(now, todayTimes, tomorrowTimes)

        val prayers = PrayerType.ordered.map { type ->
            val time = todayTimes?.localTimeOf(type)?.let {
                DisplayFormatters.time(it, use24, locale)
            } ?: "--:--"
            PrayerWidgetData.WidgetPrayer(
                type = type,
                label = PrayerText.name(localized, type),
                time = time,
                isNext = next?.type == type,
            )
        }

        return PrayerWidgetData(
            mosqueName = MosqueInfo.NAME,
            city = localized.getString(R.string.mosque_city),
            dateText = DisplayFormatters.mediumDate(today, locale),
            hijriText = todayTimes?.hijriDate?.let { DisplayFormatters.hijri(it, locale) }.orEmpty(),
            nextType = next?.type,
            nextName = next?.type?.let { PrayerText.name(localized, it) }.orEmpty(),
            nextTime = next?.let {
                DisplayFormatters.time(it.instant, timeProvider.zone, use24, locale)
            }.orEmpty(),
            remaining = DisplayFormatters.countdown(next?.remainingSeconds ?: 0L),
            clock = DisplayFormatters.time(now, timeProvider.zone, use24, locale),
            prayers = prayers,
            hasData = todayTimes != null,
            emptyText = localized.getString(R.string.widget_empty),
        )
    }
}
