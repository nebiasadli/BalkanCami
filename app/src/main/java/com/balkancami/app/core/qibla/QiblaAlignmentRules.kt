package com.balkancami.app.core.qibla

import android.hardware.SensorManager

/**
 * Why a precise "you are facing the qibla" claim must not be shown.
 *
 * A compass that looks sure while the fix is an hour old, the phone is upright in a pocket or a
 * speaker magnet is nearby is worse than an honest "not yet". Every condition below is checked
 * before [com.balkancami.app.presentation.qibla.QiblaUiState.aligned] can become true.
 */
enum class QiblaBlockReason {
    NONE,
    BEARING_UNDEFINED,
    NO_LOCATION,
    STALE_LOCATION,
    IMPRECISE_LOCATION,
    NO_HEADING,
    SENSOR_UNRELIABLE,
    CALIBRATION_NEEDED,
    DEVICE_TILTED,
    MAGNETIC_INTERFERENCE,
}

/** Everything the alignment gate needs, independent of Android framework state. */
data class QiblaConditions(
    val hasBearing: Boolean,
    val hasLocation: Boolean,
    val locationAgeMillis: Long?,
    val locationAccuracyMeters: Float?,
    val heading: Float?,
    val sensorAccuracy: Int,
    val needsCalibration: Boolean,
    val tiltDegrees: Float,
    val magneticInterference: Boolean,
)

/**
 * Pure, unit-tested alignment policy.
 *
 * Location and sensor reliability are evaluated together: even an excellent heading cannot be
 * trusted when the coordinates behind the bearing are stale or kilometres off.
 */
object QiblaAlignmentRules {

    /** Older fixes are not used for a precise claim; the UI asks for a new fix instead. */
    const val MAX_LOCATION_AGE_MILLIS = 10 * 60 * 1000L

    /** A fix worse than 5 km can shift the bearing noticeably; treat it as imprecise. */
    const val MAX_LOCATION_ACCURACY_METERS = 5_000f

    /** Holding the phone roughly flat keeps the horizontal heading meaningful. */
    const val MAX_TILT_DEGREES = 12f

    const val MIN_SENSOR_ACCURACY = SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM

    fun blockReason(conditions: QiblaConditions): QiblaBlockReason = when {
        !conditions.hasBearing -> QiblaBlockReason.BEARING_UNDEFINED
        !conditions.hasLocation -> QiblaBlockReason.NO_LOCATION
        conditions.locationAgeMillis == null ||
            conditions.locationAgeMillis > MAX_LOCATION_AGE_MILLIS ->
            QiblaBlockReason.STALE_LOCATION
        conditions.locationAccuracyMeters != null &&
            conditions.locationAccuracyMeters > MAX_LOCATION_ACCURACY_METERS ->
            QiblaBlockReason.IMPRECISE_LOCATION
        conditions.heading == null || conditions.heading.isNaN() -> QiblaBlockReason.NO_HEADING
        conditions.magneticInterference -> QiblaBlockReason.MAGNETIC_INTERFERENCE
        conditions.needsCalibration -> QiblaBlockReason.CALIBRATION_NEEDED
        conditions.sensorAccuracy < MIN_SENSOR_ACCURACY -> QiblaBlockReason.SENSOR_UNRELIABLE
        conditions.tiltDegrees > MAX_TILT_DEGREES -> QiblaBlockReason.DEVICE_TILTED
        else -> QiblaBlockReason.NONE
    }

    /** True only when every reliability condition holds; the bearing check is done by the caller. */
    fun isReliable(conditions: QiblaConditions): Boolean =
        blockReason(conditions) == QiblaBlockReason.NONE

    /**
     * Age of a fix from the monotonic clock. Wall-clock time can jump (time zone change, manual
     * change, NTP correction), so it must never decide whether a location is fresh.
     */
    fun ageMillis(
        fixElapsedRealtimeNanos: Long,
        nowElapsedRealtimeNanos: Long,
    ): Long? {
        if (fixElapsedRealtimeNanos <= 0L || nowElapsedRealtimeNanos <= 0L) return null
        return ((nowElapsedRealtimeNanos - fixElapsedRealtimeNanos) / 1_000_000L)
            .coerceAtLeast(0L)
    }
}
