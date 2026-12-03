package com.balkancami.app.core.time

import com.balkancami.app.domain.model.HijriDate
import java.time.LocalDate
import java.time.chrono.HijrahChronology
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Offline Hijri date, computed on the device.
 *
 * PrayerTime.info does not publish Hijri dates, so the previous API-provided value is replaced by
 * `java.time.chrono.HijrahChronology` (the Umm al-Qura calendar built into the platform). It needs
 * no network request and no third-party dependency.
 *
 * The calculation is arithmetic: local religious authorities may announce a date one day earlier
 * or later depending on the moon sighting, which the UI already discloses.
 */
object HijriCalendar {

    private val MONTH_NAME: DateTimeFormatter =
        DateTimeFormatter.ofPattern("MMMM", Locale.ENGLISH)
            .withChronology(HijrahChronology.INSTANCE)

    fun of(date: LocalDate): HijriDate = runCatching {
        val hijri = HijrahDate.from(date)
        HijriDate(
            day = hijri.get(java.time.temporal.ChronoField.DAY_OF_MONTH),
            monthNumber = hijri.get(java.time.temporal.ChronoField.MONTH_OF_YEAR),
            monthName = MONTH_NAME.format(hijri),
            year = hijri.get(java.time.temporal.ChronoField.YEAR),
        )
    }.getOrDefault(HijriDate.EMPTY)
}
