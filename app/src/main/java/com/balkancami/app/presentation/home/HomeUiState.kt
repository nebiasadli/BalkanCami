package com.balkancami.app.presentation.home

import com.balkancami.app.core.common.PrayerError
import com.balkancami.app.domain.model.AppSettings
import com.balkancami.app.domain.model.CalendarCoverage
import com.balkancami.app.domain.model.GlobalNotificationPreference
import com.balkancami.app.domain.model.MosqueNotification
import com.balkancami.app.domain.model.NextPrayer
import com.balkancami.app.domain.model.PrayerNotificationPreference
import com.balkancami.app.domain.model.PrayerTimes
import com.balkancami.app.domain.model.PrayerType

/** One row of the home screen prayer list. */
data class PrayerRowUi(
    val type: PrayerType,
    val timeText: String,
    val imsakText: String?,
    val preference: PrayerNotificationPreference,
    val isNext: Boolean,
)

data class HomeUiState(
    val loading: Boolean = true,
    val settings: AppSettings = AppSettings.DEFAULT,
    val preferences: GlobalNotificationPreference = GlobalNotificationPreference.DEFAULT,
    val today: PrayerTimes? = null,
    val nextPrayer: NextPrayer? = null,
    val rows: List<PrayerRowUi> = emptyList(),
    val progress: Float = 0f,
    val clockText: String = "--:--",
    val dateText: String = "",
    val hijriText: String = "",
    val coverage: CalendarCoverage? = null,
    val lastSyncAtMillis: Long? = null,
    val syncing: Boolean = false,
    val syncError: PrayerError? = null,
    val notificationsGranted: Boolean = false,
    val postNotificationPermissionGranted: Boolean = false,
    val exactAlarmsAllowed: Boolean = false,
    val isOnline: Boolean = false,
    val showOnboarding: Boolean = false,
    val mosqueNotificationsEnabled: Boolean = false,
    val mosqueNotifications: List<MosqueNotification> = emptyList(),
    val mosqueUnreadCount: Int = 0,
) {
    val hasData: Boolean get() = today != null
    val countdownText: String get() = com.balkancami.app.core.common.DisplayFormatters.countdown(
        nextPrayer?.remainingSeconds ?: 0L
    )
}
