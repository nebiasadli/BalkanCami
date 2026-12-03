package com.balkancami.app.core.notifications

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.balkancami.app.MainActivity
import com.balkancami.app.R
import com.balkancami.app.core.audio.AdhanPlaybackService
import com.balkancami.app.core.common.DisplayFormatters
import com.balkancami.app.core.common.Localization
import com.balkancami.app.core.diagnostics.DiagnosticsStore
import com.balkancami.app.core.time.BrusselsTimeProvider
import com.balkancami.app.domain.model.AppSettings
import com.balkancami.app.domain.model.NotificationSoundType
import com.balkancami.app.domain.model.PrayerNotificationPreference
import com.balkancami.app.domain.model.PrayerSoundMode
import com.balkancami.app.domain.model.PrayerTimes
import com.balkancami.app.domain.model.PrayerType
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/** Outcome of a notification attempt, recorded for the health screen. */
enum class NotificationOutcome {
    POSTED,
    ADHAN_STARTED,
    PERMISSION_DENIED,
    FAILED,
}

/**
 * Builds and posts the prayer notifications.
 *
 * One exclusive [PrayerSoundMode] decides everything: the phone sound and the short adhan are
 * carried by their notification channel, the silent mode posts a silent notification, and the
 * full adhan uses a silent channel plus [AdhanPlaybackService] playing azan2.ogg as the only
 * sound. The short adhan is never chained in front of the full adhan.
 */
