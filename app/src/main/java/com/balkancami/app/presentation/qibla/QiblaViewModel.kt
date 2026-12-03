package com.balkancami.app.presentation.qibla

import android.content.Context
import android.location.Location
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.balkancami.app.core.qibla.CompassReading
import com.balkancami.app.core.qibla.LocationProvider
import com.balkancami.app.core.qibla.QiblaAlignmentRules
import com.balkancami.app.core.qibla.QiblaBlockReason
import com.balkancami.app.core.qibla.QiblaCalculator
import com.balkancami.app.core.qibla.QiblaConditions
import com.balkancami.app.core.qibla.QiblaSensorEngine
import com.balkancami.app.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class QiblaUiState(
    val latitude: Double? = null,
    val longitude: Double? = null,
    val qiblaBearing: Double? = null,
    val heading: Float? = null,
    val accuracy: Int = 0,
    val accuracyMeters: Float? = null,
    val locationAgeMillis: Long? = null,
    val coarseLocation: Boolean = false,
    val needsCalibration: Boolean = false,
    val hasSensor: Boolean = true,
    val bearingUndefined: Boolean = false,
    val permissionDenied: Boolean = false,
    val locationServicesDisabled: Boolean = false,
    val locationUnavailable: Boolean = false,
    val locating: Boolean = false,
    val vibrationEnabled: Boolean = true,
    val tiltDegrees: Float = 0f,
    val magneticFieldMicroTesla: Float? = null,
    val magneticInterference: Boolean = false,
    val blockReason: QiblaBlockReason = QiblaBlockReason.NO_LOCATION,
) {
    /**
     * Alignment is claimed only when a live heading exists, the magnetometer reports at least
     * medium accuracy, the phone is held reasonably flat, no stray magnetic field is detected and
     * the coordinates behind the bearing are recent and accurate enough.
     */
    val aligned: Boolean
        get() {
            if (blockReason != QiblaBlockReason.NONE) return false
            val headingValue = heading ?: return false
            val bearing = qiblaBearing ?: return false
            return QiblaCalculator.isAligned(headingValue.toDouble(), bearing)
        }

    val rotationDegrees: Float
        get() {
            val headingValue = heading ?: return 0f
            val bearing = qiblaBearing ?: return 0f
            return QiblaCalculator.shortestDelta(headingValue.toDouble(), bearing).toFloat()
        }

    val hasLocation: Boolean get() = latitude != null && longitude != null

    val locationStale: Boolean get() = blockReason == QiblaBlockReason.STALE_LOCATION
}

/**
 * Qibla compass driven exclusively by the device's real position.
 *
 * There is deliberately no Brussels / Belgium fallback: without a permission or a fix the screen
 * explains the problem instead of showing a made-up direction. Prayer times remain bound to
 * Brussels in their own engine and are never affected by this location.
 *
 * While the screen is visible the position is kept current from continuous provider updates and a
 * periodic freshness check. When the screen leaves the foreground every sensor and location
 * listener is released.
 */
