package com.balkancami.app.core.push

import android.content.Context
import android.net.Uri
import com.balkancami.app.domain.model.MosqueNotification

/**
 * Validates Facebook links before they are stored or opened.
 *
 * Only https URLs on a Facebook host are accepted, so a tampered push payload can never make the
 * app open an arbitrary (or javascript:) URL.
 */
object FacebookLinkValidator {

    private val allowedHosts = setOf(
        "facebook.com",
        "www.facebook.com",
        "m.facebook.com",
        "mbasic.facebook.com",
        "fb.watch",
        "www.fb.watch",
    )

    fun sanitize(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val uri = runCatching { Uri.parse(raw.trim()) }.getOrNull() ?: return null
        if (!uri.scheme.equals("https", ignoreCase = true)) return null
        val host = uri.host?.lowercase() ?: return null
        if (host !in allowedHosts) return null
        return uri.toString()
    }

    /** True when the Facebook app (or a browser) can be asked to open the link. */
    fun canOpen(context: Context, url: String): Boolean = runCatching {
        val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, Uri.parse(url))
        intent.resolveActivity(context.packageManager) != null
    }.getOrDefault(false)

    val fallbackPage: String get() = com.balkancami.app.domain.model.MosqueInfo.FACEBOOK_URL

    fun linkOf(notification: MosqueNotification): String =
        sanitize(notification.permalink) ?: fallbackPage
}
