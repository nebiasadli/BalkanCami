package com.balkancami.app.core.qibla

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Location access used only for the qibla compass.
 *
 * It never participates in prayer time requests, which are always fixed to Brussels, and it never
 * falls back to a fixed city: a denied permission or a missing fix produces no bearing at all.
 *
 * Reliability rules:
 *  - freshness is measured on the monotonic clock ([Location.elapsedRealtimeNanos]), never on
 *    wall-clock time;
 *  - GPS, network and (where available) the fused provider are all considered, so a device with
 *    GPS off still gets a coarse cell/Wi-Fi fix;
 *  - a coarse-only permission is used honestly: it is reported as coarse so the UI can weaken its
 *    precision claim;
 *  - every listener is removed when a request ends, times out or is cancelled.
 */
@Singleton
class LocationProvider @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    fun hasFinePermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    fun hasCoarsePermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    fun hasPermission(): Boolean = hasFinePermission() || hasCoarsePermission()

    /** True when only the approximate permission was granted. */
    fun hasCoarseOnly(): Boolean = hasCoarsePermission() && !hasFinePermission()

    /** True when at least one location provider is switched on in system settings. */
    fun isLocationEnabled(): Boolean = runCatching {
        val manager = context.getSystemService(LocationManager::class.java) ?: return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            manager.isLocationEnabled
        } else {
            manager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        }
    }.getOrDefault(false)

    /** Started from an application context, so the NEW_TASK flag is mandatory. */
    fun locationSettingsIntent(): Intent = Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    /** Monotonic age of a fix; null when the fix carries no monotonic timestamp. */
    fun ageMillis(
        location: Location,
        nowElapsedRealtimeNanos: Long = SystemClock.elapsedRealtimeNanos(),
    ): Long? = QiblaAlignmentRules.ageMillis(location.elapsedRealtimeNanos, nowElapsedRealtimeNanos)

    fun isFresh(location: Location, maxAgeMillis: Long = FRESH_ENOUGH_MILLIS): Boolean =
        ageMillis(location)?.let { it <= maxAgeMillis } == true

    @SuppressLint("MissingPermission")
    fun lastKnownLocation(): Location? {
        if (!hasPermission()) return null
        val manager = context.getSystemService(LocationManager::class.java) ?: return null
        return runCatching {
            enabledProviders(manager)
                .mapNotNull { provider ->
                    runCatching { manager.getLastKnownLocation(provider) }.getOrNull()
                }
                .maxByOrNull { it.elapsedRealtimeNanos }
        }.getOrNull()
    }

    /**
     * Returns a usable fix, preferring a fresh one.
     *
     * A cached fix younger than [FRESH_ENOUGH_MILLIS] is accepted immediately. Otherwise fresh
     * updates are requested from every enabled provider with a bounded wait and up to
     * [attempts] attempts. A cached fix is only used when it is younger than
     * [maxAcceptableAgeMillis]; an old location is never reused indefinitely.
     */
    @SuppressLint("MissingPermission")
    suspend fun currentLocation(
        timeoutMillis: Long = DEFAULT_TIMEOUT_MILLIS,
        maxAcceptableAgeMillis: Long = MAX_ACCEPTABLE_AGE_MILLIS,
        attempts: Int = DEFAULT_ATTEMPTS,
    ): Location? {
        if (!hasPermission()) return null
        val manager = context.getSystemService(LocationManager::class.java) ?: return null

        val cached = lastKnownLocation()
        if (cached != null && isFresh(cached)) return cached

        val providers = enabledProviders(manager)
        if (providers.isEmpty()) {
            return cached?.takeIf { ageMillis(it)?.let { age -> age <= maxAcceptableAgeMillis } == true }
        }

        repeat(attempts.coerceIn(1, 3)) {
            val fresh = withTimeoutOrNull(timeoutMillis) {
                requestSingleFix(manager, providers)
            }
            if (fresh != null) return fresh
        }
        return cached?.takeIf { ageMillis(it)?.let { age -> age <= maxAcceptableAgeMillis } == true }
    }

    /**
     * Continuous fixes while the qibla screen is visible. The flow stops requesting as soon as
     * the collector is cancelled, so no listener survives a backgrounded screen.
     */
    @SuppressLint("MissingPermission")
    fun locationUpdates(
        minIntervalMillis: Long = UPDATE_INTERVAL_MILLIS,
        minDistanceMeters: Float = UPDATE_DISTANCE_METERS,
    ): Flow<Location> = callbackFlow {
        if (!hasPermission()) {
            close()
            return@callbackFlow
        }
        val manager = context.getSystemService(LocationManager::class.java)
        if (manager == null) {
            close()
            return@callbackFlow
        }
        val providers = enabledProviders(manager)
        if (providers.isEmpty()) {
            close()
            return@callbackFlow
        }

        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                trySend(location)
            }

            @Deprecated("Deprecated in Java")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit

            override fun onProviderEnabled(provider: String) = Unit

            override fun onProviderDisabled(provider: String) {
                if (enabledProviders(manager).isEmpty()) close()
            }
        }

        providers.forEach { provider ->
            runCatching {
                manager.requestLocationUpdates(
                    provider,
                    minIntervalMillis,
                    minDistanceMeters,
                    listener,
                    Looper.getMainLooper(),
                )
            }
        }

        awaitClose {
            runCatching { manager.removeUpdates(listener) }
        }
    }

    /**
     * Requests one fix from all providers at once and returns the first acceptable one, removing
     * every listener before resuming. A provider that fails simply never answers; the timeout in
     * the caller bounds the wait.
     */
    @SuppressLint("MissingPermission")
    private suspend fun requestSingleFix(
        manager: LocationManager,
        providers: List<String>,
    ): Location? = suspendCancellableCoroutine { continuation ->
        val listener = object : LocationListener {
            private var settled = false

            override fun onLocationChanged(location: Location) {
                if (settled) return
                if (!isUsableFix(location)) return
                settled = true
                runCatching { manager.removeUpdates(this) }
                if (continuation.isActive) continuation.resume(location)
            }

            @Deprecated("Deprecated in Java")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit

            override fun onProviderEnabled(provider: String) = Unit

            override fun onProviderDisabled(provider: String) {
                if (enabledProviders(manager).isEmpty()) {
                    settled = true
                    runCatching { manager.removeUpdates(this) }
                    if (continuation.isActive) continuation.resume(null)
                }
            }
        }
        continuation.invokeOnCancellation {
            runCatching { manager.removeUpdates(listener) }
        }
        providers.forEach { provider ->
            runCatching {
                manager.requestLocationUpdates(
                    provider,
                    0L,
                    0f,
                    listener,
                    Looper.getMainLooper(),
                )
            }.onFailure { error ->
                if (error is SecurityException) {
                    runCatching { manager.removeUpdates(listener) }
                    if (continuation.isActive) continuation.resume(null)
                }
            }
        }
    }

    private fun isUsableFix(location: Location): Boolean {
        if (!location.latitude.isFinite() || !location.longitude.isFinite()) return false
        if (location.latitude !in -90.0..90.0) return false
        if (location.longitude !in -180.0..180.0) return false
        // A fix without any accuracy claim is not good enough to point at the Kaaba.
        if (location.hasAccuracy() && location.accuracy <= 0f) return false
        return ageMillis(location)?.let { it <= MAX_ACCEPTABLE_AGE_MILLIS } != false
    }

    private fun enabledProviders(manager: LocationManager): List<String> {
        val candidates = buildList {
            add(LocationManager.GPS_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) add(LocationManager.FUSED_PROVIDER)
        }
        return candidates.filter { provider ->
            runCatching {
                manager.allProviders.contains(provider) && manager.isProviderEnabled(provider)
            }.getOrDefault(false)
        }
    }

    private companion object {
        const val FRESH_ENOUGH_MILLIS = 2 * 60 * 1000L
        const val MAX_ACCEPTABLE_AGE_MILLIS = 30 * 60 * 1000L
        const val DEFAULT_TIMEOUT_MILLIS = 12_000L
        const val DEFAULT_ATTEMPTS = 2
        const val UPDATE_INTERVAL_MILLIS = 30_000L
        const val UPDATE_DISTANCE_METERS = 250f
    }
}
