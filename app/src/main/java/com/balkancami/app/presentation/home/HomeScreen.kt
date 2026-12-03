package com.balkancami.app.presentation.home

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.balkancami.app.R
import com.balkancami.app.core.designsystem.ActionCard
import com.balkancami.app.core.designsystem.BalkanCard
import com.balkancami.app.core.designsystem.CountdownRing
import com.balkancami.app.core.designsystem.EmptyStateCard
import com.balkancami.app.core.designsystem.GoldSwitch
import com.balkancami.app.core.designsystem.IslamicBackdrop
import com.balkancami.app.core.designsystem.PillTag
import com.balkancami.app.core.designsystem.SectionTitle
import com.balkancami.app.core.designsystem.balkanColors
import com.balkancami.app.core.push.FacebookLinkValidator
import com.balkancami.app.domain.model.MosqueInfo
import com.balkancami.app.domain.model.MosqueNotification
import com.balkancami.app.domain.model.PrayerType
import com.balkancami.app.presentation.common.icon
import com.balkancami.app.presentation.common.localizedName
import com.balkancami.app.presentation.common.soundIndicatorText
import com.balkancami.app.presentation.notifications.MosqueNotificationsSection

/**
 * Reference-inspired home screen: brand header, circular countdown, mosque card and the six prayer
 * cards with independent notification switches.
 */
@Composable
fun HomeScreen(
    onOpenPrayerSettings: (PrayerType) -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenMosque: () -> Unit,
    onOpenNotificationCenter: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = balkanColors
    val context = LocalContext.current

    val openMosqueNotification: (MosqueNotification) -> Unit = { notification ->
        viewModel.markMosqueNotificationRead(notification.eventId)
        val url = FacebookLinkValidator.linkOf(notification)
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) viewModel.enableNotifications() else viewModel.dismissOnboarding()
    }

    val requestNotifications: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !state.postNotificationPermissionGranted
        ) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.enableNotifications()
        }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.onResume()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    IslamicBackdrop(modifier = modifier) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "header") {
                HomeHeader(
                    clockText = state.clockText,
                    dateText = state.dateText,
                    hijriText = state.hijriText,
                )
            }

            if (!state.notificationsGranted || !state.preferences.masterEnabled) {
                item(key = "notification-banner") {
                    NotificationBanner(
                        notificationsGranted = state.notificationsGranted,
                        onEnable = requestNotifications,
                    )
                }
            }

            if (state.exactAlarmsAllowed.not() && state.preferences.masterEnabled) {
                item(key = "exact-alarm-hint") {
                    ExactAlarmHint()
                }
            }

            item(key = "countdown") {
                CountdownCard(state = state, onRefresh = viewModel::refreshCalendar)
            }

            item(key = "mosque") {
                MosqueCard(onClick = onOpenMosque)
            }

            item(key = "prayer-section") {
                SectionTitle(
                    text = stringResource(R.string.home_prayer_section),
                    modifier = Modifier.padding(top = 4.dp),
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (state.syncing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = colors.gold,
                                )
                                Spacer(Modifier.width(8.dp))
                            }
                            IconButton(
                                onClick = viewModel::refreshCalendar,
                                enabled = !state.syncing,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = stringResource(R.string.home_refresh),
                                    tint = colors.gold,
                                )
                            }
                        }
                    },
                )
            }

            if (!state.hasData) {
                item(key = "empty") {
                    EmptyStateCard(
                        title = stringResource(R.string.home_no_data_title),
                        message = if (state.isOnline) {
                            stringResource(R.string.home_no_data_body)
                        } else {
                            stringResource(R.string.home_no_data_offline)
                        },
                        action = {
                            TextButton(onClick = viewModel::refreshCalendar) {
                                Text(
                                    text = stringResource(R.string.home_refresh_now),
                                    color = colors.gold,
                                )
                            }
                        },
                    )
                }
            } else {
                items(state.rows, key = { it.type.name }) { row ->
                    PrayerCard(
                        row = row,
                        onToggle = { viewModel.togglePrayerNotification(row.type) },
                        onClick = { onOpenPrayerSettings(row.type) },
                    )
                }
            }

            item(key = "actions") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ActionCard(
                        title = stringResource(R.string.action_times),
                        icon = Icons.Rounded.CalendarMonth,
                        emphasised = true,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenCalendar,
                    )
                    ActionCard(
                        title = stringResource(R.string.action_mosque_notifications),
                        icon = Icons.Rounded.NotificationsActive,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenNotificationCenter,
                    )
                }
            }

            item(key = "mosque-notifications") {
                MosqueNotificationsSection(
                    notifications = state.mosqueNotifications,
                    enabled = state.mosqueNotificationsEnabled,
                    unreadCount = state.mosqueUnreadCount,
                    onSeeAll = onOpenNotificationCenter,
                    onOpen = openMosqueNotification,
                )
            }

            item(key = "profile-note") {
                ProvisionalProfileNote()
            }

            item(key = "bottom-space") { Spacer(Modifier.height(8.dp)) }
        }
    }

    if (state.showOnboarding) {
        OnboardingDialog(
            onEnable = requestNotifications,
            onDismiss = viewModel::dismissOnboarding,
        )
    }

}

