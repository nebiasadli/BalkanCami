package com.balkancami.app.core.time

import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.util.TimeZone
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class BrusselsTimeProviderTest {

    private val originalZone: TimeZone = TimeZone.getDefault()

    @Before
    fun keepDeviceZone() {
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
    }

    @After
    fun restoreDeviceZone() {
        TimeZone.setDefault(originalZone)
    }

    private fun providerAt(iso: String): BrusselsTimeProvider =
        BrusselsTimeProvider(Clock.fixed(Instant.parse(iso), ZoneOffset.UTC))

    @Test
    fun `winter time uses plus one offset`() {
        val provider = providerAt("2026-12-01T11:00:00Z")
        val instant = provider.toInstant(LocalDate.of(2026, 12, 1), LocalTime.of(12, 0))
        assertEquals(Instant.parse("2026-12-01T11:00:00Z"), instant)
        assertEquals(1, instant.atZone(provider.zone).offset.totalSeconds / 3600)
    }

    @Test
    fun `summer time uses plus two offset`() {
        val provider = providerAt("2026-07-01T10:00:00Z")
        val instant = provider.toInstant(LocalDate.of(2026, 7, 1), LocalTime.of(12, 0))
        assertEquals(Instant.parse("2026-07-01T10:00:00Z"), instant)
        assertEquals(2, instant.atZone(provider.zone).offset.totalSeconds / 3600)
    }

    @Test
    fun `spring forward keeps wall clock and absolute time consistent`() {
        val provider = providerAt("2026-03-29T00:30:00Z")
        // 02:30 does not exist on this date; Java resolves it to 03:30 CEST = 01:30Z.
        val instant = provider.toInstant(LocalDate.of(2026, 3, 29), LocalTime.of(2, 30))
        val local = provider.localTimeOf(instant)
        assertEquals(LocalTime.of(3, 30), local)
        assertEquals(ZoneId.of("Europe/Brussels"), instant.atZone(provider.zone).zone)
    }

    @Test
    fun `autumn change picks the earlier offset for ambiguous time`() {
        val provider = providerAt("2026-10-25T00:00:00Z")
        val instant = provider.toInstant(LocalDate.of(2026, 10, 25), LocalTime.of(2, 30))
        // 02:30 occurs twice; the earlier (summer, +02:00) instant is chosen.
        assertEquals(Instant.parse("2026-10-25T00:30:00Z"), instant)
    }

    @Test
    fun `midnight rollover moves the date forward`() {
        val provider = providerAt("2026-11-29T23:00:00Z") // 00:00 in Brussels
        assertEquals(LocalDate.of(2026, 11, 30), provider.today())
    }

    @Test
    fun `year change is handled`() {
        val provider = providerAt("2026-12-31T23:30:00Z") // 00:30 on 1 January in Brussels
        assertEquals(LocalDate.of(2027, 1, 1), provider.today())
        assertEquals(2027, provider.now().year)
    }

    @Test
    fun `leap day survives the round trip`() {
        val provider = providerAt("2028-02-29T09:00:00Z")
        val date = LocalDate.of(2028, 2, 29)
        val instant = provider.toInstant(date, LocalTime.of(10, 0))
        assertTrue(date.isLeapYear)
        assertEquals(date, provider.dateOf(instant))
    }

    @Test
    fun `dateOrNext never goes backwards`() {
        val provider = providerAt("2026-11-29T10:00:00Z")
        assertEquals(
            LocalDate.of(2026, 11, 29),
            provider.dateOrNext(LocalDate.of(2026, 11, 20)),
        )
        assertEquals(
            LocalDate.of(2026, 12, 5),
            provider.dateOrNext(LocalDate.of(2026, 12, 5)),
        )
    }

    @Test
    fun `result does not depend on the device timezone`() {
        TimeZone.setDefault(TimeZone.getTimeZone("America/New_York"))
        val provider = providerAt("2026-06-15T22:00:00Z")
        assertEquals(LocalDate.of(2026, 6, 16), provider.today())
        assertEquals(LocalTime.of(0, 0), provider.localTime())
        assertTrue(provider.deviceZoneDiffers())
        TimeZone.setDefault(TimeZone.getTimeZone("Europe/Brussels"))
        assertFalse(provider.deviceZoneDiffers())
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"))
    }

    @Test
    fun `duration until a future prayer is positive`() {
        val provider = providerAt("2026-11-29T10:00:00Z")
        val target = Instant.parse("2026-11-29T12:00:00Z")
        assertEquals(7200, provider.durationUntil(target).seconds)
    }

    @Test
    fun `zone is always Europe Brussels`() {
        val provider = providerAt("2026-11-29T10:00:00Z")
        assertEquals(ZoneId.of("Europe/Brussels"), provider.zone)
        assertEquals(provider.zone, PrayerZone.BRUSSELS)
        val zoned: ZonedDateTime = provider.now()
        assertEquals(provider.zone, zoned.zone)
    }
}
