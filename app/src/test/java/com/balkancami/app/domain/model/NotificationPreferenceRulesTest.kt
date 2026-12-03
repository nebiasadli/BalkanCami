package com.balkancami.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationPreferenceRulesTest {

    @Test
    fun `first run defaults use the short adhan and every prayer is enabled`() {
        PrayerType.entries.forEach { type ->
            val pref = PrayerNotificationPreference.default(type)
            assertTrue("$type notifications should default to on", pref.notificationEnabled)
            assertTrue("$type vibration should default to on", pref.vibrationEnabled)
            assertEquals(PrayerSoundMode.SHORT_ADHAN, pref.soundMode)
            assertEquals(PrayerSoundMode.SHORT_ADHAN, pref.effectiveSoundMode)
            assertEquals(NotificationSoundType.SHORT_ADHAN, pref.preReminderSoundType)
            assertFalse(pref.preReminderEnabled)
            assertEquals(ReminderOptions.DEFAULT_MINUTES, pref.preReminderMinutes)
        }
    }

    @Test
    fun `there are exactly four exclusive sound modes`() {
        assertEquals(
            listOf(
                PrayerSoundMode.SYSTEM_NOTIFICATION,
                PrayerSoundMode.SHORT_ADHAN,
                PrayerSoundMode.FULL_ADHAN,
                PrayerSoundMode.SILENT,
            ),
            PrayerSoundMode.entries,
        )
        // The pre-reminder model deliberately has no full adhan member.
        assertTrue(NotificationSoundType.entries.none { it.name.contains("FULL") })
    }

    @Test
    fun `bulk template defaults to the short adhan`() {
        val bulk = BulkNotificationSettings()
        assertEquals(PrayerSoundMode.SHORT_ADHAN, bulk.soundMode)
        assertTrue(bulk.notificationEnabled)
        assertTrue(bulk.vibrationEnabled)
    }

    @Test
    fun `full adhan is the exclusive sound of the five fard prayers`() {
        listOf(PrayerType.FAJR, PrayerType.DHUHR, PrayerType.ASR, PrayerType.MAGHRIB, PrayerType.ISHA)
            .forEach { type ->
                val pref = PrayerNotificationPreference.default(type)
                    .copy(soundMode = PrayerSoundMode.FULL_ADHAN)
                assertTrue("$type should allow the full adhan", pref.effectiveFullAdhan)
                assertEquals(PrayerSoundMode.FULL_ADHAN, pref.effectiveSoundMode)
                // Only azan2.ogg is played: the channel sound is silent.
                assertEquals(NotificationSoundType.SILENT, pref.effectiveSound)
            }
    }

    @Test
    fun `sunrise can never use the full adhan`() {
        val forced = PrayerNotificationPreference.default(PrayerType.SUNRISE)
            .copy(soundMode = PrayerSoundMode.FULL_ADHAN)
        assertFalse(forced.effectiveFullAdhan)
        assertEquals(PrayerSoundMode.SHORT_ADHAN, forced.effectiveSoundMode)
        assertFalse(PrayerSoundMode.FULL_ADHAN.isAllowedFor(PrayerType.SUNRISE))
        assertTrue(PrayerSoundMode.FULL_ADHAN.isAllowedFor(PrayerType.ISHA))
    }

    @Test
    fun `each mode maps to exactly one playback path`() {
        // The phone sound is delivered by its notification channel, not by the media player.
        assertEquals(false, PrayerSoundMode.SYSTEM_NOTIFICATION.usesMediaPlayback)
        assertEquals(true, PrayerSoundMode.SHORT_ADHAN.usesMediaPlayback)
        assertEquals(true, PrayerSoundMode.FULL_ADHAN.usesMediaPlayback)
        assertEquals(false, PrayerSoundMode.SILENT.usesMediaPlayback)
        assertTrue(PrayerSoundMode.FULL_ADHAN.isFullAdhan)
        assertFalse(PrayerSoundMode.SHORT_ADHAN.isFullAdhan)
        assertEquals(NotificationSoundType.SYSTEM_DEFAULT, PrayerSoundMode.SYSTEM_NOTIFICATION.toReminderSound())
        assertEquals(NotificationSoundType.SHORT_ADHAN, PrayerSoundMode.SHORT_ADHAN.toReminderSound())
        assertEquals(NotificationSoundType.SILENT, PrayerSoundMode.FULL_ADHAN.toReminderSound())
        assertEquals(NotificationSoundType.SILENT, PrayerSoundMode.SILENT.toReminderSound())
    }

    @Test
    fun `legacy sound model migrates without losing the users choice`() {
        val maghrib = PrayerType.MAGHRIB
        // Old explicit short/system/silent choices survive.
        assertEquals(
            PrayerSoundMode.SHORT_ADHAN,
            PrayerSoundMode.fromLegacy("SHORT_ADHAN", false, maghrib),
        )
        assertEquals(
            PrayerSoundMode.SYSTEM_NOTIFICATION,
            PrayerSoundMode.fromLegacy("SYSTEM_DEFAULT", false, maghrib),
        )
        assertEquals(
            PrayerSoundMode.SILENT,
            PrayerSoundMode.fromLegacy("SILENT", false, maghrib),
        )
        // Old "full adhan on" prayers become the exclusive full mode.
        assertEquals(
            PrayerSoundMode.FULL_ADHAN,
            PrayerSoundMode.fromLegacy("SHORT_ADHAN", true, maghrib),
        )
        assertEquals(
            PrayerSoundMode.FULL_ADHAN,
            PrayerSoundMode.fromLegacy("SYSTEM_DEFAULT", true, maghrib),
        )
        // Nothing stored means a fresh install.
        assertEquals(
            PrayerSoundMode.SHORT_ADHAN,
            PrayerSoundMode.fromLegacy(null, false, maghrib),
        )
        // Sunrise can never inherit a full adhan, even from corrupted data.
        assertEquals(
            PrayerSoundMode.SHORT_ADHAN,
            PrayerSoundMode.fromLegacy("SHORT_ADHAN", true, PrayerType.SUNRISE),
        )
        assertEquals(
            PrayerSoundMode.SHORT_ADHAN,
            PrayerSoundMode.fromLegacy("FULL_ADHAN", false, PrayerType.SUNRISE),
        )
    }

    @Test
    fun `unknown stored sound names fall back to the short adhan`() {
        assertEquals(PrayerSoundMode.SHORT_ADHAN, PrayerSoundMode.fromNameOrDefault("NOT_A_MODE"))
        assertEquals(PrayerSoundMode.SILENT, PrayerSoundMode.fromNameOrDefault("SILENT"))
        assertEquals(
            PrayerSoundMode.SYSTEM_NOTIFICATION,
            PrayerSoundMode.forPrayer("SYSTEM_NOTIFICATION", PrayerType.DHUHR),
        )
    }

    @Test
    fun `reminder minutes accept only the supported range`() {
        ReminderOptions.presetMinutes.forEach { assertTrue(ReminderOptions.isValid(it)) }
        assertFalse(ReminderOptions.isValid(0))
        assertFalse(ReminderOptions.isValid(121))
        assertTrue(ReminderOptions.isValid(1))
        assertTrue(ReminderOptions.isValid(120))
    }

    @Test
    fun `unknown reminder sound names fall back to the system default`() {
        assertEquals(
            NotificationSoundType.SYSTEM_DEFAULT,
            NotificationSoundType.fromNameOrDefault("NOT_A_SOUND"),
        )
        assertEquals(
            NotificationSoundType.SHORT_ADHAN,
            NotificationSoundType.fromNameOrDefault("SHORT_ADHAN"),
        )
    }

    @Test
    fun `global defaults keep every prayer present and enabled`() {
        val global = GlobalNotificationPreference.DEFAULT
        assertTrue(global.masterEnabled)
        PrayerType.entries.forEach { type ->
            assertTrue(global.preferences.containsKey(type))
        }
    }

    @Test
    fun `missing prayer preference resolves to defaults instead of crashing`() {
        val sparse = GlobalNotificationPreference(masterEnabled = true, preferences = emptyMap())
        assertEquals(
            PrayerNotificationPreference.default(PrayerType.ASR),
            sparse.forPrayer(PrayerType.ASR),
        )
    }

    @Test
    fun `mosque notifications default to both categories with the phone sound`() {
        val mosque = MosqueNotificationSettings()
        assertTrue(mosque.postsEnabled)
        assertTrue(mosque.liveEnabled)
        assertTrue(mosque.soundEnabled)
        assertTrue(mosque.vibrationEnabled)
        assertTrue(mosque.anyEnabled)
        assertFalse(mosque.copy(postsEnabled = false, liveEnabled = false).anyEnabled)
    }

    @Test
    fun `fajr and sunrise are distinct entries`() {
        assertTrue(PrayerType.FAJR != PrayerType.SUNRISE)
        assertEquals("Fajr", PrayerType.FAJR.apiKey)
        assertEquals("Sunrise", PrayerType.SUNRISE.apiKey)
        assertTrue(PrayerType.FAJR.isFardPrayer)
        assertFalse(PrayerType.SUNRISE.isFardPrayer)
    }
}
