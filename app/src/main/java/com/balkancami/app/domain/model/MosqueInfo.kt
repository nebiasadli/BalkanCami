package com.balkancami.app.domain.model

/** Fixed corporate information of the mosque, stored locally and never fetched. */
object MosqueInfo {
    const val NAME = "Balkan Cami"
    const val LOCATION_NAME = "IHB Balkan camii (Mosquée Balkan)"
    const val CITY = "Brüksel"

    // Address and country are UI strings, not constants: they must follow the selected language
    // (Turkish "Belçika", English "Belgium", Dutch "België", ...). See R.string.mosque_address
    // and R.string.mosque_city. Prayer times are always requested for Brussels/Belgium.
    const val CONTACT_NAME = "Samed Ali"
    const val PHONE = "+32 465 31 57 47"
    const val PHONE_URI = "tel:+32465315747"
    const val EMAIL = ""
    const val FACEBOOK_URL =
        "https://www.facebook.com/p/Balkan-Camii-Br%C3%BCksel-100088432262080/?locale=tr_TR"
    const val TIKTOK_URL = "https://www.tiktok.com/@balkan.camii.bruks?_r=1&_t=ZN-9BoKbCidpvq"
    const val DEVELOPER = "Nebi Asadli"
    const val PUBLISHER = "Balkan Cami"
    const val COPYRIGHT = "© 2026 Balkan Cami"

    /** Brussels centre, used for the mosque address and the fixed prayer time endpoint only. */
    const val LATITUDE = 50.8503
    const val LONGITUDE = 4.3517
    const val TIMEZONE = "Europe/Brussels"

    /** Opens a geo: intent first, HTTPS map as fallback. */
    fun mapUri(): String = "geo:0,0?q=$LATITUDE,$LONGITUDE(${NAME})"

    fun mapWebUri(): String =
        "https://www.google.com/maps/search/?api=1&query=$LATITUDE,$LONGITUDE"
}

/**
 * Kaaba coordinates, used by the qibla engine.
 *
 * Same reference point as the PrayerTime.info qibla detector; never used for prayer times.
 */
object Kaaba {
    const val LATITUDE = 21.4225
    const val LONGITUDE = 39.8262
}
