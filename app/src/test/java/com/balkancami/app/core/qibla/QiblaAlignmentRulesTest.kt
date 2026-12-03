package com.balkancami.app.core.qibla

import android.hardware.SensorManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Alignment gate: a confident direction must require a good fix, a good sensor and a flat phone. */
class QiblaAlignmentRulesTest {

    private fun conditions(
        hasBearing: Boolean = true,
        hasLocation: Boolean = true,
        age: Long? = 60_000,
        accuracyMeters: Float? = 20f,
        heading: Float? = 120f,
        sensorAccuracy: Int = SensorManager.SENSOR_STATUS_ACCURACY_HIGH,
        needsCalibration: Boolean = false,
        tilt: Float = 0f,
        interference: Boolean = false,
    ) = QiblaConditions(
        hasBearing = hasBearing,
        hasLocation = hasLocation,
        locationAgeMillis = age,
        locationAccuracyMeters = accuracyMeters,
        heading = heading,
        sensorAccuracy = sensorAccuracy,
        needsCalibration = needsCalibration,
        tiltDegrees = tilt,
        magneticInterference = interference,
    )

    @Test
    fun `a fresh accurate fix with a reliable flat sensor passes`() {
        assertEquals(QiblaBlockReason.NONE, QiblaAlignmentRules.blockReason(conditions()))
    }

    @Test
    fun `an old fix blocks alignment`() {
        assertEquals(
            QiblaBlockReason.STALE_LOCATION,
            QiblaAlignmentRules.blockReason(
                conditions(age = QiblaAlignmentRules.MAX_LOCATION_AGE_MILLIS + 1),
            ),
        )
    }

    @Test
    fun `a fix without monotonic age is never trusted`() {
        assertEquals(
            QiblaBlockReason.STALE_LOCATION,
            QiblaAlignmentRules.blockReason(conditions(age = null)),
        )
    }

    @Test
    fun `a kilometre-wide fix blocks alignment`() {
        assertEquals(
            QiblaBlockReason.IMPRECISE_LOCATION,
            QiblaAlignmentRules.blockReason(conditions(accuracyMeters = 6_000f)),
        )
    }

    @Test
    fun `a tilted phone blocks alignment`() {
        assertEquals(
            QiblaBlockReason.DEVICE_TILTED,
            QiblaAlignmentRules.blockReason(conditions(tilt = 40f)),
        )
    }

    @Test
    fun `magnetic interference blocks alignment even at high sensor accuracy`() {
        assertEquals(
            QiblaBlockReason.MAGNETIC_INTERFERENCE,
            QiblaAlignmentRules.blockReason(conditions(interference = true)),
        )
    }

    @Test
    fun `low sensor accuracy and pending calibration block alignment`() {
        assertEquals(
            QiblaBlockReason.CALIBRATION_NEEDED,
            QiblaAlignmentRules.blockReason(conditions(needsCalibration = true)),
        )
        assertEquals(
            QiblaBlockReason.SENSOR_UNRELIABLE,
            QiblaAlignmentRules.blockReason(
                conditions(sensorAccuracy = SensorManager.SENSOR_STATUS_ACCURACY_LOW),
            ),
        )
        assertEquals(
            QiblaBlockReason.NO_HEADING,
            QiblaAlignmentRules.blockReason(conditions(heading = null)),
        )
    }

    @Test
    fun `undefined bearing takes precedence over location state`() {
        assertEquals(
            QiblaBlockReason.BEARING_UNDEFINED,
            QiblaAlignmentRules.blockReason(
                conditions(hasBearing = false, hasLocation = false, age = null),
            ),
        )
    }

    @Test
    fun `monotonic age ignores a wall-clock jump`() {
        val now = 1_000_000_000_000L
        assertEquals(60_000L, QiblaAlignmentRules.ageMillis(now - 60_000_000_000L, now))
        assertNull(QiblaAlignmentRules.ageMillis(0L, now))
        assertEquals(0L, QiblaAlignmentRules.ageMillis(now + 5, now))
    }

    @Test
    fun `zero coordinates are a real location and produce a bearing`() {
        assertTrue(QiblaCalculator.isValidCoordinate(0.0, 0.0))
        assertNotNull(QiblaCalculator.bearingToKaaba(0.0, 0.0))
        assertFalse(QiblaCalculator.isValidCoordinate(Double.NaN, 0.0))
        assertFalse(QiblaCalculator.isValidCoordinate(91.0, 0.0))
    }

    @Test
    fun `poles are handled and the antipode has no direction`() {
        assertNotNull(QiblaCalculator.bearingToKaaba(90.0, 0.0))
        assertNotNull(QiblaCalculator.bearingToKaaba(-90.0, 0.0))
        // The antipode of the Kaaba: every direction is equally valid, so none is claimed.
        assertNull(QiblaCalculator.bearingToKaaba(-21.4225, -140.1738))
    }
}
