package com.balkancami.app.core.audio

import android.content.Context
import android.media.MediaMetadataRetriever
import android.media.RingtoneManager
import android.net.Uri
import android.provider.Settings
import com.balkancami.app.R

/**
 * Access to the two bundled recordings and to the phone's own notification sound.
 *
 * azan1.ogg is only ever a short notification sound (≈20 s); azan2.ogg is only ever the full adhan
 * (≈2 min 59 s). Both stay embedded in the APK so they work without any network connection.
 */
object AdhanResources {

    fun shortAdhanUri(context: Context): Uri = rawUri(context, R.raw.azan1)

    fun fullAdhanUri(context: Context): Uri = rawUri(context, R.raw.azan2)

    /**
     * The phone's current default notification sound, used only when the user chooses it.
     *
     * The "actual" URI is the concrete media item behind the system setting. A notification
     * channel needs a playable source: the plain Settings pointer resolves to the system setting
     * itself and is not played by every ROM, which left the phone-sound channels silent.
     */
    fun systemNotificationUri(context: Context): Uri =
        RingtoneManager.getActualDefaultRingtoneUri(context, RingtoneManager.TYPE_NOTIFICATION)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ?: Settings.System.DEFAULT_NOTIFICATION_URI

    fun rawUri(context: Context, resourceId: Int): Uri =
        Uri.parse("android.resource://${context.packageName}/$resourceId")

    fun isAvailable(context: Context, resourceId: Int): Boolean = runCatching {
        context.resources.openRawResourceFd(resourceId).use { it != null }
    }.getOrDefault(false)

    /** Duration in milliseconds, or null when the file cannot be inspected. */
    fun durationMillis(context: Context, resourceId: Int): Long? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, rawUri(context, resourceId))
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
        } catch (t: Throwable) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    fun shortAdhanAvailable(context: Context): Boolean = isAvailable(context, R.raw.azan1)

    fun fullAdhanAvailable(context: Context): Boolean = isAvailable(context, R.raw.azan2)
}
