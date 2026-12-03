package com.balkancami.app.core.notifications

import android.content.Context
import com.balkancami.app.R
import com.balkancami.app.domain.model.PrayerType

/** Maps prayer types to localized labels without duplicating resources. */
object PrayerText {

    @androidx.annotation.StringRes
    fun nameRes(type: PrayerType): Int = when (type) {
        PrayerType.FAJR -> R.string.prayer_fajr
        PrayerType.SUNRISE -> R.string.prayer_sunrise
        PrayerType.DHUHR -> R.string.prayer_dhuhr
        PrayerType.ASR -> R.string.prayer_asr
        PrayerType.MAGHRIB -> R.string.prayer_maghrib
        PrayerType.ISHA -> R.string.prayer_isha
    }

    fun name(context: Context, type: PrayerType): String = context.getString(nameRes(type))
}
