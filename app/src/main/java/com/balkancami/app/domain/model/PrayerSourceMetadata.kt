package com.balkancami.app.domain.model

import java.time.Instant

/**
 * What the provider says about the data it served.
 *
 * `method` is read from the API response instead of being hard-coded, so a change on the server
 * (or a localised label) is reflected in the UI. The app never presents these times as the
 * mosque's official calendar.
 */
data class PrayerSourceMetadata(
    val provider: String,
    val method: String,
    val authority: String,
    val madhab: String,
    val timezone: String,
    val generatedAt: Instant?,
    val license: String,
    val sourceUrl: String,
) {
    companion object {
        const val PROVIDER = "PrayerTime.info"
        const val SOURCE_URL = "https://prayertime.info/api/belgium/brussels.json"
        const val LICENSE = "CC BY 4.0"
        const val PROFILE_ID = "prayertime-info-brussels"

        fun empty(method: String = "") = PrayerSourceMetadata(
            provider = PROVIDER,
            method = method,
            authority = "",
            madhab = "",
            timezone = "Europe/Brussels",
            generatedAt = null,
            license = LICENSE,
            sourceUrl = SOURCE_URL,
        )
    }
}
