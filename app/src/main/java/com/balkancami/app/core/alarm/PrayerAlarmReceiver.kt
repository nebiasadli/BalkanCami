package com.balkancami.app.core.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.balkancami.app.core.common.Localization
import com.balkancami.app.core.database.NotificationHistoryDao
import com.balkancami.app.core.database.NotificationHistoryEntity
import com.balkancami.app.core.database.NotificationScheduleDao
import com.balkancami.app.core.diagnostics.DiagnosticsStore
import com.balkancami.app.core.notifications.NotificationOutcome
import com.balkancami.app.core.notifications.PrayerNotificationEngine
import com.balkancami.app.core.notifications.PrayerText
import com.balkancami.app.core.time.BrusselsTimeProvider
import com.balkancami.app.di.ApplicationScope
import com.balkancami.app.domain.model.AppSettings
import com.balkancami.app.domain.model.NotificationEventType
import com.balkancami.app.domain.model.PrayerDataSource
import com.balkancami.app.domain.model.PrayerNotificationPreference
import com.balkancami.app.domain.model.PrayerSoundMode
import com.balkancami.app.domain.model.PrayerTimes
import com.balkancami.app.domain.model.PrayerType
import com.balkancami.app.domain.repository.PrayerRepository
import com.balkancami.app.domain.repository.SettingsRepository
import com.balkancami.app.widget.PrayerWidgetUpdater
import dagger.hilt.android.AndroidEntryPoint
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Handles a fired prayer alarm.
 *
 * Preferences are re-read at fire time, so turning notifications or the full adhan off always
 * takes effect even for an alarm scheduled earlier. Alarms that are far in the past (device was
 * off) are marked as missed instead of firing a burst of old notifications.
 */
@AndroidEntryPoint
class PrayerAlarmReceiver : BroadcastReceiver() {

    @Inject
    lateinit var repository: PrayerRepository

    @Inject
    lateinit var settingsRepository: SettingsRepository

    @Inject
    lateinit var engine: PrayerNotificationEngine

    @Inject
    lateinit var scheduler: PrayerAlarmScheduler

    @Inject
    lateinit var historyDao: NotificationHistoryDao

    @Inject
    lateinit var scheduleDao: NotificationScheduleDao

    @Inject
    lateinit var diagnosticsStore: DiagnosticsStore

    @Inject
    lateinit var timeProvider: BrusselsTimeProvider