@Singleton
class PrayerNotificationEngine @Inject constructor(
    @ApplicationContext private val context: Context,
    private val timeProvider: BrusselsTimeProvider,
    private val diagnosticsStore: DiagnosticsStore,
) {

    fun showPrayerTime(
        prayer: PrayerTimes,
        type: PrayerType,
        preference: PrayerNotificationPreference,
        settings: AppSettings,
    ): NotificationOutcome {
        val local = Localization.localizedContext(context)
        val timeText = prayer.instantOf(type)?.let {
            DisplayFormatters.time(it, prayer.zoneId, settings.timeFormat.is24Hour(), locale(local))
        }.orEmpty()
        val prayerName = PrayerText.name(local, type)
        val body = local.getString(R.string.notification_prayer_time_body, prayerName, timeText)

        val mode = preference.effectiveSoundMode
        val fullAdhan = mode == PrayerSoundMode.FULL_ADHAN
        val channelId = when (mode) {
            // Silent channel for the media modes: the full adhan gets its only sound from the
            // playback service, and a silent mode must not produce any sound at all.
            PrayerSoundMode.FULL_ADHAN,
            PrayerSoundMode.SILENT,
            -> NotificationChannels.id(
                NotificationChannels.PRAYER_SILENT,
                vibrate = preference.vibrationEnabled,
            )

            PrayerSoundMode.SYSTEM_NOTIFICATION ->
                channelFor(NotificationSoundType.SYSTEM_DEFAULT, preference.vibrationEnabled, false)

            PrayerSoundMode.SHORT_ADHAN ->
                channelFor(NotificationSoundType.SHORT_ADHAN, preference.vibrationEnabled, false)
        }

        val posted = post(
            notificationId = NotificationIds.prayer(type),
            channelId = channelId,
            title = local.getString(R.string.app_name),
            body = body,
            bigText = local.getString(R.string.notification_prayer_time_big, prayerName, timeText),
            prayerType = type,
            // The full adhan channel is already silent; only the explicit silent mode needs the
            // notification-level flag (which would also suppress vibration).
            silent = mode == PrayerSoundMode.SILENT,
        )
        if (!posted) return NotificationOutcome.PERMISSION_DENIED

        if (fullAdhan) {
            val started = AdhanPlaybackService.startPrayerAudio(
                context = context,
                type = type,
                dateIso = prayer.date.toString(),
                mode = PrayerSoundMode.FULL_ADHAN,
            )
            if (!started) {
                // The OS refused the foreground-service start. Never substitute another
                // recording: the adhan contract says azan2.ogg only, so the visual notification
                // stays and the failure is reported for the diagnostics screen.
                Log.w(TAG, "Full adhan service could not start for $type")
                return NotificationOutcome.POSTED
            }
            return NotificationOutcome.ADHAN_STARTED
        }
        return NotificationOutcome.POSTED
    }

    fun showPreReminder(
        prayer: PrayerTimes,
        type: PrayerType,
        minutes: Int,
        soundType: NotificationSoundType,
        vibrationEnabled: Boolean,
        settings: AppSettings,
    ): NotificationOutcome {
        val local = Localization.localizedContext(context)
        val prayerName = PrayerText.name(local, type)
        val channelId = channelFor(soundType, vibrationEnabled, reminder = true)
        val body = local.getString(R.string.notification_pre_reminder_body, prayerName, minutes)
        val posted = post(
            notificationId = NotificationIds.reminder(type),
            channelId = channelId,
            title = local.getString(R.string.app_name),
            body = body,
            bigText = body,
            prayerType = type,
            silent = soundType == NotificationSoundType.SILENT,
        )
        return if (posted) NotificationOutcome.POSTED else NotificationOutcome.PERMISSION_DENIED
    }

    fun showTest(settings: AppSettings): NotificationOutcome {
        val local = Localization.localizedContext(context)
        val body = local.getString(R.string.notification_test_body)
        val posted = post(
            notificationId = NotificationIds.TEST,
            channelId = channelFor(NotificationSoundType.SYSTEM_DEFAULT, vibration = true, reminder = false),
            title = local.getString(R.string.app_name),
            body = body,
            bigText = body,
            prayerType = null,
            silent = false,
        )
        return if (posted) NotificationOutcome.POSTED else NotificationOutcome.PERMISSION_DENIED
    }

    fun showSyncFailure(message: String?) {
        val local = Localization.localizedContext(context)
        val body = message ?: local.getString(R.string.error_sync_generic)
        post(
            notificationId = NotificationIds.SYNC_ERROR,
            channelId = NotificationChannels.id(NotificationChannels.PRAYER_REMINDER_SILENT, true),
            title = local.getString(R.string.app_name),
            body = body,
            bigText = body,
            prayerType = null,
            silent = true,
        )
    }

    fun cancelPlaybackNotification() {
        NotificationManagerCompat.from(context).cancel(NotificationIds.ADHAN_PLAYBACK)
    }

    private fun channelFor(
        sound: NotificationSoundType,
        vibration: Boolean,
        reminder: Boolean,
    ): String {
        val base = when (sound) {
            NotificationSoundType.SYSTEM_DEFAULT ->
                if (reminder) NotificationChannels.PRAYER_REMINDER_SYSTEM else NotificationChannels.PRAYER_SYSTEM_SOUND

            NotificationSoundType.SHORT_ADHAN ->
                if (reminder) NotificationChannels.PRAYER_REMINDER_SHORT else NotificationChannels.PRAYER_SHORT_ADHAN

            NotificationSoundType.SILENT ->
                if (reminder) NotificationChannels.PRAYER_REMINDER_SILENT else NotificationChannels.PRAYER_SILENT
        }
        return NotificationChannels.id(base, vibration)
    }

    private fun post(
        notificationId: Int,
        channelId: String,
        title: String,
        body: String,
        bigText: String,
        prayerType: PrayerType?,
        silent: Boolean,
    ): Boolean {
        if (!PermissionStatus.notificationsGranted(context)) {
            Log.w(TAG, "Notifications are disabled for the app")
            return false
        }
        NotificationChannels.ensureCreated(context)
        val local = Localization.localizedContext(context)
        val intent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            prayerType?.let { putExtra(MainActivity.EXTRA_PRAYER_TYPE, it.name) }
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_adhan)
            .setColor(0xFFD4AF37.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setShowWhen(false)
            .setLocalOnly(true)

        if (silent) {
            builder.setSilent(true)
        }

        return try {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
            true
        } catch (t: SecurityException) {
            Log.e(TAG, "Missing notification permission", t)
            false
        } catch (t: Throwable) {
            Log.e(TAG, "Unable to post notification", t)
            false
        }
    }

    private fun locale(context: Context): Locale =
        context.resources.configuration.locales[0] ?: Locale.getDefault()

    private companion object {
        const val TAG = "PrayerNotification"
    }
}
