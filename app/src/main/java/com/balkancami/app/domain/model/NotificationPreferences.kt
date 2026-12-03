package com.balkancami.app.domain.model

/**
 * Sound choice for a pre-reminder.
 *
 * A reminder fires before the prayer and only ever announces itself: the full adhan is not part of
 * this model, so a reminder can never chain a second recitation in front of the real one.
 */
enum class NotificationSoundType {
    SYSTEM_DEFAULT,
    SHORT_ADHAN,
    SILENT,
    ;

    companion object {
        fun fromNameOrDefault(name: String?): NotificationSoundType =
            entries.firstOrNull { it.name == name } ?: SYSTEM_DEFAULT
    }
}

/**
 * The single, exclusive sound mode of one prayer notification.
 *
 * Exactly one mode is stored per prayer, so "short adhan + full adhan" can no longer be selected
 * or displayed. [FULL_ADHAN] plays azan2.ogg only; the short adhan and the phone sound are never
 * queued in front of it.
 */
enum class PrayerSoundMode {
    SYSTEM_NOTIFICATION,
    SHORT_ADHAN,
    FULL_ADHAN,
    SILENT,
    ;

    /** True when the audio has to be played by the media service instead of a channel. */
    val usesMediaPlayback: Boolean get() = this == SHORT_ADHAN || this == FULL_ADHAN

    val isFullAdhan: Boolean get() = this == FULL_ADHAN

    /** Full adhan is only valid for the five fard prayers; sunrise can never use it. */
    fun isAllowedFor(prayerType: PrayerType): Boolean =
        this != FULL_ADHAN || prayerType.isFardPrayer

    /** The reminder sound equivalent, used when this mode is copied to a pre-reminder. */
    fun toReminderSound(): NotificationSoundType = when (this) {
        SYSTEM_NOTIFICATION -> NotificationSoundType.SYSTEM_DEFAULT
        SHORT_ADHAN -> NotificationSoundType.SHORT_ADHAN
        FULL_ADHAN, SILENT -> NotificationSoundType.SILENT
    }

    companion object {
        fun fromNameOrDefault(name: String?): PrayerSoundMode =
            entries.firstOrNull { it.name == name } ?: SHORT_ADHAN

        /** Coerces a forbidden full adhan on sunrise to the safe short adhan. */
        fun forPrayer(name: String?, prayerType: PrayerType): PrayerSoundMode {
            val mode = fromNameOrDefault(name)
            return if (!mode.isAllowedFor(prayerType)) SHORT_ADHAN else mode
        }

        /**
         * Safe DataStore migration from the old model (a [NotificationSoundType] plus an
         * independent full-adhan boolean) to the single exclusive mode.
         *
         * - a prayer that had the full adhan enabled becomes [FULL_ADHAN] (fard prayers only),
         * - otherwise the stored short/system/silent choice is preserved,
         * - a missing value means a fresh install and therefore [SHORT_ADHAN].
         */
        fun fromLegacy(
            soundName: String?,
            fullAdhanEnabled: Boolean,
            prayerType: PrayerType,
        ): PrayerSoundMode {
            if (fullAdhanEnabled && prayerType.isFardPrayer) return FULL_ADHAN
            val mode = when (soundName) {
                null -> SHORT_ADHAN
                NotificationSoundType.SYSTEM_DEFAULT.name -> SYSTEM_NOTIFICATION
                NotificationSoundType.SHORT_ADHAN.name -> SHORT_ADHAN
                NotificationSoundType.SILENT.name -> SILENT
                // Values already written by the new model are accepted as-is.
                SYSTEM_NOTIFICATION.name -> SYSTEM_NOTIFICATION
                FULL_ADHAN.name -> FULL_ADHAN
                else -> SHORT_ADHAN
            }
            return if (mode.isAllowedFor(prayerType)) mode else SHORT_ADHAN
        }
    }
}

/**
 * Per-prayer notification configuration.
 *
 * Defaults implement the documented first-run behaviour: every prayer time (including sunrise)
 * is enabled, **short adhan** is the only sound, vibration on, pre-reminder off. Sunrise can never
 * use the full adhan.
 */
