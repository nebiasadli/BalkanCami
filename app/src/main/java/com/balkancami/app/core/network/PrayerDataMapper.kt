package com.balkancami.app.core.network

import com.balkancami.app.core.common.InvalidPrayerDataException
import com.balkancami.app.core.network.PrayerTimeParser.ISO_PREFIX
import com.balkancami.app.core.network.dto.PrayerDayDto
import com.balkancami.app.core.network.dto.PrayerTimeInfoResponse
import com.balkancami.app.core.time.HijriCalendar
import com.balkancami.app.domain.model.PrayerDataSource
import com.balkancami.app.domain.model.PrayerSourceMetadata
import com.balkancami.app.domain.model.PrayerTimes
import com.balkancami.app.domain.model.PrayerType
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeParseException
import javax.inject.Inject
import javax.inject.Singleton

/** Outcome of one payload: what was kept and what was rejected, day by day. */
data class PrayerMapResult(
    val days: List<PrayerTimes>,
    val totalDays: Int,
    val rejectedDays: Int,
)

/**
 * Turns a PrayerTime.info payload into validated [PrayerTimes] entries.
 *
 * Validation is strict because wrong prayer times are worse than an explicit error:
 *  - the metadata must describe Brussels/Belgium in the Brussels time zone;
 *  - every day must carry a real ISO date and all seven clock values;
 *  - values must be valid `HH:mm` times and strictly chronological
 *    (imsak < fajr < sunrise < dhuhr < asr < maghrib < isha);
 *  - an ISO value whose own date differs from the entry date (for example 04.12 inside the
 *    03.12 entry) is rejected, so a mis-shifted server payload cannot move a prayer by a day;
 *  - a date repeated with different times is rejected as a conflicting duplicate; an identical
 *    duplicate is collapsed silently.
 *
 * A day that fails validation is dropped and counted; a payload without a single valid day is
 * rejected. The repository writes only after the whole payload has been validated, so invalid or
 * empty answers can never replace valid local data.
 */
@Singleton
class PrayerDataMapper @Inject constructor() {

    fun map(response: PrayerTimeInfoResponse, now: Instant = Instant.now()): List<PrayerTimes> =
        mapWithReport(response, now).days

    fun mapWithReport(
        response: PrayerTimeInfoResponse,
        now: Instant = Instant.now(),
    ): PrayerMapResult {
        validateMetadata(response)
        val zone = ZoneId.of(PrayerApiConfig.TIMEZONE)
        val generatedAt = parseGeneratedAt(response.generated)
        val method = response.method.trim().ifEmpty { PrayerSourceMetadata.PROFILE_ID }
        val byDate = LinkedHashMap<LocalDate, PrayerTimes>()
        val seenDates = HashSet<LocalDate>()
        var rejected = 0

        for (day in response.days) {
            val declared = parseDate(day.date)
            if (declared != null && !seenDates.add(declared)) {
                // A repeated date is acceptable only when it repeats exactly the same values.
                val again = mapDay(day, zone, generatedAt, method, now)
                    ?: throw InvalidPrayerDataException("Duplicate date ${day.date} is invalid")
                val first = byDate[declared]
                when {
                    first == null -> byDate[declared] = again
                    first != again -> throw InvalidPrayerDataException(
                        "Conflicting duplicate entries for ${day.date}"
                    )
                }
                continue
            }
            val mapped = mapDay(day, zone, generatedAt, method, now)
            if (mapped == null) {
                rejected += 1
                continue
            }
            byDate[mapped.date] = mapped
        }
        if (byDate.isEmpty()) {
            throw InvalidPrayerDataException("PrayerTime.info returned no valid days")
        }
        return PrayerMapResult(
            days = byDate.values.sortedBy { it.date },
            totalDays = response.days.size,
            rejectedDays = rejected,
        )
    }

    fun metadata(
        response: PrayerTimeInfoResponse,
        now: Instant = Instant.now(),
    ): PrayerSourceMetadata {
        validateMetadata(response)
        return PrayerSourceMetadata(
            provider = PrayerApiConfig.PROVIDER_NAME,
            method = response.method.trim(),
            authority = response.authority.trim(),
            madhab = response.madhab.trim(),
            timezone = response.timezone.trim(),
            generatedAt = parseGeneratedAt(response.generated) ?: now,
            license = response.license.ifBlank { PrayerApiConfig.LICENSE_NAME },
            sourceUrl = response.source.ifBlank { PrayerApiConfig.BRUSSELS_URL },
        )
    }