    @Inject
    @ApplicationScope
    lateinit var applicationScope: CoroutineScope

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != PrayerAlarmScheduler.ACTION_ALARM) return
        val pendingResult = goAsync()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope.launch {
            try {
                handle(intent, context.applicationContext)
            } catch (t: Throwable) {
                Log.e(TAG, "Prayer alarm handling failed", t)
            } finally {
                pendingResult.finish()
                scope.cancel()
            }
        }
    }

    private suspend fun handle(intent: Intent, context: Context) {
        val dateIso = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_DATE) ?: return
        val type = PrayerType.fromNameOrNull(intent.getStringExtra(PrayerAlarmScheduler.EXTRA_TYPE))
            ?: return
        val event = NotificationEventType.entries.firstOrNull {
            it.name == intent.getStringExtra(PrayerAlarmScheduler.EXTRA_EVENT)
        } ?: return

        val date = runCatching { LocalDate.parse(dateIso) }.getOrNull() ?: return
        val now = timeProvider.instant()
        val preferences = settingsRepository.currentNotificationPreferences()
        val settings = settingsRepository.currentSettings()
        val preference = preferences.forPrayer(type)

        if (!preferences.masterEnabled || !preference.notificationEnabled) {
            record(context, date, type, event, now, NotificationHistoryEntity.OUTCOME_SKIPPED, "disabled")
            rescheduleAfterFire(context)
            return
        }

        val prayer = repository.getOrFetchDay(date)
        if (prayer == null) {
            record(context, date, type, event, now, NotificationHistoryEntity.OUTCOME_FAILED, "no-data")
            rescheduleAfterFire(context)
            return
        }

        val prayerInstant = prayer.instantOf(type)
        val scheduledAt = when (event) {
            NotificationEventType.PRAYER_TIME -> prayerInstant
            NotificationEventType.PRE_REMINDER ->
                prayerInstant?.minusSeconds(preference.preReminderMinutes * 60L)

            NotificationEventType.TEST -> now
        }
        if (scheduledAt == null) {
            record(context, date, type, event, now, NotificationHistoryEntity.OUTCOME_FAILED, "missing-time")
            rescheduleAfterFire(context)
            return
        }

        val triggerAt = intent.getLongExtra(PrayerAlarmScheduler.EXTRA_TRIGGER_AT, -1L)
        val alreadyHandled = historyDao.countHandled(
            prayerDateIso = date.toString(),
            prayerType = type.name,
            eventType = event.name,
            sinceMillis = scheduledAt.minusSeconds(3600).toEpochMilli(),
        ) > 0
        val decision = AlarmFirePolicy.decide(
            AlarmFireInput(
                masterEnabled = preferences.masterEnabled,
                prayerEnabled = preference.notificationEnabled,
                preReminderEnabled = preference.preReminderEnabled,
                event = event,
                sourceIsCurrent = prayer.source == PrayerDataSource.PRAYER_TIME_INFO,
                scheduledAtEpochMillis = scheduledAt.toEpochMilli(),
                expectedTriggerAtEpochMillis = triggerAt.takeIf { it > 0L },
                nowEpochMillis = now.toEpochMilli(),
                alreadyHandled = alreadyHandled,
            )
        )
        if (decision != AlarmFireDecision.FIRE) {
            record(
                context,
                date,
                type,
                event,
                now,
                NotificationHistoryEntity.OUTCOME_SKIPPED,
                decision.name.lowercase(),
            )
            // An early or resynchronised broadcast is replaced by the correct alarm; a duplicate
            // or a disabled prayer is not rescheduled here (the window rebuild handles it).
            rescheduleAfterFire(context)
            return
        }

        when (event) {
            NotificationEventType.PRAYER_TIME -> handlePrayerTime(
                context = context,
                date = date,
                type = type,
                prayer = prayer,
                preference = preference,
                settings = settings,
                now = now,
            )

            NotificationEventType.PRE_REMINDER -> {
                val outcome = engine.showPreReminder(
                    prayer = prayer,
                    type = type,
                    minutes = preference.preReminderMinutes,
                    soundType = preference.preReminderSoundType,
                    vibrationEnabled = preference.vibrationEnabled,
                    settings = settings,
                )
                val history = if (outcome == NotificationOutcome.PERMISSION_DENIED) {
                    NotificationHistoryEntity.OUTCOME_FAILED
                } else {
                    NotificationHistoryEntity.OUTCOME_SHOWN
                }
                record(context, date, type, event, now, history, outcome.name)
            }

            NotificationEventType.TEST -> Unit
        }

        // This alarm is done; its mirror row must not survive as a pending schedule.
        runCatching { scheduleDao.delete(date.toString(), type.name, event.name) }
        rescheduleAfterFire(context)
    }

    private suspend fun handlePrayerTime(
        context: Context,
        date: LocalDate,
        type: PrayerType,
        prayer: PrayerTimes,
        preference: PrayerNotificationPreference,
        settings: AppSettings,
        now: Instant,
    ) {
        val alreadyPlayed = historyDao.find(
            prayerDateIso = date.toString(),
            prayerType = type.name,
            eventType = NotificationEventType.PRAYER_TIME.name,
            outcome = NotificationHistoryEntity.OUTCOME_PLAYING,
        ) != null

        // The adhan for this prayer already started once: keep the visual notification only.
        val effectivePreference = if (alreadyPlayed) {
            // Visual notification only: no second adhan, and no other sound either.
            preference.copy(soundMode = PrayerSoundMode.SILENT)
        } else {
            preference
        }

        val outcome = engine.showPrayerTime(
            prayer = prayer,
            type = type,
            preference = effectivePreference,
            settings = settings,
        )

        val history = when (outcome) {
            NotificationOutcome.PERMISSION_DENIED -> NotificationHistoryEntity.OUTCOME_FAILED
            NotificationOutcome.ADHAN_STARTED -> NotificationHistoryEntity.OUTCOME_PLAYING
            else -> NotificationHistoryEntity.OUTCOME_SHOWN
        }
        record(context, date, type, NotificationEventType.PRAYER_TIME, now, history, outcome.name)
    }

    private suspend fun record(
        context: Context,
        date: LocalDate,
        type: PrayerType,
        event: NotificationEventType,
        now: Instant,
        outcome: String,
        message: String?,
    ) {
        runCatching {
            historyDao.insert(
                NotificationHistoryEntity(
                    prayerDateIso = date.toString(),
                    prayerType = type.name,
                    eventType = event.name,
                    scheduledAtEpochMillis = now.toEpochMilli(),
                    firedAtEpochMillis = now.toEpochMilli(),
                    outcome = outcome,
                    message = message,
                )
            )
        }
        runCatching {
            val label = PrayerText.name(Localization.localizedContext(context), type) +
                " · " + event.name
            diagnosticsStore.recordAlarm(label, now.toEpochMilli())
        }
    }

    private suspend fun rescheduleAfterFire(context: Context) {
        runCatching { scheduler.rescheduleWindow() }
        runCatching { PrayerWidgetUpdater.updateAll(context) }
    }

    companion object {
        private const val TAG = "PrayerAlarmReceiver"

        /** Alarms older than this are treated as missed instead of being shown late. */
        const val LATE_TOLERANCE_MINUTES = 10L
    }
}
