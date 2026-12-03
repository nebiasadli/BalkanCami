package com.balkancami.app.core.common

import com.balkancami.app.domain.model.HijriDate
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** All user facing date and time formatting lives here so screens, widgets and notifications agree. */
object DisplayFormatters {

    private const val TWENTY_FOUR = "HH:mm"
    private const val TWELVE = "h:mm a"

    fun time(instant: Instant, zone: ZoneId, use24Hour: Boolean, locale: Locale): String =
        time(instant.atZone(zone).toLocalTime(), use24Hour, locale)

    fun time(localTime: LocalTime, use24Hour: Boolean, locale: Locale): String =
        DateTimeFormatter.ofPattern(if (use24Hour) TWENTY_FOUR else TWELVE, locale)
            .format(localTime)

    fun fullDate(date: LocalDate, locale: Locale): String =
        DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale).format(date)

    fun mediumDate(date: LocalDate, locale: Locale): String =
        DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale).format(date)

    fun monthYear(month: YearMonth, locale: Locale): String =
        DateTimeFormatter.ofPattern("LLLL yyyy", locale).format(month)

    fun weekdayShort(date: LocalDate, locale: Locale): String =
        DateTimeFormatter.ofPattern("EEE", locale).format(date)

    fun dayOfMonth(date: LocalDate): String = date.dayOfMonth.toString()

    fun hijri(hijri: HijriDate, locale: Locale): String {
        if (hijri.year == 0) return ""
        val month = hijri.monthName.ifBlank { hijri.monthNumber.toString() }
        return "${hijri.day} $month ${hijri.year}"
    }

    /** Countdown clock. Digits stay Western so the ring reads the same in every language. */
    fun countdown(totalSeconds: Long): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val hours = safe / 3600
        val minutes = (safe % 3600) / 60
        val seconds = safe % 60
        return if (hours > 0) {
            String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun durationMinutes(totalMillis: Long): String {
        val seconds = (totalMillis / 1000).coerceAtLeast(0)
        val minutes = seconds / 60
        val rest = seconds % 60
        return String.format(Locale.US, "%d:%02d", minutes, rest)
    }

    /** Rotation labels for the compass. */
    fun cardinal(degrees: Double): String {
        val normalized = ((degrees % 360) + 360) % 360
        return when {
            normalized < 22.5 || normalized >= 337.5 -> "N"
            normalized < 67.5 -> "NE"
            normalized < 112.5 -> "E"
            normalized < 157.5 -> "SE"
            normalized < 202.5 -> "S"
            normalized < 247.5 -> "SW"
            normalized < 292.5 -> "W"
            else -> "NW"
        }
    }
}
