package com.balkancami.app.core.qibla

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QiblaCalculatorTest {

    @Test
    fun `bearing from Brussels points south east`() {
        // Brussels 50.8503 N, 4.3517 E -> Kaaba. Published value is about 123 degrees.
        val bearing = QiblaCalculator.bearingToKaaba(50.8503, 4.3517)
        assertEquals(123.0, bearing!!, 1.0)
    }

    @Test
    fun `bearing is a true north bearing between 0 and 360`() {
        val bearing = QiblaCalculator.bearingToKaaba(50.8503, 4.3517)!!
        assertTrue(bearing in 0.0..360.0)
        assertTrue(bearing > 90.0 && bearing < 180.0)
    }

    /**
     * Independent references for a spread of countries. Values come from the great-circle formula
     * and are matched against published qibla directions (e.g. London ≈ 119°, New York ≈ 58°,
     * Tokyo ≈ 293°, Sydney ≈ 278°, Cape Town ≈ 23°).
     */
    @Test
    fun `bearing is computed from the real position in nine cities`() {
        val cities = listOf(
            City("Baku", 40.4093, 49.8671, 207.2),
            City("Istanbul", 41.0082, 28.9784, 151.6),
            City("Brussels", 50.8503, 4.3517, 123.5),
            City("London", 51.5074, -0.1278, 119.0),
            City("New York", 40.7128, -74.0060, 58.5),
            City("Tokyo", 35.6762, 139.6503, 293.0),
            City("Sydney", -33.8688, 151.2093, 277.5),
            City("Cape Town", -33.9249, 18.4241, 23.4),
            City("Mecca", 21.3891, 39.8579, 318.5),
        )
        cities.forEach { city ->
            val bearing = QiblaCalculator.bearingToKaaba(city.latitude, city.longitude)
            assertEquals("$city", city.expected, bearing!!, 1.0)
        }
    }

    @Test
    fun `different locations never produce the same bearing`() {
        val bearings = listOf(
            QiblaCalculator.bearingToKaaba(40.4093, 49.8671),
            QiblaCalculator.bearingToKaaba(41.0082, 28.9784),
            QiblaCalculator.bearingToKaaba(50.8503, 4.3517),
            QiblaCalculator.bearingToKaaba(51.5074, -0.1278),
            QiblaCalculator.bearingToKaaba(40.7128, -74.0060),
            QiblaCalculator.bearingToKaaba(35.6762, 139.6503),
            QiblaCalculator.bearingToKaaba(-33.8688, 151.2093),
            QiblaCalculator.bearingToKaaba(-33.9249, 18.4241),
        ).filterNotNull()
        assertEquals(bearings.size, bearings.distinct().size)
    }

    @Test
    fun `a point north of the Kaaba points south`() {
        val bearing = QiblaCalculator.bearingToKaaba(60.0, 39.8262)!!
        assertEquals(180.0, bearing, 0.5)
    }

    @Test
    fun `invalid coordinates return null`() {
        assertNull(QiblaCalculator.bearingToKaaba(91.0, 10.0))
        assertNull(QiblaCalculator.bearingToKaaba(10.0, 181.0))
        assertNull(QiblaCalculator.bearingToKaaba(Double.NaN, 10.0))
        // (0, 0) is the Gulf of Guinea, not a missing-fix sentinel: it has a real bearing.
        assertNotNull(QiblaCalculator.bearingToKaaba(0.0, 0.0))
    }

    @Test
    fun `negative degrees are normalised`() {
        assertEquals(350.0, QiblaCalculator.normalizeDegrees(-10.0), 0.0001)
        assertEquals(10.0, QiblaCalculator.normalizeDegrees(370.0), 0.0001)
        assertEquals(0.0, QiblaCalculator.normalizeDegrees(360.0), 0.0001)
    }

    @Test
    fun `shortest delta crosses north correctly`() {
        assertEquals(20.0, QiblaCalculator.shortestDelta(350.0, 10.0), 0.0001)
        assertEquals(-20.0, QiblaCalculator.shortestDelta(10.0, 350.0), 0.0001)
        assertEquals(0.0, QiblaCalculator.shortestDelta(45.0, 45.0), 0.0001)
    }

    @Test
    fun `alignment tolerance works across the zero boundary`() {
        assertTrue(QiblaCalculator.isAligned(358.0, 2.0, tolerance = 5.0))
        assertFalse(QiblaCalculator.isAligned(300.0, 2.0, tolerance = 5.0))
    }

    @Test
    fun `zero coordinates are valid while out-of-range values are not`() {
        assertTrue(QiblaCalculator.isValidCoordinate(50.8503, 4.3517))
        assertTrue(QiblaCalculator.isValidCoordinate(0.0, 0.0))
        assertFalse(QiblaCalculator.isValidCoordinate(90.1, 0.0))
        assertFalse(QiblaCalculator.isValidCoordinate(0.0, -180.1))
    }

    @Test
    fun `smoothing moves a short way across north instead of a full turn`() {
        var heading: Float? = 359.5f
        repeat(30) { heading = QiblaCalculator.smoothHeading(heading, 1.0f, alpha = 0.2f) }
        val result = heading!!
        // The filter converged next to 0°, not after travelling through 180°.
        assertTrue("unexpected heading $result", result < 5f || result > 355f)
        assertTrue(kotlin.math.abs(QiblaCalculator.shortestDelta(359.5, result.toDouble())) < 10.0)
    }

    @Test
    fun `smoothing damps sensor noise but still follows real turns`() {
        val noisy = QiblaCalculator.smoothHeading(100.0f, 104.0f, alpha = 0.2f)
        assertEquals(100.8, noisy.toDouble(), 0.01)
        var heading: Float? = 0f
        repeat(40) { heading = QiblaCalculator.smoothHeading(heading, 90f, alpha = 0.2f) }
        assertEquals(90.0, heading!!.toDouble(), 1.0)
    }

    @Test
    fun `first reading is normalised and nan input is ignored`() {
        assertEquals(350f, QiblaCalculator.smoothHeading(null, 350f), 0.001f)
        assertEquals(10f, QiblaCalculator.smoothHeading(null, 370f), 0.001f)
        assertEquals(20f, QiblaCalculator.smoothHeading(Float.NaN, 20f), 0.001f)
    }

    private data class City(
        val name: String,
        val latitude: Double,
        val longitude: Double,
        val expected: Double,
    ) {
        override fun toString(): String = "$name qibla bearing"
    }
}
