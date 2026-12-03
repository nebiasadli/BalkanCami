package com.balkancami.app.core.time

import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Single source of truth for "now" in the app.
 *
 * Everything is expressed in the Brussels timezone regardless of where the device is, so the
 * prayer countdown, the displayed clock and the alarm instants stay consistent even when the
 * phone is travelling or its timezone is changed. The [Clock] is injectable so tests can cover
 * daylight saving transitions, midnight rollover and leap years deterministically.
 */
@Singleton
class BrusselsTimeProvider @Inject constructor(
    private val clock: Clock = Clock.systemUTC(),
) {
    val zone: ZoneId = ZONE_ID

    fun now(): ZonedDateTime = ZonedDateTime.now(clock).withZoneSameInstant(zone)

    fun instant(): Instant = clock.instant()

    fun today(): LocalDate = now().toLocalDate()

    fun todayInZone(): LocalDate = LocalDate.now(clock.withZone(zone))

    fun localTime(): LocalTime = now().toLocalTime()

    /** Converts a Brussels wall-clock date/time into an absolute instant. */
    fun toInstant(date: LocalDate, time: LocalTime): Instant =
        ZonedDateTime.of(date, time, zone).toInstant()

    /** Converts an instant into the Brussels calendar date. */
    fun dateOf(instant: Instant): LocalDate = instant.atZone(zone).toLocalDate()

    fun localTimeOf(instant: Instant): LocalTime = instant.atZone(zone).toLocalTime()

    fun zonedDateTimeOf(instant: Instant): ZonedDateTime = instant.atZone(zone)

    /** Rolls the date forward when midnight has passed between two observations. */
    fun dateOrNext(previous: LocalDate): LocalDate {
        val today = today()
        return if (today.isAfter(previous)) today else previous
    }

    fun durationUntil(target: Instant): Duration = Duration.between(instant(), target)

    /** True when the phone's own timezone differs from Brussels (used for a subtle hint). */
    fun deviceZoneDiffers(): Boolean = ZoneId.systemDefault() != zone

    companion object {
        val ZONE_ID: ZoneId = ZoneId.of("Europe/Brussels")
    }
}

/** Static helpers so screens and workers agree on the zone even without DI. */
object PrayerZone {
    val BRUSSELS: ZoneId = ZoneId.of("Europe/Brussels")
}

/** Injectable clock factory used by Hilt and replaceable in unit tests. */
@Singleton
class ClockProvider @Inject constructor() {
    val clock: Clock get() = Clock.systemUTC()
}
