package com.balkancami.app.core.qibla

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Mathematical reference tests, independent of any sensor.
 *
 * Expected values were recomputed with the same great-circle formula and the PrayerTime.info
 * Kaaba coordinates (21.4225, 39.8262), with the ±0.2° tolerance required by the specification.
 */
class QiblaReferenceTest {

    private val tolerance = 0.2

    private fun assertBearing(lat: Double, lon: Double, expected: Double) {
        val actual = QiblaCalculator.bearingToKaaba(lat, lon) ?: error("bearing undefined")
        assertTrue("expected $expected, was $actual", kotlin.math.abs(actual - expected) <= tolerance)
        assertTrue(actual in 0.0..360.0)
    }

    @Test
    fun `seven reference cities match the great-circle bearing`() {
        assertBearing(40.4093, 49.8671, 207.1783)   // Baku
        assertBearing(50.8503, 4.3517, 123.4807)    // Brussels
        assertBearing(41.0082, 28.9784, 151.6206)   // Istanbul
        assertBearing(40.7128, -74.0060, 58.4817)   // New York
        assertBearing(35.6762, 139.6503, 292.9987)  // Tokyo
        assertBearing(-33.8688, 151.2093, 277.4996) // Sydney
        assertBearing(24.7136, 46.6753, 243.7979)   // Riyadh
    }

    @Test
    fun `different positions produce different bearings, not the brussels angle`() {
        val brussels = QiblaCalculator.bearingToKaaba(50.8503, 4.3517)!!
        val baku = QiblaCalculator.bearingToKaaba(40.4093, 49.8671)!!
        assertTrue(kotlin.math.abs(brussels - baku) > 80.0)
    }

    @Test
    fun `invalid coordinates have no bearing`() {
        assertNull(QiblaCalculator.bearingToKaaba(91.0, 0.0))
        assertNull(QiblaCalculator.bearingToKaaba(0.0, 181.0))
        assertNull(QiblaCalculator.bearingToKaaba(Double.NaN, 4.0))
        assertNotNull(QiblaCalculator.bearingToKaaba(0.0, 0.0))
    }

    @Test
    fun `kaaba itself and its antipode have no defined direction`() {
        assertNull(QiblaCalculator.bearingToKaaba(21.4225, 39.8262))
        assertNull(QiblaCalculator.bearingToKaaba(-21.4225, -140.1738))
    }

    // ---- Sensor math tests from the specification ----

    @Test
    fun `test 1 - qibla 120 with heading 90 is 30 degrees to the right`() {
        assertEquals(
            30.0,
            QiblaCalculator.relativeQibla(120.0, 90.0, 0.0),
            0.0001,
        )
    }

    @Test
    fun `test 2 - qibla equals heading gives zero`() {
        assertEquals(
            0.0,
            QiblaCalculator.relativeQibla(120.0, 120.0, 0.0),
            0.0001,
        )
        assertTrue(QiblaCalculator.isAligned(120.0, 120.0))
    }

    @Test
    fun `test 3 - qibla 120 with heading 150 is minus 30`() {
        assertEquals(-30.0, QiblaCalculator.shortestAngleDifference(120.0, 150.0), 0.0001)
        assertFalse(QiblaCalculator.isAligned(150.0, 120.0))
    }

    @Test
    fun `test 4 - target 1 from heading 359 is plus 2`() {
        assertEquals(2.0, QiblaCalculator.shortestAngleDifference(1.0, 359.0), 0.0001)
    }

    @Test
    fun `test 5 - target 359 from heading 1 is minus 2`() {
        assertEquals(-2.0, QiblaCalculator.shortestAngleDifference(359.0, 1.0), 0.0001)
    }

    @Test
    fun `test 6 - positive declination is added once`() {
        assertEquals(105.0, QiblaCalculator.trueHeading(100.0, 5.0), 0.0001)
    }

    @Test
    fun `test 7 - negative declination is added once`() {
        assertEquals(95.0, QiblaCalculator.trueHeading(100.0, -5.0), 0.0001)
    }

    @Test
    fun `alignment tolerance is three degrees`() {
        assertTrue(QiblaCalculator.isAligned(123.0, 120.0))
        assertTrue(QiblaCalculator.isAligned(117.0, 120.0))
        assertFalse(QiblaCalculator.isAligned(116.0, 120.0))
        assertTrue(QiblaCalculator.isAligned(0.5, 359.5))
    }

    @Test
    fun `unreliable accuracy never counts as aligned`() {
        assertFalse(QiblaCalculator.isHeadingReliable(0))
        assertFalse(QiblaCalculator.isHeadingReliable(1))
        assertTrue(QiblaCalculator.isHeadingReliable(2))
        assertTrue(QiblaCalculator.isHeadingReliable(3))
    }

    @Test
    fun `normalisation stays in range`() {
        assertEquals(350.0, QiblaCalculator.normalizeDegrees(-10.0), 0.0001)
        assertEquals(10.0, QiblaCalculator.normalizeDegrees(370.0), 0.0001)
        assertEquals(0.0, QiblaCalculator.normalizeDegrees(720.0), 0.0001)
    }

    @Test
    fun `smoothing never takes the long way across 359 to 1`() {
        val smoothed = QiblaCalculator.smoothHeading(359.5f, 0.5f, alpha = 0.5f)
        assertTrue(smoothed > 359.0f || smoothed < 1.0f)
    }
}
