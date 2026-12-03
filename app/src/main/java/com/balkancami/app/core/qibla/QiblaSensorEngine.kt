package com.balkancami.app.core.qibla

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.Surface
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** One compass observation. */
data class CompassReading(
    val headingDegrees: Float? = null,
    val accuracy: Int = SensorManager.SENSOR_STATUS_NO_CONTACT,
    val hasSensor: Boolean = true,
    val needsCalibration: Boolean = false,
    /** 0 means the phone lies flat; large values mean it is upright and the heading is less useful. */
    val tiltDegrees: Float = 0f,
    /** Measured field strength when a magnetometer is present; used to spot nearby magnets. */
    val magneticFieldMicroTesla: Float? = null,
    /** True when the measured field is far outside the Earth's 25–65 µT range. */
    val magneticInterference: Boolean = false,
)

/**
 * Compass source driven only by the device's own sensors.
 *
 * Sensor preference: TYPE_ROTATION_VECTOR (fused, does not need a location fix), then
 * TYPE_GEOMAGNETIC_ROTATION_VECTOR, then accelerometer + magnetometer. The rotation matrix is
 * remapped to the display rotation that the screen reports, so the heading is correct in
 * landscape as well as in portrait (an application context cannot read the display rotation,
 * which is why the screen supplies it).
 *
 * Sensor azimuth is magnetic; [GeomagneticField] converts it to true north at the real fix, and
 * the declination is added exactly once. The heading is low-pass filtered on the shortest angular
 * path, so the needle does not tremble and never spins a full turn across 359° -> 0°.
 *
 * The engine is started and stopped with the screen's lifecycle, so no sensor stays registered in
 * the background.
 */
