package com.balkancami.app.core.qibla

import com.balkancami.app.domain.model.Kaaba
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Great-circle initial bearing towards the Kaaba, exactly the method the PrayerTime.info qibla
 * detector uses.
 *
 * The result is a true-north bearing in degrees clockwise from north. Magnetic declination is
 * applied separately to the device sensor reading, never baked into this value, and it is never
 * taken from the Brussels prayer time payload.
 */
object QiblaCalculator {

    /** Documented alignment window; a mathematical threshold, not a sensor accuracy claim. */
    const val ALIGNMENT_TOLERANCE_DEGREES = 3.0

    /**
     * Returns the true bearing to the Kaaba, or null when it is mathematically undefined
     * (invalid coordinates, the exact Kaaba position, or an antipodal point).
     */
    fun bearingToKaaba(latitude: Double, longitude: Double): Double? {
        if (!isValidCoordinate(latitude, longitude)) return null
        val lat1 = Math.toRadians(latitude)
        val lat2 = Math.toRadians(Kaaba.LATITUDE)
        val deltaLon = Math.toRadians(Kaaba.LONGITUDE - longitude)

        val y = sin(deltaLon) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(deltaLon)

        // At the Kaaba itself, or at its antipode, every direction is equally valid.
        if (hypot(x, y) < 1e-12) return null
        return normalizeDegrees(Math.toDegrees(atan2(y, x)))
    }

    fun normalizeDegrees(degrees: Double): Double {
        if (!degrees.isFinite()) return 0.0
        val mod = degrees % 360.0
        return if (mod < 0) mod + 360.0 else mod
    }

    /** Signed shortest rotation from [from] to [to], in −180..180. */
    fun shortestDelta(from: Double, to: Double): Double {
        var delta = normalizeDegrees(to) - normalizeDegrees(from)
        if (delta > 180.0) delta -= 360.0
        if (delta < -180.0) delta += 360.0
        return delta
    }

    /** Shortest signed rotation from the device heading to the target, in −180..180. */
    fun shortestAngleDifference(target: Double, current: Double): Double =
        shortestDelta(from = current, to = target)

    /**
     * Magnetic sensor heading corrected to true north.
     *
     * `GeomagneticField.declination` is positive east of true north, so it is added exactly once.
     * The fused rotation vector already reports magnetic north; applying the declination a second
     * time is the classic compass error this function exists to prevent.
     */
    fun trueHeading(magneticHeading: Double, declination: Double): Double =
        normalizeDegrees(magneticHeading + declination)

    /**
     * Screen-relative qibla angle: 0 means the top of the phone points at the Kaaba.
     * Positive values rotate clockwise.
     */
    fun relativeQibla(qiblaBearing: Double, magneticHeading: Double, declination: Double): Double =
        normalizeDegrees(qiblaBearing - trueHeading(magneticHeading, declination))

    /**
     * Latitude 0 / longitude 0 is a real point in the Gulf of Guinea, not a "missing fix"
     * sentinel, so it is accepted like any other coordinate. NaN, infinities and out-of-range
     * values are rejected.
     */
    fun isValidCoordinate(latitude: Double, longitude: Double): Boolean =
        latitude.isFinite() &&
            longitude.isFinite() &&
            latitude in -90.0..90.0 &&
            longitude in -180.0..180.0

    /** True when the device is pointing at the qibla within [tolerance]. */
    fun isAligned(
        deviceHeading: Double,
        qiblaBearing: Double,
        tolerance: Double = ALIGNMENT_TOLERANCE_DEGREES,
    ): Boolean = abs(shortestDelta(deviceHeading, qiblaBearing)) <= tolerance

    /** Maps a sensor accuracy constant to a reliability flag used by the UI. */
    fun isHeadingReliable(accuracy: Int): Boolean =
        accuracy >= android.hardware.SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM

    /**
     * Low-pass filter for the compass heading.
     *
     * The filter runs on the shortest angular delta, so crossing 359° -> 0° never spins the dial
     * the long way round, and small sensor noise is damped without freezing the response to a real
     * turn. [alpha] is the share of the new reading: 0.2 follows a turn in roughly half a second.
     */
    fun smoothHeading(previous: Float?, next: Float, alpha: Float = 0.2f): Float {
        if (previous == null || previous.isNaN()) return normalizeDegrees(next.toDouble()).toFloat()
        val weight = alpha.coerceIn(0.05f, 1f)
        val delta = shortestDelta(previous.toDouble(), next.toDouble())
        return normalizeDegrees(previous + delta * weight).toFloat()
    }
}
