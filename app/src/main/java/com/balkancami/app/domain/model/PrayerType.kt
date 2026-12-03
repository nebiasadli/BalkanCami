package com.balkancami.app.domain.model

/**
 * The six daily time entries shown on the home screen.
 *
 * [FAJR] and [IMSAK] are deliberately kept apart: the PrayerTime.info response contains both,
 * the home screen shows the traditional "İmsak / Sabah" card, but the Fajr adhan alarm is
 * always scheduled from the Fajr value.
 *
 * [SUNRISE] is not a prayer: it must never trigger the full adhan.
 */
enum class PrayerType(
    val apiKey: String,
    val isFardPrayer: Boolean,
) {
    FAJR("Fajr", true),
    SUNRISE("Sunrise", false),
    DHUHR("Dhuhr", true),
    ASR("Asr", true),
    MAGHRIB("Maghrib", true),
    ISHA("Isha", true),
    ;

    /** Stable alphabetical order used for display and next-prayer resolution. */
    companion object {
        val ordered: List<PrayerType> = listOf(FAJR, SUNRISE, DHUHR, ASR, MAGHRIB, ISHA)

        fun fromApiKey(key: String): PrayerType? = entries.firstOrNull {
            it.apiKey.equals(key.trim(), ignoreCase = true)
        }

        fun fromNameOrNull(name: String?): PrayerType? = name?.let { value ->
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) }
        }
    }
}

/** Identifies where a prayer day entry came from. */
enum class PrayerDataSource {
    PRAYER_TIME_INFO,
    CACHED,
    APPROVED_MOSQUE_CALENDAR,
    NONE,
}

/** Notification event kinds, also used to derive stable alarm request codes. */
enum class NotificationEventType {
    PRAYER_TIME,
    PRE_REMINDER,
    TEST,
}