@Singleton
class QiblaSensorEngine @Inject constructor(
    @ApplicationContext private val context: Context,
) : SensorEventListener {

    private val sensorManager: SensorManager? =
        context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager

    private val rotationSensor: Sensor? =
        sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)

    private val geomagneticRotationSensor: Sensor? =
        sensorManager?.getDefaultSensor(Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR)

    private val accelerometer: Sensor? =
        sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

    private val magnetometer: Sensor? =
        sensorManager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

    private val mutableReading = MutableStateFlow(CompassReading(hasSensor = hasSensor()))
    val reading: StateFlow<CompassReading> = mutableReading.asStateFlow()

    private var latitude: Double? = null
    private var longitude: Double? = null
    private var altitudeMeters: Double = 0.0

    @Volatile
    private var displayRotation: Int = Surface.ROTATION_0

    private val rotationMatrix = FloatArray(9)
    private val remappedMatrix = FloatArray(9)
    private val orientation = FloatArray(3)
    private val gravity = FloatArray(3)
    private val geomagnetic = FloatArray(3)
    private var hasGravity = false
    private var hasGeomagnetic = false
    private var listening = false
    private var usesVectorFallback = false

    private var declination: Double = 0.0
    private var declinationKey: Triple<Double, Double, Double>? = null
    private var declinationComputedAt = 0L

    fun hasSensor(): Boolean = rotationSensor != null ||
        geomagneticRotationSensor != null ||
        (accelerometer != null && magnetometer != null)

    fun setLocation(latitude: Double?, longitude: Double?, altitudeMeters: Double = 0.0) {
        val changed = this.latitude != latitude || this.longitude != longitude
        this.latitude = latitude
        this.longitude = longitude
        this.altitudeMeters = altitudeMeters
        if (changed) {
            // A new position means a new declination; the cached value must not be reused.
            declinationKey = null
            resetHeading()
        }
    }

    /** Called by the screen whenever the display rotation changes (portrait, landscape, ...). */
    fun setDisplayRotation(rotation: Int) {
        displayRotation = rotation
    }

    /** Clears the filter so a fresh screen never animates from a stale heading. */
    fun resetHeading() {
        val previous = mutableReading.value
        if (previous.headingDegrees != null) {
            mutableReading.value = previous.copy(headingDegrees = null)
        }
    }

    /** Idempotent: repeated resume calls never register a second listener. */
    fun start() {
        if (listening) return
        val manager = sensorManager ?: return
        listening = true
        resetHeading()
        val delay = SensorManager.SENSOR_DELAY_UI
        usesVectorFallback = rotationSensor == null && geomagneticRotationSensor == null
        when {
            rotationSensor != null -> manager.registerListener(this, rotationSensor, delay)
            geomagneticRotationSensor != null ->
                manager.registerListener(this, geomagneticRotationSensor, delay)
            accelerometer != null && magnetometer != null -> {
                manager.registerListener(this, accelerometer, delay)
                manager.registerListener(this, magnetometer, delay)
            }
        }
        // The magnetometer is also watched alongside a fused sensor purely to detect stray
        // magnetic fields (speakers, magnetic mounts, laptop lids). When it is the heading source
        // this is already registered above, and registering twice would deliver duplicate events.
        if (!usesVectorFallback && magnetometer != null) {
            manager.registerListener(this, magnetometer, delay)
        }
    }

    /** Idempotent: every listener is removed and no state survives a backgrounded screen. */
    fun stop() {
        if (!listening) return
        listening = false
        sensorManager?.unregisterListener(this)
        hasGravity = false
        hasGeomagnetic = false
        usesVectorFallback = false
        resetHeading()
        mutableReading.value = mutableReading.value.copy(tiltDegrees = 0f)
    }

    override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
            Sensor.TYPE_ROTATION_VECTOR,
            Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR,
            -> {
                SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                publishHeading()
            }

            Sensor.TYPE_ACCELEROMETER -> {
                System.arraycopy(event.values, 0, gravity, 0, 3)
                hasGravity = true
                if (hasGeomagnetic) publishFromVectors()
            }

            Sensor.TYPE_MAGNETIC_FIELD -> {
                System.arraycopy(event.values, 0, geomagnetic, 0, 3)
                hasGeomagnetic = true
                publishMagneticField()
                if (usesVectorFallback && hasGravity) publishFromVectors()
            }
        }
    }

    private fun publishFromVectors() {
        val matrixReady = SensorManager.getRotationMatrix(
            rotationMatrix,
            null,
            gravity,
            geomagnetic,
        )
        if (matrixReady) publishHeading()
    }

    private fun publishHeading() {
        remapToDisplay()
        SensorManager.getOrientation(rotationMatrix, orientation)
        val magneticAzimuth = Math.toDegrees(orientation[0].toDouble())
        val trueHeading = QiblaCalculator.normalizeDegrees(
            QiblaCalculator.trueHeading(magneticAzimuth, declinationDegrees())
        )
        val previous = mutableReading.value
        val smoothed = QiblaCalculator.smoothHeading(
            previous = previous.headingDegrees,
            next = trueHeading.toFloat(),
        )
        val tilt = Math.toDegrees(
            kotlin.math.hypot(orientation[1].toDouble(), orientation[2].toDouble())
        ).toFloat()
        mutableReading.value = previous.copy(
            headingDegrees = smoothed,
            hasSensor = true,
            tiltDegrees = tilt.coerceIn(0f, 180f),
        )
    }

    /**
     * Field strength is checked against the Earth's normal range. A field far outside it (a speaker,
     * a magnetic holder, a laptop hinge) invalidates the heading even when the sensor claims high
     * accuracy, because the sensor is measuring the nearby magnet, not the planet.
     */
    private fun publishMagneticField() {
        val magnitude = kotlin.math.sqrt(
            (geomagnetic[0] * geomagnetic[0] +
                geomagnetic[1] * geomagnetic[1] +
                geomagnetic[2] * geomagnetic[2]).toDouble()
        ).toFloat()
        val interference = magnitude < MIN_FIELD_MICROTESLA || magnitude > MAX_FIELD_MICROTESLA
        val previous = mutableReading.value
        mutableReading.value = previous.copy(
            magneticFieldMicroTesla = magnitude,
            magneticInterference = interference,
        )
    }

    /**
     * Sensor axes are fixed to the device body; the screen rotates around them. Without this the
     * compass reads 90° off in landscape. Remapping keeps "up" on the screen as "forward".
     */
    private fun remapToDisplay() {
        val rotation = displayRotation
        if (rotation == Surface.ROTATION_0) return
        val (axisX, axisY) = when (rotation) {
            Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
            Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
            Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
            else -> return
        }
        if (SensorManager.remapCoordinateSystem(rotationMatrix, axisX, axisY, remappedMatrix)) {
            System.arraycopy(remappedMatrix, 0, rotationMatrix, 0, 9)
        }
    }

    /**
     * Declination at the current fix, cached for ten minutes and recomputed whenever the position
     * changes. Without a fix it stays 0, which leaves the heading magnetic — the numeric bearing
     * is still computed from the real coordinates, and the fix normally arrives before the user
     * has turned the phone.
     */
    private fun declinationDegrees(): Double {
        val lat = latitude ?: return 0.0
        val lon = longitude ?: return 0.0
        val key = Triple(lat, lon, altitudeMeters)
        val now = System.currentTimeMillis()
        if (declinationKey == key && now - declinationComputedAt < DECLINATION_TTL_MILLIS) {
            return declination
        }
        declination = runCatching {
            GeomagneticField(
                lat.toFloat(),
                lon.toFloat(),
                altitudeMeters.toFloat(),
                now,
            ).declination.toDouble()
        }.getOrDefault(0.0)
        declinationKey = key
        declinationComputedAt = now
        return declination
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        val previous = mutableReading.value
        mutableReading.value = previous.copy(
            accuracy = accuracy,
            needsCalibration = accuracy == SensorManager.SENSOR_STATUS_UNRELIABLE ||
                accuracy == SensorManager.SENSOR_STATUS_ACCURACY_LOW,
        )
    }

    private companion object {
        const val DECLINATION_TTL_MILLIS = 10 * 60 * 1000L
        const val MIN_FIELD_MICROTESLA = 20f
        const val MAX_FIELD_MICROTESLA = 80f
    }
}
