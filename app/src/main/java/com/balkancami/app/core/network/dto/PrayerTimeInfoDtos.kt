package com.balkancami.app.core.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Response of `GET https://prayertime.info/api/belgium/brussels.json`.
 *
 * The schema is taken from the published OpenAPI document and from a real captured response.
 * Every field has a default so a future server-side addition (or a missing optional metadata
 * value) can never fail deserialisation; required values are validated in the mapper instead,
 * where an unusable payload is rejected as a whole.
 *
 * `qibla_degrees_from_north` is deliberately not stored: it only describes Brussels and must
 * never feed the universal qibla compass.
 */
@Serializable
data class PrayerTimeInfoResponse(
    val city: String = "",
    val slug: String = "",
    val country: String = "",
    @SerialName("country_slug") val countrySlug: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val timezone: String = "",
    @SerialName("qibla_degrees_from_north") val qiblaDegreesFromNorth: Double? = null,
    val method: String = "",
    val authority: String = "",
    val madhab: String = "",
    val generated: String = "",
    val license: String = "",
    val source: String = "",
    val fields: List<String> = emptyList(),
    val days: List<PrayerDayDto> = emptyList(),
)

/** One calendar day. Clock values are Brussels wall-clock `HH:mm`. */
@Serializable
data class PrayerDayDto(
    val date: String = "",
    val imsak: String = "",
    val fajr: String = "",
    val sunrise: String = "",
    val dhuhr: String = "",
    val asr: String = "",
    val maghrib: String = "",
    val isha: String = "",
) {
    fun clockValue(field: String): String = when (field) {
        "imsak" -> imsak
        "fajr" -> fajr
        "sunrise" -> sunrise
        "dhuhr" -> dhuhr
        "asr" -> asr
        "maghrib" -> maghrib
        "isha" -> isha
        else -> ""
    }
}