@Composable
private fun HomeHeader(
    clockText: String,
    dateText: String,
    hijriText: String,
) {
    val colors = balkanColors
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(R.drawable.logo_full),
                contentDescription = stringResource(R.string.cd_app_logo),
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .border(1.dp, colors.gold.copy(alpha = 0.6f), CircleShape),
                contentScale = ContentScale.Crop,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.textPrimary,
                )
                Text(
                    text = stringResource(R.string.home_city),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = clockText,
                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                color = colors.goldLight,
                maxLines = 1,
            )
            Spacer(Modifier.weight(1f))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    textAlign = TextAlign.End,
                )
                if (hijriText.isNotBlank()) {
                    Text(
                        text = hijriText,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted,
                        textAlign = TextAlign.End,
                    )
                }
            }
        }
    }
}

@Composable
private fun CountdownCard(state: HomeUiState, onRefresh: () -> Unit) {
    val colors = balkanColors
    BalkanCard(
        modifier = Modifier.fillMaxWidth(),
        highlighted = true,
        contentPadding = 18.dp,
    ) {
        if (state.hasData && state.nextPrayer != null) {
            CountdownRing(
                progress = state.progress,
                nextPrayerLabel = stringResource(
                    R.string.home_countdown_label,
                    state.nextPrayer.type.localizedName(),
                ),
                countdown = state.countdownText,
                prayerTime = state.nextPrayer?.let { next ->
                    val row = state.rows.firstOrNull { it.type == next.type }
                    row?.timeText.orEmpty()
                }.orEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .padding(4.dp),
                animationsEnabled = state.settings.animationsEnabled,
            )
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Warning,
                    contentDescription = null,
                    tint = colors.gold,
                    modifier = Modifier.size(28.dp),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.home_waiting_data),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(R.string.home_waiting_data_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                    textAlign = TextAlign.Center,
                )
                TextButton(onClick = onRefresh) {
                    Text(text = stringResource(R.string.home_refresh_now), color = colors.gold)
                }
            }
        }
    }
}

@Composable
private fun MosqueCard(onClick: () -> Unit) {
    val colors = balkanColors
    BalkanCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceElevated)
                    .border(1.dp, colors.gold.copy(alpha = 0.4f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(R.drawable.logo_full),
                    contentDescription = null,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = MosqueInfo.NAME,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                )
                Text(
                    text = stringResource(R.string.mosque_address),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                    maxLines = 2,
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = stringResource(R.string.mosque_card_details),
                tint = colors.gold,
            )
        }
    }
}

