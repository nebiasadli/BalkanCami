package com.balkancami.app.data.repository

import com.balkancami.app.core.database.MosqueNotificationDao
import com.balkancami.app.core.database.MosqueNotificationEntity
import com.balkancami.app.core.push.MosqueHistoryApi
import com.balkancami.app.core.push.FacebookLinkValidator
import com.balkancami.app.core.time.BrusselsTimeProvider
import com.balkancami.app.domain.model.MosqueNotification
import com.balkancami.app.domain.model.MosqueNotificationType
import com.balkancami.app.domain.repository.MosqueNotificationRepository
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class MosqueNotificationRepositoryImpl @Inject constructor(
    private val dao: MosqueNotificationDao,
    private val api: MosqueHistoryApi,
    private val timeProvider: BrusselsTimeProvider,
) : MosqueNotificationRepository {

    override fun observeLatest(limit: Int): Flow<List<MosqueNotification>> =
        dao.observeLatest(limit).map { rows -> rows.map { it.toDomain() } }

    override fun observeUnreadCount(): Flow<Int> = dao.observeUnreadCount()

    override suspend fun store(notification: MosqueNotification): Boolean {
        val rowId = dao.insert(notification.toEntity())
        return rowId != -1L
    }

    override suspend fun refreshFromServer(): Result<Int> = runCatching {
        val now = timeProvider.instant().toEpochMilli()
        val response = api.latest(MosqueNotificationRepository.DEFAULT_LIMIT)
        var added = 0
        response.items.forEach { item ->
            val eventId = item.stableId?.takeIf { it.isNotBlank() } ?: return@forEach
            val type = MosqueNotificationType.fromRaw(item.rawType) ?: return@forEach
            val published = item.rawPublishedAt?.let { parseInstant(it) } ?: now
            val inserted = dao.insert(
                MosqueNotificationEntity(
                    eventId = eventId,
                    type = type.name,
                    title = item.title.orEmpty(),
                    message = item.message.orEmpty(),
                    permalink = FacebookLinkValidator.sanitize(item.permalink),
                    thumbnailUrl = item.rawThumbnail,
                    liveStatus = item.rawLiveStatus,
                    publishedAtEpochMillis = published,
                    receivedAtEpochMillis = now,
                    isRead = false,
                )
            )
            if (inserted != -1L) {
                added++
            } else if (item.rawLiveStatus != null) {
                // An already cached live item may have ended since the last sync; only its status
                // changes, isRead is deliberately preserved.
                dao.updateLiveStatus(eventId, item.rawLiveStatus)
            }
        }
        prune()
        added
    }

    override suspend fun updateLiveStatus(eventId: String, liveStatus: String?) {
        if (eventId.isBlank()) return
        dao.updateLiveStatus(eventId, liveStatus)
    }

    override suspend fun markRead(eventId: String) = dao.markRead(eventId)

    override suspend fun markAllRead() = dao.markAllRead()

    override suspend fun prune() {
        val cutoff = timeProvider.instant()
            .minusSeconds(RETENTION_DAYS * 24L * 60L * 60L)
            .toEpochMilli()
        dao.deleteOlderThan(cutoff)
        dao.trimTo(MosqueNotificationRepository.MAX_STORED)
    }

    private fun parseInstant(raw: String): Long? = runCatching {
        Instant.parse(raw).toEpochMilli()
    }.recoverCatching {
        java.time.OffsetDateTime.parse(raw).toInstant().toEpochMilli()
    }.getOrNull()

    private fun MosqueNotificationEntity.toDomain(): MosqueNotification = MosqueNotification(
        eventId = eventId,
        type = MosqueNotificationType.fromRaw(type) ?: MosqueNotificationType.POST,
        title = title,
        message = message,
        permalink = permalink,
        thumbnailUrl = thumbnailUrl,
        liveStatus = liveStatus,
        publishedAtEpochMillis = publishedAtEpochMillis,
        isRead = isRead,
    )

    private fun MosqueNotification.toEntity(): MosqueNotificationEntity = MosqueNotificationEntity(
        eventId = eventId,
        type = type.name,
        title = title,
        message = message,
        permalink = FacebookLinkValidator.sanitize(permalink),
        thumbnailUrl = thumbnailUrl,
        liveStatus = liveStatus,
        publishedAtEpochMillis = publishedAtEpochMillis,
        receivedAtEpochMillis = timeProvider.instant().toEpochMilli(),
        isRead = isRead,
    )

    private companion object {
        const val RETENTION_DAYS = 90L
    }
}
