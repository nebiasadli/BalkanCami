package com.balkancami.app.presentation.settings

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.balkancami.app.R
import com.balkancami.app.core.common.DisplayFormatters
import com.balkancami.app.core.designsystem.BalkanCard
import com.balkancami.app.core.designsystem.GoldDivider
import com.balkancami.app.core.designsystem.GoldSwitch
import com.balkancami.app.core.designsystem.PillTag
import com.balkancami.app.core.designsystem.SettingRow
import com.balkancami.app.core.designsystem.DiagnosticRow
import com.balkancami.app.core.designsystem.balkanColors
import com.balkancami.app.core.notifications.PermissionStatus
import com.balkancami.app.core.time.PrayerZone
import com.balkancami.app.domain.model.AppLanguage
import com.balkancami.app.domain.model.MosqueInfo
import com.balkancami.app.domain.model.ThemeMode
import com.balkancami.app.domain.model.TimeFormatPreference
import com.balkancami.app.presentation.common.AppIntents
import com.balkancami.app.presentation.common.BalkanSubScreen
import com.balkancami.app.presentation.common.ChoiceDialog
import java.time.Instant
import java.util.Locale

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAudio: () -> Unit,
    onOpenHealth: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenLicenses: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenQibla: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = balkanColors
    val context = LocalContext.current
    val shareAppBody = stringResource(R.string.settings_share_app_body)
    val shareAppTitle = stringResource(R.string.settings_share_app)
    val locale = LocalConfiguration.current.locales[0] ?: Locale.getDefault()

    var dialog by remember { mutableStateOf(SettingsDialog.None) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.onResume()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BalkanSubScreen(
        title = stringResource(R.string.nav_settings),
        onBack = onBack,
    ) {
        // General
        SettingsSection(title = stringResource(R.string.settings_section_general)) {
            SettingRow(
                title = stringResource(R.string.settings_language),
                subtitle = languageLabel(state.settings.language),
                icon = Icons.Rounded.Language,
                onClick = { dialog = SettingsDialog.Language },
                trailing = { Chevron() },
            )
            SettingRow(
                title = stringResource(R.string.settings_theme),
                subtitle = themeLabel(state.settings.themeMode),
                icon = Icons.Rounded.Contrast,
                onClick = { dialog = SettingsDialog.Theme },
                trailing = { Chevron() },
            )
            SettingRow(
                title = stringResource(R.string.settings_time_format),
                subtitle = if (state.settings.timeFormat == TimeFormatPreference.HOUR_24) {
                    stringResource(R.string.settings_time_format_24)
                } else {
                    stringResource(R.string.settings_time_format_12)
                },
                icon = Icons.Rounded.Schedule,
                onClick = { dialog = SettingsDialog.TimeFormat },
                trailing = { Chevron() },
            )
            SettingRow(
                title = stringResource(R.string.settings_animations),
                subtitle = stringResource(R.string.settings_animations_body),
                icon = Icons.Rounded.GraphicEq,
                trailing = {
                    GoldSwitch(
                        checked = state.settings.animationsEnabled,
                        onCheckedChange = viewModel::setAnimationsEnabled,
                    )
                },
            )
        }

        // Prayer times
        SettingsSection(title = stringResource(R.string.settings_section_prayer_times)) {
            DiagnosticRow(
                label = stringResource(R.string.settings_city),
                value = stringResource(R.string.mosque_city),
            )
            DiagnosticRow(
                label = stringResource(R.string.settings_source),
                value = stringResource(R.string.settings_source_prayertime),
            )
            DiagnosticRow(
                label = stringResource(R.string.settings_method),
                value = state.methodLabel?.takeIf { it.isNotBlank() }
                    ?: stringResource(R.string.settings_never),
            )
            DiagnosticRow(
                label = stringResource(R.string.settings_license),
                value = state.licenseLabel?.takeIf { it.isNotBlank() }
                    ?: "CC BY 4.0",
            )
            DiagnosticRow(
                label = stringResource(R.string.settings_last_update),
                value = state.syncMetadata?.lastSyncAtEpochMillis?.let {
                    DisplayFormatters.time(
                        Instant.ofEpochMilli(it),
                        PrayerZone.BRUSSELS,
                        true,
                        locale,
                    ) + " · " + DisplayFormatters.mediumDate(
                        Instant.ofEpochMilli(it).atZone(PrayerZone.BRUSSELS).toLocalDate(),
                        locale,
                    )
                } ?: stringResource(R.string.settings_never),
            )
            SettingRow(
                title = stringResource(R.string.settings_manual_update),
                subtitle = if (state.refreshing) {
                    stringResource(R.string.settings_updating)
                } else {
                    stringResource(R.string.settings_manual_update_body)
                },
                icon = Icons.Rounded.Refresh,
                onClick = viewModel::refreshCalendar,
                trailing = {
                    if (state.refreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = colors.gold,
                        )
                    } else {
                        Chevron()
                    }
                },
            )
            if (state.lastRefreshError != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Warning,
                        contentDescription = null,
                        tint = colors.gold,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.error_network_generic),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Verified,
                    contentDescription = null,
                    tint = colors.textMuted,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.prayer_source_note),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                )
            }
        }

        // One central notification screen: prayer, mosque (Facebook) and system checks.
        SettingsSection(title = stringResource(R.string.settings_section_notifications)) {
            SettingRow(
                title = stringResource(R.string.notifications_title),
                subtitle = stringResource(R.string.settings_notifications_center_body),
                icon = Icons.Rounded.Notifications,
                onClick = onOpenNotifications,
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PillTag(
                            text = if (state.masterEnabled) {
                                stringResource(R.string.state_on)
                            } else {
                                stringResource(R.string.state_off)
                            },
                            emphasised = state.masterEnabled,
                        )
                        Spacer(Modifier.width(6.dp))
                        Chevron()
                    }
                },
            )
        }

        // Qibla always uses the real device position; there is no location picker any more.
        SettingsSection(title = stringResource(R.string.settings_section_qibla)) {
            SettingRow(
                title = stringResource(R.string.qibla_title),
                subtitle = stringResource(R.string.settings_qibla_current_body),
                icon = Icons.Rounded.Explore,
                onClick = onOpenQibla,
                trailing = { Chevron() },
            )
            Text(
                text = stringResource(R.string.settings_qibla_note),
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
            )
        }

        // App
        SettingsSection(title = stringResource(R.string.settings_section_app)) {
            SettingRow(
                title = stringResource(R.string.settings_about),
                icon = Icons.Rounded.Info,
                onClick = onOpenAbout,
                trailing = { Chevron() },
            )
            SettingRow(
                title = stringResource(R.string.settings_privacy),
                icon = Icons.Rounded.Description,
                onClick = onOpenPrivacy,
                trailing = { Chevron() },
            )
            SettingRow(
                title = stringResource(R.string.settings_licenses),
                icon = Icons.Rounded.Description,
                onClick = onOpenLicenses,
                trailing = { Chevron() },
            )
            SettingRow(
                title = stringResource(R.string.settings_share_app),
                icon = Icons.Rounded.Share,
                onClick = {
                    AppIntents.shareText(context, shareAppBody, shareAppTitle)
                },
            )
            SettingRow(
                title = stringResource(R.string.settings_calendar_shortcut),
                icon = Icons.Rounded.CalendarMonth,
                onClick = onOpenCalendar,
                trailing = { Chevron() },
            )
            DiagnosticRow(
                label = stringResource(R.string.settings_version),
                value = state.versionName,
            )
            DiagnosticRow(
                label = stringResource(R.string.settings_copyright_label),
                value = MosqueInfo.COPYRIGHT,
            )
        }

        GoldDivider()
        Text(
            text = stringResource(R.string.settings_footer),
            style = MaterialTheme.typography.labelSmall,
            color = colors.textMuted,
        )
        Spacer(Modifier.height(8.dp))
    }

    when (dialog) {
        SettingsDialog.Language -> ChoiceDialog(
            title = stringResource(R.string.settings_language),
            options = languageOptions(),
            selectedIndex = AppLanguage.entries.indexOf(state.settings.language),
            onSelect = { index ->
                AppLanguage.entries.getOrNull(index)?.let(viewModel::setLanguage)
            },
            onDismiss = { dialog = SettingsDialog.None },
        )

        SettingsDialog.Theme -> ChoiceDialog(
            title = stringResource(R.string.settings_theme),
            options = themeOptions(),
            selectedIndex = ThemeMode.entries.indexOf(state.settings.themeMode),
            onSelect = { index ->
                ThemeMode.entries.getOrNull(index)?.let(viewModel::setTheme)
            },
            onDismiss = { dialog = SettingsDialog.None },
        )

        SettingsDialog.TimeFormat -> ChoiceDialog(
            title = stringResource(R.string.settings_time_format),
            options = listOf(
                stringResource(R.string.settings_time_format_24),
                stringResource(R.string.settings_time_format_12),
            ),
            selectedIndex = if (state.settings.timeFormat == TimeFormatPreference.HOUR_24) 0 else 1,
            onSelect = { index ->
                viewModel.setTimeFormat(
                    if (index == 0) TimeFormatPreference.HOUR_24 else TimeFormatPreference.HOUR_12
                )
            },
            onDismiss = { dialog = SettingsDialog.None },
        )

        SettingsDialog.None -> Unit
    }

}

