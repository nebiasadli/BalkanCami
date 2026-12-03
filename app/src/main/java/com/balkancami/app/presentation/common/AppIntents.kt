package com.balkancami.app.presentation.common

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.balkancami.app.R
import com.balkancami.app.core.common.Localization
import com.balkancami.app.domain.model.MosqueInfo

/**
 * External navigation helpers.
 *
 * The phone button always uses ACTION_DIAL so no CALL_PHONE permission is needed and the user
 * confirms the call. Map and social links fall back to an HTTPS browser intent.
 */
object AppIntents {

    fun dial(context: Context) {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse(MosqueInfo.PHONE_URI))
        startSafely(context, intent)
    }

    fun openUrl(context: Context, url: String) {
        if (url.isBlank()) return
        startSafely(context, Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }

    fun openMaps(context: Context) {
        val geo = Intent(Intent.ACTION_VIEW, Uri.parse(MosqueInfo.mapUri()))
        if (!startSafely(context, geo)) {
            startSafely(context, Intent(Intent.ACTION_VIEW, Uri.parse(MosqueInfo.mapWebUri())))
        }
    }

    fun shareText(context: Context, text: String, chooserTitle: String? = null) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(
            intent,
            chooserTitle ?: context.getString(R.string.share_via),
        )
        startSafely(context, chooser)
    }

    fun shareMosqueInfo(context: Context) {
        val local = Localization.localizedContext(context)
        val text = buildString {
            appendLine(MosqueInfo.NAME)
            appendLine(MosqueInfo.LOCATION_NAME)
            appendLine(local.getString(R.string.mosque_address))
            appendLine(context.getString(R.string.mosque_contact_person, MosqueInfo.CONTACT_NAME))
            appendLine(MosqueInfo.PHONE)
            append(MosqueInfo.FACEBOOK_URL)
            appendLine()
            append(MosqueInfo.TIKTOK_URL)
        }
        shareText(context, text, context.getString(R.string.mosque_share))
    }

    /** Copies an exact value (never translated) and confirms it with a short toast. */
    fun copyToClipboard(context: Context, label: String, value: String, confirmationRes: Int) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            ?: return
        clipboard.setPrimaryClip(ClipData.newPlainText(label, value))
        Toast.makeText(context, confirmationRes, Toast.LENGTH_SHORT).show()
    }

    fun copyAddress(context: Context) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            ?: return
        val address = Localization.localizedContext(context).getString(R.string.mosque_address)
        clipboard.setPrimaryClip(ClipData.newPlainText("Balkan Cami", address))
        Toast.makeText(context, R.string.mosque_address_copied, Toast.LENGTH_SHORT).show()
    }

    fun sharePrayerDay(context: Context, text: String) {
        shareText(context, text, context.getString(R.string.calendar_share))
    }

    private fun startSafely(context: Context, intent: Intent): Boolean {
        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(context, R.string.error_no_app_for_link, Toast.LENGTH_SHORT).show()
            false
        } catch (t: Throwable) {
            Toast.makeText(context, R.string.error_no_app_for_link, Toast.LENGTH_SHORT).show()
            false
        }
    }
}
