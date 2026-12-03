package com.balkancami.app.core.network

/**
 * Central configuration for the PrayerTime.info provider.
 *
 * Prayer times are always the fixed Brussels calendar: the endpoint never depends on the device
 * location, SIM, language or time zone. The qibla compass has its own, completely independent
 * location source and never reads anything from here.
 */
object PrayerApiConfig {

    const val BASE_URL = "https://prayertime.info/"

    /** Country and city slugs are stable identifiers, unlike the translated display names. */
    const val COUNTRY_SLUG = "belgium"
    const val CITY_SLUG = "brussels"
    const val BRUSSELS_PATH = "api/$COUNTRY_SLUG/$CITY_SLUG.json"
    const val BRUSSELS_URL = BASE_URL + BRUSSELS_PATH

    const val TIMEZONE = "Europe/Brussels"

    const val PROVIDER_NAME = "PrayerTime.info"
    const val LICENSE_NAME = "CC BY 4.0"
    const val LICENSE_URL = "https://creativecommons.org/licenses/by/4.0/"
    const val DOCS_URL = "https://prayertime.info/en/developers/api/"

    /** Not an official mosque calendar: the UI states this wherever the source is shown. */
    const val OFFICIAL_MOSQUE_CALENDAR = false
}
