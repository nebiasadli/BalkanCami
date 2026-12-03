package com.balkancami.app.core.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import com.balkancami.app.R
import com.balkancami.app.core.audio.AdhanResources

/**
 * Notification channels.
 *
 * Android fixes a channel's sound and vibration the first time it is created, so the three
 * notification sound modes are three separate channels. Android also drives vibration from the
 * channel on API 26+, therefore a variant channel without vibration is created when the user
 * switches vibration off for a prayer; this is the only way to honour that toggle.
 *
 * Channels are created once and never deleted or recreated, so the user's system level choices
 * survive app updates.
 */
object NotificationChannels {

    const val PRAYER_SYSTEM_SOUND = "prayer_system_sound"
    const val PRAYER_SHORT_ADHAN = "prayer_short_adhan"
    const val PRAYER_SILENT = "prayer_silent"
    const val PRAYER_REMINDER_SYSTEM = "prayer_reminder_system"
    const val PRAYER_REMINDER_SHORT = "prayer_reminder_short"
    const val PRAYER_REMINDER_SILENT = "prayer_reminder_silent"
    const val ADHAN_PLAYBACK = "adhan_playback"

    /** Facebook / mosque channels. They never use the adhan recordings. */
    const val MOSQUE_POSTS = "mosque_posts"
    const val MOSQUE_LIVE = "mosque_live"
    const val MOSQUE_POSTS_SILENT = "mosque_posts_silent"
    const val MOSQUE_LIVE_SILENT = "mosque_live_silent"

    private const val NO_VIBRATION_SUFFIX = "_no_vibration"

    private val prayerChannels = listOf(
        PRAYER_SYSTEM_SOUND,
        PRAYER_SHORT_ADHAN,
        PRAYER_SILENT,
        PRAYER_REMINDER_SYSTEM,
        PRAYER_REMINDER_SHORT,
        PRAYER_REMINDER_SILENT,
    )

    /** Channel id honouring the vibration preference. */
    fun id(base: String, vibrate: Boolean): String =
        if (vibrate) base else base + NO_VIBRATION_SUFFIX

