package com.balkancami.app.domain.repository

import com.balkancami.app.domain.model.MosqueNotification
import kotlinx.coroutines.flow.Flow

/**
 * Mosque (Facebook) notification history.
 *
 * The Room cache is the single source of truth for the UI, so the notification centre keeps
 * working offline. [refreshFromServer] only merges public page content from the Cloudflare Worker.
 */
interface MosqueNotificationRepository {

    fun observeLatest(limit: Int = DEFAULT_LIMIT): Flow<List<MosqueNotification>>

    fun observeUnreadCount(): Flow<Int>

    /** Stores a push payload; returns false when the event id was already known. */
    suspend fun store(notification: MosqueNotification): Boolean

    /** Pulls the server history. Returns the number of newly stored items. */
    suspend fun refreshFromServer(): Result<Int>

    /**
     * Updates only the live status of an existing item (LIVE -> ENDED). The read flag, title and
     * message are preserved, so an item the user already opened stays read.
     */
    suspend fun updateLiveStatus(eventId: String, liveStatus: String?)

    suspend fun markRead(eventId: String)

    suspend fun markAllRead()

    /** Keeps at most [MAX_STORED] records, matching the backend retention policy. */
    suspend fun prune()

    companion object {
        const val DEFAULT_LIMIT = 50
        const val HOME_LIMIT = 3
        const val MAX_STORED = 500
    }
}
