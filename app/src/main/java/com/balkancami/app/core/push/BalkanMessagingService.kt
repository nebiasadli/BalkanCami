package com.balkancami.app.core.push

import com.balkancami.app.di.ApplicationScope
import com.balkancami.app.domain.model.MosqueNotification
import com.balkancami.app.domain.model.MosqueNotificationType
import com.balkancami.app.domain.repository.MosqueNotificationRepository
import com.balkancami.app.domain.repository.SettingsRepository
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import dagger.hilt.android.AndroidEntryPoint
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Receives the Facebook post / live stream pushes.
 *
 * Every payload is deduplicated by `event_id` (Room primary key) before a notification is shown, so
 * a retried FCM delivery or a history sync can never produce a duplicate alert. Prayer reminders
 * are deliberately not routed through FCM.
 */
@AndroidEntryPoint
class BalkanMessagingService : FirebaseMessagingService() {

    @Inject
    lateinit var repository: MosqueNotificationRepository

    @Inject
    lateinit var notifier: MosqueNotificationNotifier

    @Inject
    lateinit var settingsRepository: SettingsRepository

    @Inject
    @ApplicationScope
    lateinit var applicationScope: CoroutineScope

    override fun onNewToken(token: String) {
        applicationScope.launch {
            runCatching {
                NotificationTopics.sync(settingsRepository.currentMosqueNotifications())
            }
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        val data = message.data
        val type = MosqueNotificationType.fromRaw(
            data[KEY_TYPE] ?: data[KEY_TYPE_ALT] ?: data[KEY_LIVE_STATUS]?.let { "live" }
        ) ?: return
        val eventId = data[KEY_EVENT_ID]?.takeIf { it.isNotBlank() }
            ?: message.messageId?.takeIf { it.isNotBlank() }
            ?: return
        val published = (data[KEY_CREATED_AT] ?: data[KEY_PUBLISHED_AT])?.let(::parseMillis)
            ?: System.currentTimeMillis()
        val notification = MosqueNotification(
            eventId = eventId,
            type = type,
            title = data[KEY_TITLE] ?: message.notification?.title.orEmpty(),
            message = data[KEY_MESSAGE] ?: message.notification?.body.orEmpty(),
            permalink = FacebookLinkValidator.sanitize(
                data[KEY_VERIFIED_URL] ?: data[KEY_PERMALINK]
            ),
            thumbnailUrl = data[KEY_THUMBNAIL]?.takeIf { it.startsWith("https://") },
            liveStatus = data[KEY_LIVE_STATUS],
            publishedAtEpochMillis = published,
            isRead = false,
        )

        applicationScope.launch {
            val stored = runCatching { repository.store(notification) }.getOrDefault(false)
            if (stored) {
                if (message.notification == null) {
                    runCatching { repository.prune() }
                    runCatching { notifier.show(notification) }
                }
            } else {
                // Known event: an ENDED update for a live stream must still reach the cached row,
                // without touching its isRead flag or showing a second alert.
                notification.liveStatus?.let { status ->
                    runCatching { repository.updateLiveStatus(notification.eventId, status) }
                }
            }
        }
    }

    private fun parseMillis(raw: String): Long? = runCatching {
        Instant.parse(raw).toEpochMilli()
    }.recoverCatching {
        raw.toLong()
    }.getOrNull()

    private companion object {
        const val KEY_EVENT_ID = "event_id"
        const val KEY_TYPE = "notification_type"
        const val KEY_TYPE_ALT = "type"
        const val KEY_TITLE = "title"
        const val KEY_MESSAGE = "message"
        const val KEY_VERIFIED_URL = "verified_url"
        const val KEY_PERMALINK = "permalink"
        const val KEY_THUMBNAIL = "thumbnail_url"
        const val KEY_LIVE_STATUS = "live_status"
        const val KEY_CREATED_AT = "created_at"
        const val KEY_PUBLISHED_AT = "published_at"
    }
}
