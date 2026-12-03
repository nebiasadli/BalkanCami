package com.balkancami.app.core.network

import com.balkancami.app.core.common.InvalidPrayerDataException
import com.balkancami.app.core.network.dto.PrayerTimeInfoResponse
import com.balkancami.app.core.time.PrayerZone
import com.balkancami.app.domain.model.PrayerDataSource
import com.balkancami.app.domain.model.PrayerSourceMetadata
import com.balkancami.app.domain.model.PrayerType
import java.time.LocalDate
import java.time.LocalTime
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Deterministic tests against the real captured PrayerTime.info payload (3 December 2026).
 *
 * These are unit tests: the fixture is only test data, never a production source of times.
 */
class PrayerTimeInfoMapperTest {

    private val mapper = PrayerDataMapper()
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private fun fixture(): String =
        checkNotNull(javaClass.classLoader?.getResourceAsStream("prayertime_brussels.json"))
            .bufferedReader()
            .use { it.readText() }

    private fun response(text: String = fixture()): PrayerTimeInfoResponse =
        json.decodeFromString(PrayerTimeInfoResponse.serializer(), text)

    @Test
    fun `real payload parses into all thirty days`() {
        val days = mapper.map(response())
        assertEquals(30, days.size)
        assertEquals(LocalDate.of(2026, 12, 3), days.first().date)
        assertEquals(LocalDate.of(2027, 1, 1), days.last().date)
    }

    @Test
    fun `reference day matches the provider minute by minute`() {
        val day = mapper.map(response()).first { it.date == LocalDate.of(2026, 12, 3) }
        fun clock(type: PrayerType): LocalTime =
            day.localTimeOf(type) ?: error("missing $type")

        assertEquals(LocalTime.of(6, 16), day.imsak?.atZone(PrayerZone.BRUSSELS)?.toLocalTime())
        assertEquals(LocalTime.of(6, 26), clock(PrayerType.FAJR))
        assertEquals(LocalTime.of(8, 26), clock(PrayerType.SUNRISE))
        assertEquals(LocalTime.of(12, 33), clock(PrayerType.DHUHR))
        assertEquals(LocalTime.of(14, 20), clock(PrayerType.ASR))
        assertEquals(LocalTime.of(16, 39), clock(PrayerType.MAGHRIB))
        assertEquals(LocalTime.of(18, 32), clock(PrayerType.ISHA))
    }

    @Test
    fun `imsak is the api value and never a fajr offset`() {
        val day = mapper.map(response()).first()
        val imsak = checkNotNull(day.imsak).atZone(PrayerZone.BRUSSELS).toLocalTime()
        val fajr = checkNotNull(day.times[PrayerType.FAJR]).atZone(PrayerZone.BRUSSELS).toLocalTime()
        assertEquals(LocalTime.of(6, 16), imsak)
        assertEquals(10L, java.time.Duration.between(imsak, fajr).toMinutes())
    }

    @Test
    fun `entries carry the source, the brussels zone and an offline hijri date`() {
        val day = mapper.map(response()).first()
        assertEquals(PrayerDataSource.PRAYER_TIME_INFO, day.source)
        assertEquals("Europe/Brussels", day.zoneId.id)
        assertEquals("Liga Dunia Islam", day.calculationProfileId)
        assertTrue(day.hijriDate.year in 1448..1449)
        assertTrue(day.hijriDate.monthNumber in 1..12)
        assertNotNull(day.hijriDate.monthName)
        assertTrue(day.isComplete)
    }

    @Test
    fun `metadata keeps the provider method and license`() {
        val meta = mapper.metadata(response())
        assertEquals("Liga Dunia Islam", meta.method)
        assertEquals("CC BY 4.0", PrayerSourceMetadata.LICENSE)
        assertEquals("Europe/Brussels", meta.timezone)
        assertNotNull(meta.generatedAt)
    }

    @Test
    fun `unknown server fields do not break parsing`() {
        val withExtra = fixture().replaceFirst(
            "\"city\": \"Brussels\",",
            "\"city\": \"Brussels\",\n \"new_optional_field\": {\"nested\": [1,2,3]},",
        )
        val days = mapper.map(response(withExtra))
        assertEquals(30, days.size)
    }

    @Test
    fun `invalid clock value drops only that day`() {
        val broken = fixture().replaceFirst("\"fajr\":\"06:26\"", "\"fajr\":\"25:00\"")
        val days = mapper.map(response(broken))
        assertEquals(29, days.size)
        assertTrue(days.none { it.date == LocalDate.of(2026, 12, 3) })
    }

    @Test
    fun `missing required timing drops only that day`() {
        val broken = fixture().replaceFirst("\"asr\":\"14:20\"", "\"asr\":\"\"")
        assertEquals(29, mapper.map(response(broken)).size)
    }

    @Test
    fun `chronological violation is rejected`() {
        val broken = fixture().replaceFirst(
            "\"dhuhr\":\"12:33\",\"asr\":\"14:20\"",
            "\"dhuhr\":\"15:33\",\"asr\":\"14:20\"",
        )
        val days = mapper.map(response(broken))
        assertNotEquals(30, days.size)
        assertTrue(days.none { it.date == LocalDate.of(2026, 12, 3) })
    }

