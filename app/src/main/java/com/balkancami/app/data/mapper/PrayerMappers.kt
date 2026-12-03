package com.balkancami.app.data.mapper

import com.balkancami.app.core.database.CoverageRow
import com.balkancami.app.core.database.PrayerDayEntity
import com.balkancami.app.domain.model.CalendarCoverage
import com.balkancami.app.domain.model.HijriDate
import com.balkancami.app.domain.model.PrayerDataSource
import com.balkancami.app.domain.model.PrayerTimes
import com.balkancami.app.domain.model.PrayerType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

fun PrayerDayEntity.toDomain(): PrayerTimes {
    val zone = ZoneId.of(timezone)
    val times = mapOf(
        PrayerType.FAJR to Instant.ofEpochMilli(fajrEpochMillis),
        PrayerType.SUNRISE to Instant.ofEpochMilli(sunriseEpochMillis),
        PrayerType.DHUHR to Instant.ofEpochMilli(dhuhrEpochMillis),
        PrayerType.ASR to Instant.ofEpochMilli(asrEpochMillis),
        PrayerType.MAGHRIB to Instant.ofEpochMilli(maghribEpochMillis),
        PrayerType.ISHA to Instant.ofEpochMilli(ishaEpochMillis),
    )
    return PrayerTimes(
        date = LocalDate.parse(dateIso),
        times = times,
        imsak = imsakEpochMillis?.let { Instant.ofEpochMilli(it) },
        hijriDate = HijriDate(hijriDay, hijriMonth, hijriMonthName, hijriYear),
        zoneId = zone,
        calculationProfileId = calculationProfileId,
        source = runCatching { PrayerDataSource.valueOf(source) }.getOrDefault(PrayerDataSource.CACHED),
        updatedAt = Instant.ofEpochMilli(updatedAtEpochMillis),
    )
}

fun PrayerTimes.toEntity(): PrayerDayEntity {
    val fajr = requireNotNull(times[PrayerType.FAJR]) { "Fajr missing" }
    val sunrise = requireNotNull(times[PrayerType.SUNRISE]) { "Sunrise missing" }
    val dhuhr = requireNotNull(times[PrayerType.DHUHR]) { "Dhuhr missing" }
    val asr = requireNotNull(times[PrayerType.ASR]) { "Asr missing" }
    val maghrib = requireNotNull(times[PrayerType.MAGHRIB]) { "Maghrib missing" }
    val isha = requireNotNull(times[PrayerType.ISHA]) { "Isha missing" }
    return PrayerDayEntity(
        dateIso = date.toString(),
        fajrEpochMillis = fajr.toEpochMilli(),
        imsakEpochMillis = imsak?.toEpochMilli(),
        sunriseEpochMillis = sunrise.toEpochMilli(),
        dhuhrEpochMillis = dhuhr.toEpochMilli(),
        asrEpochMillis = asr.toEpochMilli(),
        maghribEpochMillis = maghrib.toEpochMilli(),
        ishaEpochMillis = isha.toEpochMilli(),
        hijriDay = hijriDate.day,
        hijriMonth = hijriDate.monthNumber,
        hijriMonthName = hijriDate.monthName,
        hijriYear = hijriDate.year,
        timezone = zoneId.id,
        calculationProfileId = calculationProfileId,
        source = source.name,
        updatedAtEpochMillis = updatedAt.toEpochMilli(),
        apiMethod = calculationProfileId,
        apiGeneratedAtEpochMillis = updatedAt.toEpochMilli(),
    )
}

fun CoverageRow.toDomain(): CalendarCoverage = CalendarCoverage(
    from = minDate?.let { LocalDate.parse(it) },
    to = maxDate?.let { LocalDate.parse(it) },
    days = dayCount,
)
