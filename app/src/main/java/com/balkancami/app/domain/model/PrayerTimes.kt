package com.balkancami.app.domain.model

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/** Hijri date (computed offline with the Umm al-Qura calendar). */
data class HijriDate(
    val day: Int,
    val monthNumber: Int,
    val monthName: String,
    val year: Int,
) {
    val formatted: String get() = "$day $monthName $year"

    companion object {
        val EMPTY = HijriDate(0, 0, "", 0)
    }
}

/**
 * One day of prayer times for Brussels.
 *
 * Times are stored as absolute [Instant]s so daylight saving transitions, timezone changes and
 * device clock changes can never shift a prayer by an hour. Local wall-clock values are derived
 * on demand in the Brussels zone.
 */
data class PrayerTimes(
    val date: LocalDate,
    val times: Map<PrayerType, Instant>,
    val imsak: Instant?,
    val hijriDate: HijriDate,
    val zoneId: ZoneId,
    val calculationProfileId: String,
    val source: PrayerDataSource,
    val updatedAt: Instant,
) {
    fun instantOf(type: PrayerType): Instant? = times[type]

    fun localTimeOf(type: PrayerType, zone: ZoneId = zoneId): LocalTime? =
        times[type]?.atZone(zone)?.toLocalTime()

    fun zonedDateTimeOf(type: PrayerType, zone: ZoneId = zoneId): ZonedDateTime? =
        times[type]?.atZone(zone)

    /** All six entries ordered chronologically. */
    fun chronological(): List<Pair<PrayerType, Instant>> = PrayerType.ordered.mapNotNull { type ->
        times[type]?.let { type to it }
    }.sortedBy { it.second }

    /** True when every required prayer time is present. */
    val isComplete: Boolean
        get() = PrayerType.ordered.all { times[it] != null }

    /**
     * The window between the given prayer and the next chronologically later entry, used to
     * drive the circular countdown progress.
     */
    fun windowBefore(type: PrayerType): Pair<Instant, Instant>? {
        val ordered = chronological()
        val index = ordered.indexOfFirst { it.first == type }
        if (index <= 0) return null
        return ordered[index - 1].second to ordered[index].second
    }
}

/** The next upcoming prayer and the remaining time computed from the real clock. */
data class NextPrayer(
    val type: PrayerType,
    val date: LocalDate,
    val instant: Instant,
    val remaining: Duration,
    val previousInstant: Instant?,
) {
    val remainingSeconds: Long get() = remaining.seconds.coerceAtLeast(0)

    /** Countdown text in HH:MM (or MM:SS under one hour). */
    fun countdownParts(): Triple<Long, Long, Long> {
        val total = remaining.seconds.coerceAtLeast(0)
        return Triple(total / 3600, (total % 3600) / 60, total % 60)
    }
}

/** Coverage information for the offline calendar. */
data class CalendarCoverage(
    val from: LocalDate?,
    val to: LocalDate?,
    val days: Int,
) {
    val isEmpty: Boolean get() = from == null || to == null

    fun contains(date: LocalDate): Boolean =
        from != null && to != null && !date.isBefore(from) && !date.isAfter(to)

    fun endsBefore(date: LocalDate): Boolean = to == null || to.isBefore(date)
}
