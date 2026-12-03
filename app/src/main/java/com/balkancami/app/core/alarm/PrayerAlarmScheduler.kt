package com.balkancami.app.core.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.util.Log
import com.balkancami.app.core.database.NotificationScheduleDao
import com.balkancami.app.core.database.NotificationScheduleEntity
import com.balkancami.app.core.notifications.PermissionStatus
import com.balkancami.app.core.time.BrusselsTimeProvider
import com.balkancami.app.domain.model.NotificationEventType
import com.balkancami.app.domain.model.PrayerType
import com.balkancami.app.domain.repository.PrayerRepository
import com.balkancami.app.domain.repository.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Schedules the prayer alarms.
 *
 * Only a rolling window of a few days is handed to AlarmManager at once; the window is refilled
 * after every fired alarm and on boot / time changes. ExoPlayer based WorkManager jobs are never
 * used for prayer timing.
 *
 * Request codes are derived deterministically from (date, prayer, event) so a reschedule can never
 * create duplicates and a cancel always targets exactly one alarm.
 */
@Singleton
class PrayerAlarmScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: PrayerRepository,
    private val settingsRepository: SettingsRepository,
    private val scheduleDao: NotificationScheduleDao,
    private val timeProvider: BrusselsTimeProvider,
) {

    private val rescheduleMutex = Mutex()

    /**
     * Cancels the known window and schedules the next one according to current preferences.
     * Serialised, because several screens, the boot receiver and the sync worker can ask for a
     * rebuild at the same time; without the lock two builders could cancel each other's alarms.
     */
    suspend fun rescheduleWindow(): ScheduleSummary = rescheduleMutex.withLock {
        val now = timeProvider.instant()
        val today = timeProvider.today()
        val windowEnd = today.plusDays(WINDOW_DAYS.toLong())

        cancelWindow(today.minusDays(1), today.plusDays(WINDOW_DAYS + 1L))

        val preferences = settingsRepository.currentNotificationPreferences()
        if (!preferences.masterEnabled) {
            scheduleDao.clear()
            return ScheduleSummary(scheduled = 0, exact = false, windowEnd = today)
        }

        val days = repository.getRange(today, windowEnd)
        var scheduled = 0
        val exact = canScheduleExact()

        for (day in days) {
            for ((type, instant) in day.chronological()) {
                val preference = preferences.forPrayer(type)
                if (!preference.notificationEnabled) continue

                if (instant.isAfter(now)) {
                    if (schedule(day.date, type, NotificationEventType.PRAYER_TIME, instant, exact)) {
                        scheduled++
                    }
                }

                if (preference.preReminderEnabled) {
                    val reminderAt = instant.minusSeconds(preference.preReminderMinutes * 60L)
                    if (reminderAt.isAfter(now)) {
                        if (schedule(day.date, type, NotificationEventType.PRE_REMINDER, reminderAt, exact)) {
                            scheduled++
                        }
                    }
                }
            }
        }
        return ScheduleSummary(scheduled = scheduled, exact = exact, windowEnd = windowEnd)
    }

    /** Cancels every alarm in a generous window and clears the local mirror. */
    suspend fun cancelAll() = rescheduleMutex.withLock {
        val today = timeProvider.today()
        cancelWindow(today.minusDays(2), today.plusDays(WINDOW_DAYS + 3L))
        scheduleDao.clear()
    }

    fun canScheduleExact(): Boolean = PermissionStatus.canScheduleExactAlarms(context)

    suspend fun nextSchedule(): NotificationScheduleEntity? =
        scheduleDao.nextAfter(timeProvider.instant().toEpochMilli())

    private suspend fun schedule(
        date: LocalDate,
        type: PrayerType,
        event: NotificationEventType,
        triggerAt: Instant,
        exact: Boolean,
    ): Boolean {
        val manager = context.getSystemService(AlarmManager::class.java) ?: return false
        val pendingIntent = pendingIntent(date, type, event, triggerAt) ?: return false
        var usedExact = exact
        val armed = try {
            when {
                exact -> manager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt.toEpochMilli(),
                    pendingIntent,
                )

                else -> manager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt.toEpochMilli(),
                    pendingIntent,
                )
            }
            true
        } catch (t: SecurityException) {
            // The permission can be revoked between the check and the call. Fall back to an
            // inexact alarm and record the truth (exact = false) in the local mirror.
            Log.w(TAG, "Exact alarm permission missing, using inexact", t)
            usedExact = false
            runCatching {
                manager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt.toEpochMilli(),
                    pendingIntent,
                )
            }.isSuccess
        } catch (t: Throwable) {
            Log.e(TAG, "Unable to schedule $type $event for $date", t)
            false
        }
        if (!armed) return false
        scheduleDao.upsert(
            NotificationScheduleEntity(
                requestCode = requestCode(date, type, event),
                prayerDateIso = date.toString(),
                prayerType = type.name,
                eventType = event.name,
                triggerAtEpochMillis = triggerAt.toEpochMilli(),
                createdAtEpochMillis = timeProvider.instant().toEpochMilli(),
                exact = usedExact,
            )
        )
        return true
    }

    /** Cancels the system alarms in the window and removes their Room mirror rows. */
    private suspend fun cancelWindow(from: LocalDate, to: LocalDate) {
        val manager = context.getSystemService(AlarmManager::class.java) ?: return
        var date = from
        while (!date.isAfter(to)) {
            for (type in PrayerType.ordered) {
                for (event in listOf(NotificationEventType.PRAYER_TIME, NotificationEventType.PRE_REMINDER)) {
                    val pi = pendingIntent(date, type, event, create = false) ?: continue
                    runCatching { manager.cancel(pi) }
                    pi.cancel()
                }
            }
            date = date.plusDays(1)
        }
        // Scheduled rows whose alarms were cancelled must not linger in the mirror.
        scheduleDao.deleteRange(from.toString(), to.toString())
    }

    private fun pendingIntent(
        date: LocalDate,
        type: PrayerType,
        event: NotificationEventType,
        triggerAt: Instant? = null,
        create: Boolean = true,
    ): PendingIntent? {
        val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            action = ACTION_ALARM
            data = Uri.parse("balkancami://prayer/${date}/${type.name}/${event.name}")
            putExtra(EXTRA_DATE, date.toString())
            putExtra(EXTRA_TYPE, type.name)
            putExtra(EXTRA_EVENT, event.name)
            // The receiver re-checks this against the current calendar; a missing value means the
            // alarm predates this check and must not sound.
            if (triggerAt != null) putExtra(EXTRA_TRIGGER_AT, triggerAt.toEpochMilli())
        }
        val flags = PendingIntent.FLAG_IMMUTABLE or
            if (create) PendingIntent.FLAG_UPDATE_CURRENT else PendingIntent.FLAG_NO_CREATE
        return PendingIntent.getBroadcast(context, requestCode(date, type, event), intent, flags)
    }

    data class ScheduleSummary(
        val scheduled: Int,
        val exact: Boolean,
        val windowEnd: LocalDate,
    )

    companion object {
        private const val TAG = "PrayerAlarmScheduler"
        const val WINDOW_DAYS = 4

        const val ACTION_ALARM = "com.balkancami.app.action.PRAYER_ALARM"
        const val EXTRA_DATE = "extra_date"
        const val EXTRA_TYPE = "extra_prayer_type"
        const val EXTRA_EVENT = "extra_event"
        const val EXTRA_TRIGGER_AT = "extra_trigger_at"

        /**
         * Deterministic, collision free request code:
         * 100_000 day cycle * 100 + prayer ordinal * 10 + event ordinal.
         */
        fun requestCode(date: LocalDate, type: PrayerType, event: NotificationEventType): Int {
            val day = (date.toEpochDay() % 100_000L).toInt()
            return day * 100 + type.ordinal * 10 + event.ordinal
        }
    }
}