@Composable
private fun PrayerCard(
    row: PrayerRowUi,
    onToggle: (Boolean) -> Unit,
    onClick: () -> Unit,
) {
    val colors = balkanColors
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                if (row.isNext) {
                    androidx.compose.ui.graphics.Brush.horizontalGradient(
                        listOf(colors.cardTop, colors.card)
                    )
                } else {
                    androidx.compose.ui.graphics.Brush.horizontalGradient(
                        listOf(colors.card, colors.surface)
                    )
                }
            )
            .border(
                width = if (row.isNext) 1.5.dp else 1.dp,
                brush = if (row.isNext) {
                    androidx.compose.ui.graphics.Brush.linearGradient(
                        listOf(colors.goldLight, colors.gold, colors.goldDark)
                    )
                } else {
                    androidx.compose.ui.graphics.Brush.linearGradient(listOf(colors.border, colors.border))
                },
                shape = shape,
            )
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(colors.surfaceElevated)
                .border(1.dp, colors.gold.copy(alpha = 0.3f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = row.type.icon(),
                contentDescription = null,
                tint = colors.gold,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = row.type.localizedName(),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                )
                if (row.isNext) {
                    Spacer(Modifier.width(8.dp))
                    PillTag(
                        text = stringResource(R.string.state_next),
                        emphasised = true,
                    )
                }
            }
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = row.timeText,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = if (row.isNext) colors.goldLight else colors.gold,
                )
                if (row.imsakText != null) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.home_imsak_value, row.imsakText),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted,
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = row.preference.soundIndicatorText(),
                style = MaterialTheme.typography.labelSmall,
                color = if (row.preference.notificationEnabled) colors.textSecondary else colors.textMuted,
                maxLines = 1,
            )
        }
        GoldSwitch(
            checked = row.preference.notificationEnabled,
            onCheckedChange = { onToggle(it) },
            contentDescription = stringResource(
                R.string.home_toggle_prayer_notification,
                row.type.localizedName(),
            ),
        )
    }
}

@Composable
private fun NotificationBanner(
    notificationsGranted: Boolean,
    onEnable: () -> Unit,
) {
    val colors = balkanColors
    BalkanCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (notificationsGranted) {
                    Icons.Rounded.NotificationsOff
                } else {
                    Icons.Rounded.Notifications
                },
                contentDescription = null,
                tint = colors.gold,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (notificationsGranted) {
                        stringResource(R.string.home_notifications_disabled_title)
                    } else {
                        stringResource(R.string.home_notifications_permission_title)
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                )
                Text(
                    text = if (notificationsGranted) {
                        stringResource(R.string.home_notifications_disabled_body)
                    } else {
                        stringResource(R.string.home_notifications_permission_body)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onEnable, modifier = Modifier.align(Alignment.End)) {
            Text(
                text = stringResource(R.string.home_enable_notifications),
                color = colors.gold,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun ExactAlarmHint() {
    val colors = balkanColors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surfaceElevated)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.Warning,
            contentDescription = null,
            tint = colors.gold,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.home_exact_alarm_hint),
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
        )
    }
}

@Composable
private fun ProvisionalProfileNote() {
    val colors = balkanColors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            imageVector = Icons.Rounded.Notifications,
            contentDescription = null,
            tint = colors.textMuted,
            modifier = Modifier.size(14.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = stringResource(R.string.prayer_source_note),
            style = MaterialTheme.typography.labelSmall,
            color = colors.textMuted,
        )
    }
}

@Composable
private fun OnboardingDialog(
    onEnable: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = balkanColors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textSecondary,
        title = {
            Text(
                text = stringResource(R.string.onboarding_title),
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.onboarding_body),
                    style = MaterialTheme.typography.bodyMedium,
                )
                OnboardingPoint(
                    icon = Icons.Rounded.Notifications,
                    text = stringResource(R.string.onboarding_point_sound),
                )
                OnboardingPoint(
                    icon = Icons.Rounded.CalendarMonth,
                    text = stringResource(R.string.onboarding_point_offline),
                )
                OnboardingPoint(
                    icon = Icons.Rounded.Close,
                    text = stringResource(R.string.onboarding_point_control),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onEnable) {
                Text(
                    text = stringResource(R.string.onboarding_enable),
                    color = colors.gold,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.onboarding_later),
                    color = colors.textMuted,
                )
            }
        },
    )
}

@Composable
private fun OnboardingPoint(icon: ImageVector, text: String) {
    val colors = balkanColors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.gold,
            modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
        )
    }
}
