package com.balkancami.app.presentation.common

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Flare
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.balkancami.app.R
import com.balkancami.app.domain.model.NotificationSoundType
import com.balkancami.app.domain.model.PrayerNotificationPreference
import com.balkancami.app.domain.model.PrayerSoundMode
import com.balkancami.app.domain.model.PrayerType

/** Visual identity of each prayer time. */
fun PrayerType.icon(): ImageVector = when (this) {
    PrayerType.FAJR -> Icons.Rounded.NightlightRound
    PrayerType.SUNRISE -> Icons.Rounded.WbSunny
    PrayerType.DHUHR -> Icons.Rounded.LightMode
    PrayerType.ASR -> Icons.Rounded.Flare
    PrayerType.MAGHRIB -> Icons.Rounded.WbTwilight
    PrayerType.ISHA -> Icons.Rounded.NightsStay
}

@androidx.annotation.StringRes
fun PrayerType.nameRes(): Int = when (this) {
    PrayerType.FAJR -> R.string.prayer_fajr
    PrayerType.SUNRISE -> R.string.prayer_sunrise
    PrayerType.DHUHR -> R.string.prayer_dhuhr
    PrayerType.ASR -> R.string.prayer_asr
    PrayerType.MAGHRIB -> R.string.prayer_maghrib
    PrayerType.ISHA -> R.string.prayer_isha
}

@Composable
fun PrayerType.localizedName(): String = androidx.compose.ui.res.stringResource(nameRes())

@androidx.annotation.StringRes
fun NotificationSoundType.labelRes(): Int = when (this) {
    NotificationSoundType.SYSTEM_DEFAULT -> R.string.sound_system_default
    NotificationSoundType.SHORT_ADHAN -> R.string.sound_short_adhan
    NotificationSoundType.SILENT -> R.string.sound_silent
}

/** Label of the single, exclusive sound mode shown on the sound cards. */
@androidx.annotation.StringRes
fun PrayerSoundMode.labelRes(): Int = when (this) {
    PrayerSoundMode.SYSTEM_NOTIFICATION -> R.string.sound_system_default
    PrayerSoundMode.SHORT_ADHAN -> R.string.sound_short_adhan
    PrayerSoundMode.FULL_ADHAN -> R.string.sound_full_adhan
    PrayerSoundMode.SILENT -> R.string.sound_silent
}

/** Short indicator shown on each prayer card, mirroring the real playback behaviour. */
@Composable
fun PrayerNotificationPreference.soundIndicatorText(): String {
    if (!notificationEnabled) {
        return androidx.compose.ui.res.stringResource(R.string.state_notifications_off)
    }
    return androidx.compose.ui.res.stringResource(effectiveSoundMode.labelRes())
}