    /** Numeric qibla metadata from the payload is intentionally never exposed. */
    private fun validateMetadata(response: PrayerTimeInfoResponse) {
        if (!response.slug.equals(PrayerApiConfig.CITY_SLUG, ignoreCase = true)) {
            throw InvalidPrayerDataException("Unexpected city slug: ${response.slug}")
        }
        if (!response.countrySlug.equals(PrayerApiConfig.COUNTRY_SLUG, ignoreCase = true)) {
            throw InvalidPrayerDataException("Unexpected country slug: ${response.countrySlug}")
        }
        if (response.timezone.trim() != PrayerApiConfig.TIMEZONE) {
            throw InvalidPrayerDataException("Unexpected time zone: ${response.timezone}")
        }
        if (response.latitude !in -90.0..90.0 || response.longitude !in -180.0..180.0) {
            throw InvalidPrayerDataException("Invalid coordinates in metadata")
        }
        if (response.days.isEmpty()) throw InvalidPrayerDataException("Empty days array")
    }

    private fun mapDay(
        day: PrayerDayDto,
        zone: ZoneId,
        generatedAt: Instant?,
        method: String,
        now: Instant,
    ): PrayerTimes? {
        val date = parseDate(day.date) ?: return null
        val parsed = ArrayList<Instant>(REQUIRED_FIELDS.size)
        for (field in REQUIRED_FIELDS) {
            val raw = day.clockValue(field) ?: return null
            if (ISO_PREFIX.containsMatchIn(raw)) {
                // An ISO value carries its own date; it must agree with the entry it sits in.
                val isoDate = parseIsoDate(raw) ?: return null
                if (isoDate != date) return null
            }
            parsed += PrayerTimeParser.parse(raw, date, zone) ?: return null
        }
        // Strict chronology on absolute instants, so a DST transition cannot fake the order.
        for (index in 0 until parsed.size - 1) {
            if (!parsed[index + 1].isAfter(parsed[index])) return null
        }

        fun instantOf(type: PrayerType): Instant = when (type) {
            PrayerType.FAJR -> parsed[1]
            PrayerType.SUNRISE -> parsed[2]
            PrayerType.DHUHR -> parsed[3]
            PrayerType.ASR -> parsed[4]
            PrayerType.MAGHRIB -> parsed[5]
            PrayerType.ISHA -> parsed[6]
        }

        return PrayerTimes(
            date = date,
            times = linkedMapOf(
                PrayerType.FAJR to instantOf(PrayerType.FAJR),
                PrayerType.SUNRISE to instantOf(PrayerType.SUNRISE),
                PrayerType.DHUHR to instantOf(PrayerType.DHUHR),
                PrayerType.ASR to instantOf(PrayerType.ASR),
                PrayerType.MAGHRIB to instantOf(PrayerType.MAGHRIB),
                PrayerType.ISHA to instantOf(PrayerType.ISHA),
            ),
            imsak = parsed[0],
            hijriDate = HijriCalendar.of(date),
            zoneId = zone,
            // The provider's real calculation method, not a fixed profile constant. This is what
            // apiMethod stores, so an old row can be recognised by method as well as by source.
            calculationProfileId = method.take(80),
            source = PrayerDataSource.PRAYER_TIME_INFO,
            updatedAt = generatedAt ?: now,
        )
    }

    private fun parseDate(value: String): LocalDate? = try {
        LocalDate.parse(value.trim().take(10))
    } catch (e: DateTimeParseException) {
        null
    }

    private fun parseIsoDate(value: String): LocalDate? = try {
        OffsetDateTime.parse(value.trim()).toLocalDate()
    } catch (e: DateTimeParseException) {
        null
    }

    private fun parseGeneratedAt(value: String): Instant? {
        val text = value.trim()
        if (text.isEmpty()) return null
        return try {
            OffsetDateTime.parse(text).toInstant()
        } catch (e: DateTimeParseException) {
            try {
                Instant.parse(text)
            } catch (inner: DateTimeParseException) {
                null
            }
        }
    }

    companion object {
        /** API fields in chronological order; also the required-field list. */
        val REQUIRED_FIELDS = listOf("imsak", "fajr", "sunrise", "dhuhr", "asr", "maghrib", "isha")
    }
}
