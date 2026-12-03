package com.balkancami.app.core.common

import android.content.Context
import com.balkancami.app.core.notifications.PermissionStatus
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** Snapshot of the real system state used by the home banner and the diagnostics screen. */
data class SystemSnapshot(
    val notificationsGranted: Boolean,
    val postNotificationPermission: Boolean,
    val exactAlarmsAllowed: Boolean,
    val batteryOptimizationIgnored: Boolean,
    val isOnline: Boolean,
)

@Singleton
class SystemStateProvider @Inject constructor(
    @ApplicationContext private val context: Context,
    private val connectivity: ConnectivityChecker,
) {
    fun snapshot(): SystemSnapshot = SystemSnapshot(
        notificationsGranted = PermissionStatus.notificationsGranted(context),
        postNotificationPermission = PermissionStatus.postNotificationPermissionGranted(context),
        exactAlarmsAllowed = PermissionStatus.canScheduleExactAlarms(context),
        batteryOptimizationIgnored = PermissionStatus.isIgnoringBatteryOptimizations(context),
        isOnline = connectivity.isOnline(),
    )
}
