package com.balkancami.app.core.push

import com.balkancami.app.BuildConfig
import com.balkancami.app.domain.model.MosqueNotificationSettings
import com.google.android.gms.tasks.Task
import com.google.firebase.messaging.FirebaseMessaging
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

/**
 * FCM topic subscriptions for the Facebook page notifications.
 *
 * Production and debug topics are strictly separated so a test push can never reach real users.
 * Prayer notifications never use FCM, so a failed subscription never affects the prayer alarms.
 */
object NotificationTopics {

    const val POSTS = "balkan_cami_facebook_posts"
    const val LIVE = "balkan_cami_facebook_live"
    const val DEBUG_POSTS = "balkan_cami_debug_posts"
    const val DEBUG_LIVE = "balkan_cami_debug_live"

    fun postsTopic(debug: Boolean = BuildConfig.DEBUG): String =
        if (debug) DEBUG_POSTS else POSTS

    fun liveTopic(debug: Boolean = BuildConfig.DEBUG): String =
        if (debug) DEBUG_LIVE else LIVE

    /** Subscribes or unsubscribes the two categories to match the stored preferences. */
    suspend fun sync(settings: MosqueNotificationSettings, debug: Boolean = BuildConfig.DEBUG) {
        val messaging = runCatching { FirebaseMessaging.getInstance() }.getOrNull() ?: return
        runCatching {
            apply(messaging, postsTopic(debug), settings.postsEnabled)
            apply(messaging, liveTopic(debug), settings.liveEnabled)
        }
    }

    private suspend fun apply(messaging: FirebaseMessaging, topic: String, enabled: Boolean) {
        runCatching {
            if (enabled) {
                messaging.subscribeToTopic(topic).awaitUnit()
            } else {
                messaging.unsubscribeFromTopic(topic).awaitUnit()
            }
        }
    }

    private suspend fun Task<*>.awaitUnit() = suspendCancellableCoroutine { continuation ->
        addOnCompleteListener { task ->
            if (!continuation.isActive) return@addOnCompleteListener
            if (task.isSuccessful) {
                continuation.resume(Unit)
            } else {
                continuation.resumeWithException(
                    task.exception ?: IllegalStateException("FCM topic request failed")
                )
            }
        }
    }
}