    fun ensureCreated(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val shortAdhanUri = AdhanResources.shortAdhanUri(context)
        val systemUri = Settings.System.DEFAULT_NOTIFICATION_URI

        for (vibrate in listOf(true, false)) {
            createChannel(
                context = context,
                manager = manager,
                id = id(PRAYER_SYSTEM_SOUND, vibrate),
                nameRes = R.string.channel_prayer_system_name,
                descriptionRes = R.string.channel_prayer_system_description,
                soundUri = systemUri,
                attributes = attributes,
                vibrate = vibrate,
                importance = NotificationManager.IMPORTANCE_HIGH,
            )
            createChannel(
                context = context,
                manager = manager,
                id = id(PRAYER_SHORT_ADHAN, vibrate),
                nameRes = R.string.channel_prayer_short_name,
                descriptionRes = R.string.channel_prayer_short_description,
                soundUri = shortAdhanUri,
                attributes = attributes,
                vibrate = vibrate,
                importance = NotificationManager.IMPORTANCE_HIGH,
            )
            createChannel(
                context = context,
                manager = manager,
                id = id(PRAYER_SILENT, vibrate),
                nameRes = R.string.channel_prayer_silent_name,
                descriptionRes = R.string.channel_prayer_silent_description,
                soundUri = null,
                attributes = attributes,
                vibrate = vibrate,
                importance = NotificationManager.IMPORTANCE_HIGH,
            )
            createChannel(
                context = context,
                manager = manager,
                id = id(PRAYER_REMINDER_SYSTEM, vibrate),
                nameRes = R.string.channel_reminder_system_name,
                descriptionRes = R.string.channel_reminder_system_description,
                soundUri = systemUri,
                attributes = attributes,
                vibrate = vibrate,
                importance = NotificationManager.IMPORTANCE_DEFAULT,
            )
            createChannel(
                context = context,
                manager = manager,
                id = id(PRAYER_REMINDER_SHORT, vibrate),
                nameRes = R.string.channel_reminder_short_name,
                descriptionRes = R.string.channel_reminder_short_description,
                soundUri = shortAdhanUri,
                attributes = attributes,
                vibrate = vibrate,
                importance = NotificationManager.IMPORTANCE_DEFAULT,
            )
            createChannel(
                context = context,
                manager = manager,
                id = id(PRAYER_REMINDER_SILENT, vibrate),
                nameRes = R.string.channel_reminder_silent_name,
                descriptionRes = R.string.channel_reminder_silent_description,
                soundUri = null,
                attributes = attributes,
                vibrate = vibrate,
                importance = NotificationManager.IMPORTANCE_DEFAULT,
            )
        }

        // Mosque channels: phone notification sound or silent, never the adhan recordings.
        for (vibrate in listOf(true, false)) {
            createChannel(
                context = context,
                manager = manager,
                id = id(MOSQUE_POSTS, vibrate),
                nameRes = R.string.channel_mosque_posts_name,
                descriptionRes = R.string.channel_mosque_posts_description,
                soundUri = systemUri,
                attributes = attributes,
                vibrate = vibrate,
                importance = NotificationManager.IMPORTANCE_DEFAULT,
            )
            createChannel(
                context = context,
                manager = manager,
                id = id(MOSQUE_LIVE, vibrate),
                nameRes = R.string.channel_mosque_live_name,
                descriptionRes = R.string.channel_mosque_live_description,
                soundUri = systemUri,
                attributes = attributes,
                vibrate = vibrate,
                importance = NotificationManager.IMPORTANCE_HIGH,
            )
            createChannel(
                context = context,
                manager = manager,
                id = id(MOSQUE_POSTS_SILENT, vibrate),
                nameRes = R.string.channel_mosque_posts_silent_name,
                descriptionRes = R.string.channel_mosque_posts_silent_description,
                soundUri = null,
                attributes = attributes,
                vibrate = vibrate,
                importance = NotificationManager.IMPORTANCE_DEFAULT,
            )
            createChannel(
                context = context,
                manager = manager,
                id = id(MOSQUE_LIVE_SILENT, vibrate),
                nameRes = R.string.channel_mosque_live_silent_name,
                descriptionRes = R.string.channel_mosque_live_silent_description,
                soundUri = null,
                attributes = attributes,
                vibrate = vibrate,
                importance = NotificationManager.IMPORTANCE_HIGH,
            )
        }

        // Playback channel only hosts the "Ezan okunuyor" media notification: no sound of its own.
        createChannel(
            context = context,
            manager = manager,
            id = ADHAN_PLAYBACK,
            nameRes = R.string.channel_adhan_playback_name,
            descriptionRes = R.string.channel_adhan_playback_description,
            soundUri = null,
            attributes = attributes,
            vibrate = false,
            importance = NotificationManager.IMPORTANCE_LOW,
        )
    }

    private fun createChannel(
        context: Context,
        manager: NotificationManager,
        id: String,
        nameRes: Int,
        descriptionRes: Int,
        soundUri: Uri?,
        attributes: AudioAttributes,
        vibrate: Boolean,
        importance: Int,
    ) {
        if (manager.getNotificationChannel(id) != null) return
        val channel = NotificationChannel(id, context.getString(nameRes), importance).apply {
            description = context.getString(descriptionRes)
            setSound(soundUri, attributes)
            enableVibration(vibrate)
            if (vibrate) {
                vibrationPattern = longArrayOf(0, 350, 250, 350)
            }
            enableLights(false)
            setShowBadge(true)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        }
        manager.createNotificationChannel(channel)
    }

    fun isEnabled(context: Context, id: String): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
        val manager = context.getSystemService(NotificationManager::class.java) ?: return false
        val channel = manager.getNotificationChannel(id) ?: return true
        val appEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        return appEnabled && channel.importance != NotificationManager.IMPORTANCE_NONE
    }

    /** All logical prayer channels, used by the diagnostics screen. */
    fun prayerChannelIds(): List<String> = prayerChannels

    /** Channel id for a Facebook post / live stream, honouring the mosque sound preferences. */
    fun mosqueChannel(
        live: Boolean,
        soundEnabled: Boolean,
        vibrationEnabled: Boolean,
    ): String {
        val base = when {
            live && soundEnabled -> MOSQUE_LIVE
            live -> MOSQUE_LIVE_SILENT
            soundEnabled -> MOSQUE_POSTS
            else -> MOSQUE_POSTS_SILENT
        }
        return id(base, vibrationEnabled)
    }

    /** True when both mosque categories add up to no channel at all. */
    fun mosqueChannelsExist(context: Context): Boolean {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return false
        return manager.getNotificationChannel(id(MOSQUE_POSTS, true)) != null
    }
}