    @Test(expected = InvalidPrayerDataException::class)
    fun `conflicting duplicate dates are rejected instead of silently overwriting`() {
        val duplicate = """
        {
          "city": "Brussels", "slug": "brussels", "country": "Belgium",
          "country_slug": "belgium", "latitude": 50.8503, "longitude": 4.3517,
          "timezone": "Europe/Brussels", "method": "Muslim World League",
          "days": [
            {"date":"2026-12-03","imsak":"06:16","fajr":"06:26","sunrise":"08:26","dhuhr":"12:33","asr":"14:20","maghrib":"16:39","isha":"18:32"},
            {"date":"2026-12-03","imsak":"06:15","fajr":"06:25","sunrise":"08:25","dhuhr":"12:32","asr":"14:19","maghrib":"16:38","isha":"18:31"}
          ]
        }
        """.trimIndent()
        // The same date with different times could hide a corrupted payload; it is rejected.
        mapper.map(response(duplicate))
    }

    @Test
    fun `identical duplicate dates are collapsed`() {
        val duplicate = """
        {
          "city": "Brussels", "slug": "brussels", "country": "Belgium",
          "country_slug": "belgium", "latitude": 50.8503, "longitude": 4.3517,
          "timezone": "Europe/Brussels", "method": "Muslim World League",
          "days": [
            {"date":"2026-12-03","imsak":"06:16","fajr":"06:26","sunrise":"08:26","dhuhr":"12:33","asr":"14:20","maghrib":"16:39","isha":"18:32"},
            {"date":"2026-12-03","imsak":"06:16","fajr":"06:26","sunrise":"08:26","dhuhr":"12:33","asr":"14:20","maghrib":"16:39","isha":"18:32"}
          ]
        }
        """.trimIndent()
        val days = mapper.map(response(duplicate))
        assertEquals(1, days.size)
        assertEquals(LocalTime.of(6, 26), days.single().localTimeOf(PrayerType.FAJR))
    }

    @Test
    fun `an iso value from another day is rejected`() {
        val shifted = """
        {
          "city": "Brussels", "slug": "brussels", "country": "Belgium",
          "country_slug": "belgium", "latitude": 50.8503, "longitude": 4.3517,
          "timezone": "Europe/Brussels", "method": "Muslim World League",
          "days": [
            {"date":"2026-12-03","imsak":"2026-12-04T06:16:00+01:00","fajr":"2026-12-04T06:26:00+01:00","sunrise":"2026-12-04T08:26:00+01:00","dhuhr":"2026-12-04T12:33:00+01:00","asr":"2026-12-04T14:20:00+01:00","maghrib":"2026-12-04T16:39:00+01:00","isha":"2026-12-04T18:32:00+01:00"}
          ]
        }
        """.trimIndent()
        // Only day, so the payload has no valid days and is rejected as a whole.
        try {
            mapper.map(response(shifted))
            error("expected rejection")
        } catch (expected: InvalidPrayerDataException) {
            assertTrue(expected.message!!.contains("no valid days"))
        }
    }

    @Test(expected = InvalidPrayerDataException::class)
    fun `wrong city slug is rejected`() {
        mapper.map(response(fixture().replace("\"slug\": \"brussels\"", "\"slug\": \"paris\"")))
    }

    @Test(expected = InvalidPrayerDataException::class)
    fun `wrong timezone is rejected`() {
        mapper.map(
            response(fixture().replace("\"timezone\": \"Europe/Brussels\"", "\"timezone\": \"UTC\""))
        )
    }

    @Test(expected = InvalidPrayerDataException::class)
    fun `empty calendar is rejected`() {
        val empty = """
        {
          "city": "Brussels", "slug": "brussels", "country": "Belgium",
          "country_slug": "belgium", "latitude": 50.8503, "longitude": 4.3517,
          "timezone": "Europe/Brussels", "method": "Muslim World League", "days": []
        }
        """.trimIndent()
        mapper.map(response(empty))
    }

    @Test
    fun `summer dates keep the brussels daylight saving offset`() {
        val summer = """
        {
          "city": "Brussels", "slug": "brussels", "country": "Belgium",
          "country_slug": "belgium", "latitude": 50.8503, "longitude": 4.3517,
          "timezone": "Europe/Brussels", "method": "Muslim World League",
          "generated": "2027-07-01T06:00:00+02:00",
          "days": [
            {"date":"2027-07-01","imsak":"02:49","fajr":"03:09","sunrise":"05:31","dhuhr":"13:54","asr":"17:53","maghrib":"22:16","isha":"23:56"}
          ]
        }
        """.trimIndent()
        val day = mapper.map(response(summer)).single()
        assertEquals("+02:00", day.times.getValue(PrayerType.DHUHR).atZone(day.zoneId).offset.toString())
        assertEquals(LocalTime.of(13, 54), day.localTimeOf(PrayerType.DHUHR))
    }
}
