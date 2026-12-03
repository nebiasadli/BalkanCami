package com.balkancami.app.core.alarm

import com.balkancami.app.domain.model.NotificationEventType
import com.balkancami.app.domain.model.PrayerType
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PrayerAlarmRequestCodeTest {

    private val dates = (0..30).map { LocalDate.of(2026, 11, 1).plusDays(it.toLong()) }

    @Test
    fun `request codes are unique for every date prayer and event`() {
        val codes = mutableListOf<Int>()
        for (date in dates) {
            for (type in PrayerType.entries) {
                for (event in NotificationEventType.entries) {
                    codes += PrayerAlarmScheduler.requestCode(date, type, event)
                }
            }
        }
        assertEquals(codes.size, codes.toSet().size)
    }

    @Test
    fun `request code is stable for the same inputs`() {
        val date = LocalDate.of(2027, 3, 14)
        assertEquals(
            PrayerAlarmScheduler.requestCode(date, PrayerType.ASR, NotificationEventType.PRAYER_TIME),
            PrayerAlarmScheduler.requestCode(date, PrayerType.ASR, NotificationEventType.PRAYER_TIME),
        )
    }

    @Test
    fun `prayer alarm and pre reminder never share a code`() {
        for (type in PrayerType.entries) {
            val prayer = PrayerAlarmScheduler.requestCode(dates[0], type, NotificationEventType.PRAYER_TIME)
            val reminder = PrayerAlarmScheduler.requestCode(dates[0], type, NotificationEventType.PRE_REMINDER)
            val test = PrayerAlarmScheduler.requestCode(dates[0], type, NotificationEventType.TEST)
            assertTrue(prayer != reminder && reminder != test && prayer != test)
        }
    }

    @Test
    fun `different prayers on the same day do not collide`() {
        val day = LocalDate.of(2026, 12, 31)
        val codes = PrayerType.entries.map {
            PrayerAlarmScheduler.requestCode(day, it, NotificationEventType.PRAYER_TIME)
        }
        assertEquals(codes.size, codes.toSet().size)
    }

    @Test
    fun `scheduling window covers a few days only`() {
        assertTrue(PrayerAlarmScheduler.WINDOW_DAYS in 2..7)
    }
}
