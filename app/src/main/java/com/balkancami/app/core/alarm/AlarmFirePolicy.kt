package com.balkancami.app.core.alarm

import com.balkancami.app.domain.model.NotificationEventType

/**
 * Decides whether a fired prayer alarm may still produce a notification.
 *
 * AlarmManager can deliver an alarm early, late, after the user disabled the prayer, after the
 * calendar was resynchronised and even twice after a reboot. Every one of those cases is checked
 * again at fire time; a stale broadcast must never play an adhan at the wrong moment.
 */
enum class AlarmFireDecision {
    FIRE,
    SKIP_MASTER_DISABLED,
    SKIP_PRAYER_DISABLED,
    SKIP_PRE_REMINDER_DISABLED,
    SKIP_NOT_CURRENT_SOURCE,
    SKIP_MISSING_TRIGGER,
    SKIP_TRIGGER_MISMATCH,
    SKIP_EARLY,
    SKIP_STALE,
    SKIP_DUPLICATE,
}

/** All inputs needed for the fire-time decision; pure so it can be unit tested without Android. */
data class AlarmFireInput(
    val masterEnabled: Boolean,
    val prayerEnabled: Boolean,
    val preReminderEnabled: Boolean,
    val event: NotificationEventType,
    val sourceIsCurrent: Boolean,
    val scheduledAtEpochMillis: Long?,
    val expectedTriggerAtEpochMillis: Long?,
    val nowEpochMillis: Long,
    val alreadyHandled: Boolean,
    val earlyToleranceMillis: Long = 30_000L,
    val lateToleranceMillis: Long = 10 * 60 * 1000L,
)

object AlarmFirePolicy {

    fun decide(input: AlarmFireInput): AlarmFireDecision {
        if (!input.masterEnabled) return AlarmFireDecision.SKIP_MASTER_DISABLED
        if (!input.prayerEnabled) return AlarmFireDecision.SKIP_PRAYER_DISABLED
        if (input.event == NotificationEventType.PRE_REMINDER && !input.preReminderEnabled) {
            return AlarmFireDecision.SKIP_PRE_REMINDER_DISABLED
        }
        if (!input.sourceIsCurrent) return AlarmFireDecision.SKIP_NOT_CURRENT_SOURCE
        val scheduled = input.scheduledAtEpochMillis ?: return AlarmFireDecision.SKIP_STALE
        val expected = input.expectedTriggerAtEpochMillis
            ?: return AlarmFireDecision.SKIP_MISSING_TRIGGER
        // The broadcast must belong to the alarm that is currently scheduled for this prayer.
        if (kotlin.math.abs(expected - scheduled) > 1_000L) {
            return AlarmFireDecision.SKIP_TRIGGER_MISMATCH
        }
        if (input.nowEpochMillis < scheduled - input.earlyToleranceMillis) {
            return AlarmFireDecision.SKIP_EARLY
        }
        if (input.nowEpochMillis > scheduled + input.lateToleranceMillis) {
            return AlarmFireDecision.SKIP_STALE
        }
        if (input.alreadyHandled) return AlarmFireDecision.SKIP_DUPLICATE
        return AlarmFireDecision.FIRE
    }
}
