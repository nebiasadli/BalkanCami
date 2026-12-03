package com.balkancami.app.core.push

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Public read-only history served by the Cloudflare Worker
 * (`GET /notifications`). It contains public Facebook page content only: no tokens, no secrets and
 * no user data.
 */
interface MosqueHistoryApi {

    @GET("notifications")
    suspend fun latest(@Query("limit") limit: Int = DEFAULT_LIMIT): NotificationHistoryResponse

    companion object {
        const val DEFAULT_LIMIT = 50
    }
}

@Serializable
data class NotificationHistoryResponse(
    val items: List<NotificationItemDto> = emptyList(),
    val next: String? = null,
)

@Serializable
data class NotificationItemDto(
    @SerialName("id") val id: String? = null,
    @SerialName("event_id") val eventId: String? = null,
    @SerialName("eventId") val eventIdCamel: String? = null,
    @SerialName("type") val type: String? = null,
    @SerialName("notification_type") val notificationType: String? = null,
    @SerialName("title") val title: String? = null,
    @SerialName("message") val message: String? = null,
    @SerialName("permalink") val permalink: String? = null,
    @SerialName("thumbnail_url") val thumbnailUrl: String? = null,
    @SerialName("thumbnailUrl") val thumbnailUrlCamel: String? = null,
    @SerialName("live_status") val liveStatus: String? = null,
    @SerialName("liveStatus") val liveStatusCamel: String? = null,
    @SerialName("published_at") val publishedAt: String? = null,
    @SerialName("publishedAt") val publishedAtCamel: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
) {
    val stableId: String? get() = eventId ?: eventIdCamel ?: id
    val rawType: String? get() = type ?: notificationType
    val rawThumbnail: String? get() = thumbnailUrl ?: thumbnailUrlCamel
    val rawLiveStatus: String? get() = liveStatus ?: liveStatusCamel
    val rawPublishedAt: String? get() = publishedAt ?: publishedAtCamel ?: createdAt
}
