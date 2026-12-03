package com.balkancami.app.core.network

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle

/**
 * Parses PrayerTime.info clock values (and legacy ISO values still present in the local cache).
 *
 * Depending on the endpoint and on `iso8601`, the API returns either
 * `2026-11-01T05:42:00+01:00`, `05:42`, `05:42 (CET)` or `05:42:00`. ISO8601 values are used
 * as-is because they carry the correct offset for the Brussels DST state; bare clock values are
 * interpreted as Brussels wall-clock time.
 */
object PrayerTimeParser {

    // STRICT rejects 24:00 and second/minute values outside their range instead of silently
    // rolling them over.
    private val HH_MM: DateTimeFormatter =
        DateTimeFormatter.ofPattern("H:mm").withResolverStyle(ResolverStyle.STRICT)
    private val HH_MM_SS: DateTimeFormatter =
        DateTimeFormatter.ofPattern("H:mm:ss").withResolverStyle(ResolverStyle.STRICT)

    /** Full ISO date prefix, so "06:20 (CET)" is not mistaken for an ISO value because of the T. */
    val ISO_PREFIX = Regex("^\\d{4}-\\d{2}-\\d{2}T")
    private val PARENTHETICAL = Regex("\\s*\\([^)]*\\)\\s*$")
    private val SPACE_SEPARATED = Regex("\\s+")

    fun parse(raw: String?, date: LocalDate, zone: ZoneId): Instant? {
        val value = raw?.trim().orEmpty()
        if (value.isEmpty() || value.equals("null", ignoreCase = true)) return null
        return try {
            when {
                ISO_PREFIX.containsMatchIn(value) -> parseIso(value, date, zone)
                else -> parseClock(value, date, zone)
            }
        } catch (e: DateTimeParseException) {
            null
        } catch (e: IllegalArgumentException) {
            null
        }
    }

    private fun parseIso(value: String, date: LocalDate, zone: ZoneId): Instant {
        return try {
            OffsetDateTime.parse(value).toInstant()
        } catch (e: DateTimeParseException) {
            val local = LocalDateTime.parse(value)
            ZonedDateTime.of(local, zone).toInstant()
        }
    }

    private fun parseClock(value: String, date: LocalDate, zone: ZoneId): Instant? {
        val cleaned = value
            .replace(PARENTHETICAL, "")
            .trim()
            .split(SPACE_SEPARATED)
            .first()
        val time = parseLocalTime(cleaned) ?: return null
        return ZonedDateTime.of(date, time, zone).toInstant()
    }

    /** Returns null for anything that is not a valid 24h clock value; accepts "5:42" and "05:42". */
    fun parseLocalTime(value: String): LocalTime? {
        val text = value.trim()
        val formatter = if (text.count { it == ':' } == 2) HH_MM_SS else HH_MM
        return try {
            LocalTime.parse(text, formatter)
        } catch (e: DateTimeParseException) {
            null
        }
    }
}