@HiltViewModel
class QiblaViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val sensorEngine: QiblaSensorEngine,
    private val locationProvider: LocationProvider,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private val mutableState = MutableStateFlow(QiblaUiState())
    val state: StateFlow<QiblaUiState> = mutableState.asStateFlow()

    private var lastAligned = false
    private var updatesJob: Job? = null
    private var freshnessJob: Job? = null
    private var locatingJob: Job? = null
    private var screenActive = false

    init {
        viewModelScope.launch {
            val settings = settingsRepository.currentSettings()
            mutableState.value = mutableState.value.copy(
                vibrationEnabled = settings.qiblaVibrationEnabled,
            )
        }
        viewModelScope.launch {
            sensorEngine.reading.collect { reading -> applyReading(reading) }
        }
    }

    /** Called when the screen becomes visible. Safe to call repeatedly. */
    fun startSensors() {
        screenActive = true
        sensorEngine.start()
        mutableState.value = mutableState.value.copy(hasSensor = sensorEngine.hasSensor())
        startLocationUpdates()
        startFreshnessTicker()
        refreshLocation()
    }

    /** The display rotation cannot be read from an application context, so the screen supplies it. */
    fun setDisplayRotation(rotation: Int) {
        sensorEngine.setDisplayRotation(rotation)
    }

    /** Called when the screen is paused or disposed: nothing keeps listening in the background. */
    fun stopSensors() {
        screenActive = false
        sensorEngine.stop()
        updatesJob?.cancel()
        updatesJob = null
        freshnessJob?.cancel()
        freshnessJob = null
        locatingJob?.cancel()
        locatingJob = null
    }

    /** Called when the screen is resumed: the user may have moved or changed permissions. */
    fun onResume() {
        if (!screenActive) {
            startSensors()
        } else {
            refreshLocation()
        }
    }

    /** Re-reads the permission state and asks for a fresh fix with retries. */
    fun refreshLocation() {
        if (locatingJob?.isActive == true) return
        locatingJob = viewModelScope.launch {
            if (!locationProvider.hasPermission()) {
                mutableState.value = mutableState.value.copy(
                    locating = false,
                    permissionDenied = true,
                    locationServicesDisabled = false,
                    locationUnavailable = false,
                    qiblaBearing = null,
                    bearingUndefined = false,
                    blockReason = QiblaBlockReason.NO_LOCATION,
                    locationAgeMillis = null,
                )
                return@launch
            }
            if (!locationProvider.isLocationEnabled()) {
                mutableState.value = mutableState.value.copy(
                    locating = false,
                    permissionDenied = false,
                    locationServicesDisabled = true,
                    locationUnavailable = true,
                    qiblaBearing = null,
                    bearingUndefined = false,
                    blockReason = QiblaBlockReason.NO_LOCATION,
                    locationAgeMillis = null,
                )
                return@launch
            }
            mutableState.value = mutableState.value.copy(
                locating = true,
                permissionDenied = false,
                locationServicesDisabled = false,
                locationUnavailable = false,
                coarseLocation = locationProvider.hasCoarseOnly(),
            )
            val location = locationProvider.currentLocation()
            locatingJob = null
            if (location == null) {
                mutableState.value = mutableState.value.copy(
                    locating = false,
                    locationUnavailable = true,
                    qiblaBearing = null,
                    bearingUndefined = false,
                    blockReason = QiblaBlockReason.NO_LOCATION,
                    locationAgeMillis = null,
                )
                return@launch
            }
            applyLocation(location, force = true)
            mutableState.value = mutableState.value.copy(locating = false, locationUnavailable = false)
        }
    }

    fun openLocationSettings() {
        runCatching { context.startActivity(locationProvider.locationSettingsIntent()) }
    }

    fun setVibrationEnabled(enabled: Boolean) {
        mutableState.value = mutableState.value.copy(vibrationEnabled = enabled)
        viewModelScope.launch { settingsRepository.setQiblaVibrationEnabled(enabled) }
    }

    private fun startLocationUpdates() {
        if (updatesJob?.isActive == true) return
        updatesJob = viewModelScope.launch {
            locationProvider.locationUpdates().collect { location ->
                applyLocation(location, force = false)
            }
        }
    }

    /**
     * Keeps the "location age" label honest even when no new fix arrives: after ten minutes the
     * alignment claim is withdrawn instead of trusting an old coordinate.
     */
    private fun startFreshnessTicker() {
        if (freshnessJob?.isActive == true) return
        freshnessJob = viewModelScope.launch {
            while (isActive) {
                delay(FRESHNESS_TICK_MILLIS)
                val current = mutableState.value
                val age = currentLocationAge()
                if (age != null) {
                    mutableState.value = recompute(current.copy(locationAgeMillis = age))
                }
                if (current.hasLocation && age != null && age > REFRESH_AFTER_MILLIS &&
                    !current.locating
                ) {
                    refreshLocation()
                }
            }
        }
    }

    private fun applyLocation(location: Location, force: Boolean) {
        val current = mutableState.value
        val moved = if (current.latitude != null && current.longitude != null) {
            distanceMeters(current.latitude, current.longitude, location.latitude, location.longitude)
        } else {
            null
        }
        val age = locationProvider.ageMillis(location)
        val accuracy = if (location.hasAccuracy()) location.accuracy else null

        // A fix that barely moved (or is less accurate than the one already in use) only refreshes
        // the age; it does not recompute the bearing or reset the compass filter.
        val meaningful = force || moved == null || moved >= MIN_MEANINGFUL_MOVE_METERS ||
            (current.accuracyMeters != null && accuracy != null && accuracy < current.accuracyMeters)
        if (!meaningful) {
            mutableState.value = recompute(current.copy(locationAgeMillis = age))
            return
        }

        val bearing = QiblaCalculator.bearingToKaaba(location.latitude, location.longitude)
        sensorEngine.setLocation(
            latitude = location.latitude,
            longitude = location.longitude,
            altitudeMeters = if (location.hasAltitude()) location.altitude else 0.0,
        )
        val updated = current.copy(
            locating = false,
            permissionDenied = false,
            locationServicesDisabled = false,
            locationUnavailable = false,
            latitude = location.latitude,
            longitude = location.longitude,
            accuracyMeters = accuracy,
            locationAgeMillis = age,
            coarseLocation = locationProvider.hasCoarseOnly(),
            qiblaBearing = bearing,
            bearingUndefined = bearing == null,
        )
        mutableState.value = recompute(updated)
    }

    private fun applyReading(reading: CompassReading) {
        val current = mutableState.value
        val updated = current.copy(
            heading = reading.headingDegrees,
            accuracy = reading.accuracy,
            needsCalibration = reading.needsCalibration,
            hasSensor = reading.hasSensor,
            tiltDegrees = reading.tiltDegrees,
            magneticFieldMicroTesla = reading.magneticFieldMicroTesla,
            magneticInterference = reading.magneticInterference,
        )
        mutableState.value = recompute(updated)
        val aligned = mutableState.value.aligned
        if (aligned && !lastAligned && current.vibrationEnabled) {
            vibrate()
        }
        lastAligned = aligned
    }

    private fun recompute(state: QiblaUiState): QiblaUiState {
        val conditions = QiblaConditions(
            hasBearing = state.qiblaBearing != null && !state.bearingUndefined,
            hasLocation = state.hasLocation,
            locationAgeMillis = state.locationAgeMillis,
            locationAccuracyMeters = state.accuracyMeters,
            heading = state.heading,
            sensorAccuracy = state.accuracy,
            needsCalibration = state.needsCalibration,
            tiltDegrees = state.tiltDegrees,
            magneticInterference = state.magneticInterference,
        )
        return state.copy(blockReason = QiblaAlignmentRules.blockReason(conditions))
    }

    private fun currentLocationAge(): Long? {
        val provider = android.location.LocationManager::class.java
        val manager = context.getSystemService(provider)
        if (manager == null) return mutableState.value.locationAgeMillis
        val last = locationProvider.lastKnownLocation() ?: return mutableState.value.locationAgeMillis
        return locationProvider.ageMillis(last)
    }

    private fun distanceMeters(
        fromLat: Double,
        fromLon: Double,
        toLat: Double,
        toLon: Double,
    ): Float {
        val result = FloatArray(1)
        Location.distanceBetween(fromLat, fromLon, toLat, toLon, result)
        return result[0]
    }

    private fun vibrate() {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(VibratorManager::class.java)
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        } ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(
                    VibrationEffect.createOneShot(60, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(60)
            }
        }
    }

    private companion object {
        const val FRESHNESS_TICK_MILLIS = 15_000L
        const val REFRESH_AFTER_MILLIS = 3 * 60 * 1000L
        const val MIN_MEANINGFUL_MOVE_METERS = 1_000f
    }
}
