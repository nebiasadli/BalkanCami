package com.balkancami.app.domain.model

/** Category of a mosque push notification coming from the Facebook page. */
enum class MosqueNotificationType {
    POST,
    LIVE,
    ;

    companion object {
        fun fromRaw(raw: String?): MosqueNotificationType? = when (raw?.lowercase()) {
            "live", "live_video", "live_videos" -> LIVE
            "post", "feed", "share" -> POST
            else -> null
        }
    }
}

/**
 * One Facebook post / live stream notification shown in the in-app notification centre.
 *
 * [eventId] is stable across FCM pushes and the Cloudflare history API, so the same event can never
 * be stored or shown twice. Facebook content is only referenced by its verified permalink; no
 * Facebook profile data is stored.
 */
data class MosqueNotification(
    val eventId: String,
    val type: MosqueNotificationType,
    val title: String,
    val message: String,
    val permalink: String?,
    val thumbnailUrl: String?,
    val liveStatus: String?,
    val publishedAtEpochMillis: Long,
    val isRead: Boolean,
) {
    val isLiveNow: Boolean
        get() = type == MosqueNotificationType.LIVE &&
            liveStatus?.equals("LIVE", ignoreCase = true) == true
}
