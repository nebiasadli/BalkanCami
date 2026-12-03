package com.balkancami.app.core.alarm

import com.balkancami.app.domain.model.NotificationEventType
import org.junit.Assert.assertEquals
import org.junit.Test

/** Fire-time re-validation: no early adhan, no duplicate adhan, no adhan for disabled prayers. */
class AlarmFirePolicyTest {

    private val scheduled = 1_000_000L

    private fun input(
        masterEnabled: Boolean = true,
        prayerEnabled: Boolean = true,
        preReminderEnabled: Boolean = true,
        event: NotificationEventType = NotificationEventType.PRAYER_TIME,
        sourceIsCurrent: Boolean = true,
        trigger: Long? = scheduled,
        now: Long = scheduled + 1_000,
        alreadyHandled: Boolean = false,
    ) = AlarmFireInput(
        masterEnabled = masterEnabled,
        prayerEnabled = prayerEnabled,
        preReminderEnabled = preReminderEnabled,
        event = event,
        sourceIsCurrent = sourceIsCurrent,
        scheduledAtEpochMillis = scheduled,
        expectedTriggerAtEpochMillis = trigger,
        nowEpochMillis = now,
        alreadyHandled = alreadyHandled,
    )

    @Test
    fun `an on-time alarm fires`() {
        assertEquals(AlarmFireDecision.FIRE, AlarmFirePolicy.decide(input()))
    }

    @Test
    fun `an alarm fired well before its time is rejected`() {
        assertEquals(
            AlarmFireDecision.SKIP_EARLY,
            AlarmFirePolicy.decide(input(now = scheduled - 120_000)),
        )
    }

    @Test
    fun `a small scheduling jitter is tolerated`() {
        assertEquals(
            AlarmFireDecision.FIRE,
            AlarmFirePolicy.decide(input(now = scheduled - 5_000)),
        )
    }

    @Test
    fun `a missed alarm does not play the adhan late`() {
        assertEquals(
            AlarmFireDecision.SKIP_STALE,
            AlarmFirePolicy.decide(input(now = scheduled + 11 * 60_000)),
        )
    }

    @Test
    fun `an alarm without a recorded trigger time is never trusted`() {
        assertEquals(
            AlarmFireDecision.SKIP_MISSING_TRIGGER,
            AlarmFirePolicy.decide(input(trigger = null)),
        )
    }

    @Test
    fun `an alarm whose trigger no longer matches the calendar is rejected`() {
        assertEquals(
            AlarmFireDecision.SKIP_TRIGGER_MISMATCH,
            AlarmFirePolicy.decide(input(trigger = scheduled + 60_000)),
        )
    }

    @Test
    fun `disabled prayers and master switch block the adhan`() {
        assertEquals(
            AlarmFireDecision.SKIP_MASTER_DISABLED,
            AlarmFirePolicy.decide(input(masterEnabled = false)),
        )
        assertEquals(
            AlarmFireDecision.SKIP_PRAYER_DISABLED,
            AlarmFirePolicy.decide(input(prayerEnabled = false)),
        )
        assertEquals(
            AlarmFireDecision.SKIP_PRE_REMINDER_DISABLED,
            AlarmFirePolicy.decide(
                input(event = NotificationEventType.PRE_REMINDER, preReminderEnabled = false),
            ),
        )
    }

    @Test
    fun `data from an old provider is not used`() {
        assertEquals(
            AlarmFireDecision.SKIP_NOT_CURRENT_SOURCE,
            AlarmFirePolicy.decide(input(sourceIsCurrent = false)),
        )
    }

    @Test
    fun `a duplicate broadcast is ignored`() {
        assertEquals(
            AlarmFireDecision.SKIP_DUPLICATE,
            AlarmFirePolicy.decide(input(alreadyHandled = true)),
        )
    }
}