@Composable
private fun SettingsSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    val colors = balkanColors
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = colors.gold,
            modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
        )
        BalkanCard(modifier = Modifier.fillMaxWidth(), contentPadding = 12.dp) {
            content()
        }
    }
}

@Composable
private fun Chevron() {
    Icon(
        imageVector = Icons.Rounded.ChevronRight,
        contentDescription = null,
        tint = balkanColors.gold,
        modifier = Modifier.size(20.dp),
    )
}

@Composable
private fun languageLabel(language: AppLanguage): String = when (language) {
    AppLanguage.SYSTEM -> stringResource(R.string.language_system)
    AppLanguage.TURKISH -> "Türkçe"
    AppLanguage.ENGLISH -> "English"
    AppLanguage.BULGARIAN -> "Български"
    AppLanguage.FRENCH -> "Français"
    AppLanguage.DUTCH -> "Nederlands"
    AppLanguage.ARABIC -> "العربية"
}

@Composable
private fun themeLabel(mode: ThemeMode): String = when (mode) {
    ThemeMode.CORPORATE -> stringResource(R.string.theme_corporate)
    ThemeMode.DARK -> stringResource(R.string.theme_dark)
    ThemeMode.LIGHT -> stringResource(R.string.theme_light)
    ThemeMode.SYSTEM -> stringResource(R.string.theme_system)
}

@Composable
private fun languageOptions(): List<String> = listOf(
    stringResource(R.string.language_system),
    "Türkçe",
    "English",
    "Български",
    "Français",
    "Nederlands",
    "العربية",
)

@Composable
private fun themeOptions(): List<String> = listOf(
    stringResource(R.string.theme_corporate),
    stringResource(R.string.theme_dark),
    stringResource(R.string.theme_light),
    stringResource(R.string.theme_system),
)

private fun openSafely(context: Context, intent: android.content.Intent) {
    runCatching { context.startActivity(intent) }
}

private enum class SettingsDialog { None, Language, Theme, TimeFormat }
