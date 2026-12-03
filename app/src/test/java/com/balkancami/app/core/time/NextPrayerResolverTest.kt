package com.balkancami.app.core.time

import com.balkancami.app.domain.model.HijriDate
import com.balkancami.app.domain.model.PrayerDataSource
import com.balkancami.app.domain.model.PrayerTimes
import com.balkancami.app.domain.model.PrayerType
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NextPrayerResolverTest {

    private val resolver = NextPrayerResolver()
    private val date = LocalDate.of(2026, 11, 29)

    private fun day(
        day: LocalDate,
        fajr: String = "06:20",
        sunrise: String = "08:10",
        dhuhr: String = "12:35",
        asr: String = "14:20",
        maghrib: String = "16:45",
        isha: String = "18:20",
    ): PrayerTimes {
        fun at(value: String): Instant =
            ZonedDateTime.of(day, LocalTime.parse(value), PrayerZone.BRUSSELS).toInstant()

        return PrayerTimes(
            date = day,
            times = mapOf(
                PrayerType.FAJR to at(fajr),
                PrayerType.SUNRISE to at(sunrise),
                PrayerType.DHUHR to at(dhuhr),
                PrayerType.ASR to at(asr),
                PrayerType.MAGHRIB to at(maghrib),
                PrayerType.ISHA to at(isha),
            ),
            imsak = at("05:55"),
            hijriDate = HijriDate(18, 6, "Jumada al-Thani", 1448),
            zoneId = PrayerZone.BRUSSELS,
            calculationProfileId = "test",
            source = PrayerDataSource.CACHED,
            updatedAt = Instant.EPOCH,
        )
    }

    private fun at(date: LocalDate, time: String): Instant =
        ZonedDateTime.of(date, LocalTime.parse(time), PrayerZone.BRUSSELS).toInstant()

    @Test
    fun `before fajr the next prayer is fajr of the same day`() {
        val next = resolver.resolve(at(date, "05:00"), day(date), day(date.plusDays(1)))
        assertNotNull(next)
        assertEquals(PrayerType.FAJR, next!!.type)
        assertEquals(at(date, "06:20"), next.instant)
        assertEquals(date, next.date)
    }

    @Test
    fun `imsak is never used as the fajr alarm time`() {
        val next = resolver.resolve(at(date, "05:00"), day(date), null)
        assertEquals(at(date, "06:20"), next!!.instant)
    }

    @Test
    fun `between dhuhr and asr the next prayer is asr`() {
        val next = resolver.resolve(at(date, "13:00"), day(date), null)
        assertEquals(PrayerType.ASR, next!!.type)
    }

    @Test
    fun `sunrise is treated as a time entry in sequence`() {
        val next = resolver.resolve(at(date, "06:30"), day(date), null)
        assertEquals(PrayerType.SUNRISE, next!!.type)
    }

    @Test
    fun `after isha the resolver moves to tomorrow fajr`() {
        val tomorrow = date.plusDays(1)
        val next = resolver.resolve(at(date, "20:00"), day(date), day(tomorrow))
        assertNotNull(next)
        assertEquals(PrayerType.FAJR, next!!.type)
        assertEquals(tomorrow, next.date)
        assertEquals(at(tomorrow, "06:20"), next.instant)
    }

    @Test
    fun `after isha without tomorrow data returns null instead of a fake time`() {
        assertNull(resolver.resolve(at(date, "20:00"), day(date), null))
    }

    @Test
    fun `missing calendar returns null`() {
        assertNull(resolver.resolve(at(date, "09:00"), null, null))
    }

    @Test
    fun `remaining time is never negative`() {
        val next = resolver.resolve(at(date, "05:00"), day(date), null)
        assertTrue(next!!.remainingSeconds >= 0)
        assertTrue(next.remaining.seconds >= 0)
    }

    @Test
    fun `countdown parts split hours minutes and seconds`() {
        val now = at(date, "05:00").plusSeconds(30)
        val next = resolver.resolve(now, day(date), null)!!
        val (hours, minutes, seconds) = next.countdownParts()
        val total = (hours * 3600) + (minutes * 60) + seconds
        assertEquals(next.remainingSeconds, total)
    }

    @Test
    fun `progress stays inside zero and one`() {
        val next = resolver.resolve(at(date, "13:00"), day(date), null)!!
        val progress = resolver.progress(at(date, "13:00"), next)
        assertTrue(progress in 0f..1f)
    }

    @Test
    fun `stale detection compares the calendar date`() {
        assertTrue(resolver.isStale(day(date), date.plusDays(1)))
        assertTrue(resolver.isStale(null, date))
        assertTrue(!resolver.isStale(day(date), date))
    }

    @Test
    fun `a midnight rollover produces the new day`() {
        val tomorrow = date.plusDays(1)
        val next = resolver.resolve(at(date.plusDays(1), "00:05"), day(tomorrow), null)
        assertEquals(PrayerType.FAJR, next!!.type)
        assertEquals(tomorrow, next.date)
    }
}
