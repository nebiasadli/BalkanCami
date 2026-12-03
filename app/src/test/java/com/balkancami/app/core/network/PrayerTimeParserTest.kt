package com.balkancami.app.core.network

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PrayerTimeParserTest {

    private val zone: ZoneId = ZoneId.of("Europe/Brussels")
    private val date: LocalDate = LocalDate.of(2026, 11, 29)

    @Test
    fun `iso8601 winter value keeps its own offset`() {
        val instant = PrayerTimeParser.parse("2026-11-29T06:20:00+01:00", date, zone)
        assertEquals(Instant.parse("2026-11-29T05:20:00Z"), instant)
    }

    @Test
    fun `iso8601 summer value keeps its own offset`() {
        val instant = PrayerTimeParser.parse("2026-07-01T05:42:00+02:00", date, zone)
        assertEquals(Instant.parse("2026-07-01T03:42:00Z"), instant)
    }

    @Test
    fun `plain clock value is read as Brussels wall clock in winter`() {
        val instant = PrayerTimeParser.parse("06:20", date, zone)
        assertEquals(Instant.parse("2026-11-29T05:20:00Z"), instant)
    }

    @Test
    fun `clock value with timezone suffix is cleaned`() {
        val instant = PrayerTimeParser.parse("06:20 (CET)", date, zone)
        assertEquals(Instant.parse("2026-11-29T05:20:00Z"), instant)
    }

    @Test
    fun `clock value with seconds parses`() {
        assertEquals(
            Instant.parse("2026-11-29T05:20:30Z"),
            PrayerTimeParser.parse("06:20:30", date, zone),
        )
    }

    @Test
    fun `zero padded and unpadded hours both parse`() {
        assertEquals(LocalTime.of(5, 5), PrayerTimeParser.parseLocalTime("05:05"))
        assertEquals(LocalTime.of(5, 5), PrayerTimeParser.parseLocalTime("5:05"))
    }

    @Test
    fun `invalid values return null instead of throwing`() {
        assertNull(PrayerTimeParser.parse("abc", date, zone))
        assertNull(PrayerTimeParser.parse("25:99", date, zone))
        assertNull(PrayerTimeParser.parse("", date, zone))
        assertNull(PrayerTimeParser.parse(null, date, zone))
        assertNull(PrayerTimeParser.parse("null", date, zone))
    }

    @Test
    fun `rejects impossible clock values`() {
        assertNull(PrayerTimeParser.parseLocalTime("24:00"))
        assertNull(PrayerTimeParser.parseLocalTime("12:61"))
        assertNull(PrayerTimeParser.parseLocalTime("noon"))
    }

    @Test
    fun `date is taken from the supplied calendar day`() {
        val ramadan = LocalDate.of(2027, 2, 10)
        val instant = PrayerTimeParser.parse("17:45", ramadan, zone)!!
        assertEquals(ramadan, instant.atZone(zone).toLocalDate())
    }
}
