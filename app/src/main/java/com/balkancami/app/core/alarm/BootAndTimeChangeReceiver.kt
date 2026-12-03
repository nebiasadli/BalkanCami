package com.balkancami.app.core.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.balkancami.app.data.sync.PrayerWorkScheduler

/**
 * Restores the alarm window after a reboot, an app update, a manual clock change or a timezone
 * change, and when the user grants the exact alarm permission.
 *
 * The receiver only enqueues unique background work; it never performs alarm or network work
 * inline, which keeps the broadcast inside its execution budget.
 */
class BootAndTimeChangeReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action !in HANDLED_ACTIONS) return
        Log.i(TAG, "Rescheduling alarms after $action")
        PrayerWorkScheduler.requestReschedule(context)
        PrayerWorkScheduler.requestImmediateSync(context)
    }

    private companion object {
        const val TAG = "BootAndTimeChange"

        val HANDLED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_LOCKED_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED",
        )
    }
}