data class PrayerNotificationPreference(
    val prayerType: PrayerType,
    val notificationEnabled: Boolean,
    val soundMode: PrayerSoundMode,
    val vibrationEnabled: Boolean,
    val preReminderEnabled: Boolean,
    val preReminderMinutes: Int,
    val preReminderSoundType: NotificationSoundType,
) {
    /** The mode actually used, after the sunrise rule is applied. */
    val effectiveSoundMode: PrayerSoundMode
        get() = if (soundMode.isAllowedFor(prayerType)) soundMode else PrayerSoundMode.SHORT_ADHAN

    /** Full adhan is only ever valid for the five fard prayers. */
    val effectiveFullAdhan: Boolean get() = effectiveSoundMode == PrayerSoundMode.FULL_ADHAN

    /** Channel-level sound that corresponds to the effective mode. */
    val effectiveSound: NotificationSoundType
        get() = when (effectiveSoundMode) {
            PrayerSoundMode.SYSTEM_NOTIFICATION -> NotificationSoundType.SYSTEM_DEFAULT
            PrayerSoundMode.SHORT_ADHAN -> NotificationSoundType.SHORT_ADHAN
            PrayerSoundMode.FULL_ADHAN, PrayerSoundMode.SILENT -> NotificationSoundType.SILENT
        }

    companion object {
        fun default(prayerType: PrayerType): PrayerNotificationPreference {
            return PrayerNotificationPreference(
                prayerType = prayerType,
                notificationEnabled = true,
                soundMode = PrayerSoundMode.SHORT_ADHAN,
                vibrationEnabled = true,
                preReminderEnabled = false,
                preReminderMinutes = ReminderOptions.DEFAULT_MINUTES,
                preReminderSoundType = NotificationSoundType.SHORT_ADHAN,
            )
        }

        fun defaults(): Map<PrayerType, PrayerNotificationPreference> =
            PrayerType.entries.associateWith { default(it) }
    }
}

/**
 * Template used by the "All times" card. It is persisted on every change and copied to the six
 * daily entries only when the user presses the apply button. The full adhan is never applied to
 * sunrise: that prayer keeps a valid sound of its own.
 */
data class BulkNotificationSettings(
    val notificationEnabled: Boolean = true,
    val soundMode: PrayerSoundMode = PrayerSoundMode.SHORT_ADHAN,
    val vibrationEnabled: Boolean = true,
    val preReminderEnabled: Boolean = false,
    val preReminderMinutes: Int = ReminderOptions.DEFAULT_MINUTES,
)

/**
 * Facebook / mosque push notification preferences.
 *
 * These are completely independent from the prayer notifications: the mosque channels never use
 * the adhan recordings, they only use the phone's notification sound or stay silent.
 */
data class MosqueNotificationSettings(
    val postsEnabled: Boolean = true,
    val liveEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
) {
    /** True when at least one mosque category is subscribed. */
    val anyEnabled: Boolean get() = postsEnabled || liveEnabled
}

/** Global notification configuration: master switch plus one preference per prayer. */
data class GlobalNotificationPreference(
    val masterEnabled: Boolean,
    val preferences: Map<PrayerType, PrayerNotificationPreference>,
) {
    fun forPrayer(type: PrayerType): PrayerNotificationPreference =
        preferences[type] ?: PrayerNotificationPreference.default(type)

    companion object {
        val DEFAULT = GlobalNotificationPreference(
            masterEnabled = true,
            preferences = PrayerNotificationPreference.defaults(),
        )
    }
}

/** Reminder lead time bounds shared by the UI, the repository and the alarm scheduler. */
object ReminderOptions {
    val presetMinutes: List<Int> = listOf(5, 10, 15, 20, 30, 45, 60)
    const val MIN_MINUTES = 1
    const val MAX_MINUTES = 120
    const val DEFAULT_MINUTES = 10

    fun isValid(minutes: Int): Boolean = minutes in MIN_MINUTES..MAX_MINUTES
}

/** Playback state surfaced to the UI (and to the media notification). */
sealed interface PlaybackState {
    data object Idle : PlaybackState
    data class Preparing(val label: String?) : PlaybackState
    data class Playing(
        val label: String?,
        val positionMs: Long,
        val durationMs: Long,
        val isFullAdhan: Boolean,
    ) : PlaybackState

    data class Paused(val label: String?, val positionMs: Long) : PlaybackState
    data object Stopping : PlaybackState
    data class Completed(val label: String?) : PlaybackState
    data class Error(val message: String?) : PlaybackState
}

/** Which audio file the user is previewing. */
enum class PreviewAudio {
    SYSTEM_DEFAULT,
    SHORT_ADHAN,
    FULL_ADHAN,
    ;

    companion object {
        fun of(mode: PrayerSoundMode): PreviewAudio? = when (mode) {
            PrayerSoundMode.SYSTEM_NOTIFICATION -> SYSTEM_DEFAULT
            PrayerSoundMode.SHORT_ADHAN -> SHORT_ADHAN
            PrayerSoundMode.FULL_ADHAN -> FULL_ADHAN
            PrayerSoundMode.SILENT -> null
        }
    }
}
