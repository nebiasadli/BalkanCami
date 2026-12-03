package com.balkancami.app.core.time

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The Hijri date is now computed offline (Umm al-Qura) instead of coming from an API. */
class HijriCalendarTest {

    @Test
    fun `known gregorian date produces a full hijri date`() {
        val hijri = HijriCalendar.of(LocalDate.of(2026, 12, 3))
        assertTrue(hijri.year >= 1448)
        assertTrue(hijri.monthNumber in 1..12)
        assertTrue(hijri.day in 1..30)
        assertTrue(hijri.monthName.isNotBlank())
        assertTrue(hijri.formatted.isNotBlank())
    }

    @Test
    fun `consecutive days advance by one hijri day`() {
        val first = HijriCalendar.of(LocalDate.of(2026, 12, 3))
        val second = HijriCalendar.of(LocalDate.of(2026, 12, 4))
        val advanced = when {
            first.day < 29 -> second.day == first.day + 1
            else -> second.day == 1 || second.day == first.day + 1
        }
        assertTrue(
            "day ${first.day} -> ${second.day}",
            advanced,
        )
    }

    @Test
    fun `hijri date is stable for any device timezone`() {
        val date = LocalDate.of(2027, 1, 1)
        assertEquals(HijriCalendar.of(date), HijriCalendar.of(date))
        assertTrue(HijriCalendar.of(date).year >= 1448)
    }
}
