package com.balkancami.app.presentation.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.graphics.vector.ImageVector

/** All navigation routes. */
object Routes {
    const val HOME = "home"
    const val CALENDAR = "calendar"
    const val QIBLA = "qibla"
    const val MOSQUE = "mosque"
    const val SETTINGS = "settings"
    const val NOTIFICATIONS = "notifications/{focus}"
    const val AUDIO = "audio"
    const val HEALTH = "health"
    const val ABOUT = "about"
    const val PRIVACY = "privacy"
    const val LICENSES = "licenses"
    const val DONATION = "donation"
    const val NOTIFICATION_CENTER = "notification-center"

    const val FOCUS_NONE = "none"

    fun notifications(focus: String? = null): String = "notifications/${focus ?: FOCUS_NONE}"
}

/** Bottom navigation, in the order shown on the home screen. */
enum class TopLevelDestination(
    val route: String,
    val labelRes: Int,
    val icon: ImageVector,
) {
    PRAYERS(Routes.HOME, com.balkancami.app.R.string.nav_times, Icons.Rounded.Schedule),
    CALENDAR(Routes.CALENDAR, com.balkancami.app.R.string.nav_calendar, Icons.Rounded.CalendarMonth),
    QIBLA(Routes.QIBLA, com.balkancami.app.R.string.nav_qibla, Icons.Rounded.Explore),
    MOSQUE(Routes.MOSQUE, com.balkancami.app.R.string.nav_mosque, Icons.Rounded.AccountBalance),
    SETTINGS(Routes.SETTINGS, com.balkancami.app.R.string.nav_settings, Icons.Rounded.Settings),
    ;

    companion object {
        val routes: Set<String> = entries.map { it.route }.toSet()
    }
}
