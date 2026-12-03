package com.balkancami.app.data.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.balkancami.app.core.alarm.PrayerAlarmScheduler
import com.balkancami.app.domain.repository.PrayerRepository
import com.balkancami.app.widget.PrayerWidgetUpdater
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit

/**
 * Downloads and stores the prayer calendar, then refreshes the alarm window.
 *
 * WorkManager is used only for data maintenance; prayer alarms themselves are always
 * AlarmManager alarms.
 */
@HiltWorker
class PrayerSyncWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val repository: PrayerRepository,
    private val scheduler: PrayerAlarmScheduler,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val force = inputData.getBoolean(KEY_FORCE, false)
        val result = runCatching { repository.ensureCalendar(force = force) }
            .getOrElse { error ->
                return if (runAttemptCount < MAX_RETRIES) Result.retry() else Result.failure()
            }

        // Alarms are refreshed even when the download failed: the cached calendar is still valid.
        runCatching { scheduler.rescheduleWindow() }
        runCatching { PrayerWidgetUpdater.updateAll(applicationContext) }

        return when {
            result.success -> Result.success(workDataOf(KEY_DAYS to result.daysStored))
            runAttemptCount < MAX_RETRIES -> Result.retry()
            else -> Result.failure(workDataOf(KEY_ERROR to (result.error?.name ?: "UNKNOWN")))
        }
    }

    companion object {
        const val KEY_FORCE = "force"
        const val KEY_DAYS = "days"
        const val KEY_ERROR = "error"
        private const val MAX_RETRIES = 3
    }
}

/** Rebuilds the rolling alarm window without touching the network. */
@HiltWorker
class RescheduleAlarmsWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val scheduler: PrayerAlarmScheduler,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        runCatching { scheduler.rescheduleWindow() }
        runCatching { PrayerWidgetUpdater.updateAll(applicationContext) }
        return Result.success()
    }
}

/** Central place that enqueues unique sync and reschedule work. */
object PrayerWorkScheduler {

    const val PERIODIC_SYNC = "balkan-cami-periodic-sync"
    const val IMMEDIATE_SYNC = "balkan-cami-immediate-sync"
    const val RESCHEDULE = "balkan-cami-reschedule-alarms"

    fun schedulePeriodicSync(context: Context) {
        val request = PeriodicWorkRequestBuilder<PrayerSyncWorker>(1, TimeUnit.DAYS)
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            PERIODIC_SYNC,
            ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
    }

    fun requestImmediateSync(context: Context, force: Boolean = false) {
        val request = OneTimeWorkRequestBuilder<PrayerSyncWorker>()
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.MINUTES)
            .setInputData(workDataOf(PrayerSyncWorker.KEY_FORCE to force))
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            IMMEDIATE_SYNC,
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    fun requestReschedule(context: Context) {
        val request = OneTimeWorkRequestBuilder<RescheduleAlarmsWorker>()
            .setBackoffCriteria(BackoffPolicy.LINEAR, 10, TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            RESCHEDULE,
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }
}
