package com.balkancami.app.core.common

/** Raised when the API answers with a non-success status or code. */
class ApiException(
    val httpCode: Int? = null,
    val apiCode: Int? = null,
    message: String? = null,
    cause: Throwable? = null,
) : Exception(message ?: "API error (http=$httpCode api=$apiCode)", cause)

/** Raised when prayer data is missing, incomplete or chronologically impossible. */
class InvalidPrayerDataException(message: String) : Exception(message)

/** Raised when no local calendar exists and it could not be fetched. */
class NoPrayerDataException(message: String = "No prayer data available") : Exception(message)

/** Raised when a bundled sound resource is missing or unreadable. */
class AudioResourceException(message: String) : Exception(message)

/** Short user facing classification of failures, mapped to string resources in the UI. */
enum class PrayerError {
    OFFLINE,
    API_UNREACHABLE,
    API_ERROR,
    MALFORMED_RESPONSE,
    INVALID_DATA,
    CALENDAR_EXPIRED,
    NO_DATA,
    UNKNOWN,
}
