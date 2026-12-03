package com.balkancami.app.core.notifications

import com.balkancami.app.domain.model.PrayerType

/** Stable notification ids, kept clear of the adhan playback notification id. */
object NotificationIds {

    const val ADHAN_PLAYBACK = 5000
    const val TEST = 2900
    const val PERMISSION_HINT = 2950
    const val SYNC_ERROR = 2960

    fun prayer(type: PrayerType): Int = 2000 + type.ordinal

    fun reminder(type: PrayerType): Int = 2100 + type.ordinal
}
