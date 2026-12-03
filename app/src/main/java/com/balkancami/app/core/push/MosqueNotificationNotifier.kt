package com.balkancami.app.core.push

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.balkancami.app.R
import com.balkancami.app.core.common.Localization
import com.balkancami.app.core.notifications.NotificationChannels
import com.balkancami.app.core.notifications.PermissionStatus
import com.balkancami.app.domain.model.MosqueNotification
import com.balkancami.app.domain.model.MosqueNotificationType
import com.balkancami.app.domain.repository.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs

/**
 * Posts the Facebook / mosque push notifications.
 *
 * They use dedicated channels that never contain the adhan recordings, they respect the user's
 * sound, vibration and category switches, and they open the verified Facebook permalink.
 */
@Singleton
class MosqueNotificationNotifier @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
) {

    // Permission is checked below with NotificationManagerCompat before notify().
    @SuppressLint("MissingPermission")
    suspend fun show(notification: MosqueNotification) {
        val settings = settingsRepository.currentMosqueNotifications()
        val isLive = notification.type == MosqueNotificationType.LIVE
        if (isLive && !settings.liveEnabled) return
        if (!isLive && !settings.postsEnabled) return
        if (!PermissionStatus.notificationsGranted(context)) return

        NotificationChannels.ensureCreated(context)
        val local = Localization.localizedContext(context)
        val channelId = NotificationChannels.mosqueChannel(
            live = isLive,
            soundEnabled = settings.soundEnabled,
            vibrationEnabled = settings.vibrationEnabled,
        )
        val title = local.getString(
            if (isLive) R.string.mosque_live_title else R.string.mosque_post_title
        )
        val fallbackBody = local.getString(
            if (isLive) R.string.mosque_live_body else R.string.mosque_post_body
        )
        val body = notification.message.ifBlank { fallbackBody }
        val url = FacebookLinkValidator.linkOf(notification)

        val openIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId(notification.eventId),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_adhan)
            .setColor(0xFFD4AF37.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_SOCIAL)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setShowWhen(true)
            .setWhen(notification.publishedAtEpochMillis)
            .setLocalOnly(true)

        runCatching {
            NotificationManagerCompat.from(context)
                .notify(notificationId(notification.eventId), builder.build())
        }.onFailure { Log.w(TAG, "Unable to post mosque notification") }
    }

    private fun notificationId(eventId: String): Int =
        MOSQUE_ID_BASE + abs(eventId.hashCode()) % MOSQUE_ID_RANGE

    private companion object {
        const val TAG = "MosqueNotification"
        const val MOSQUE_ID_BASE = 3000
        const val MOSQUE_ID_RANGE = 900
    }
}
