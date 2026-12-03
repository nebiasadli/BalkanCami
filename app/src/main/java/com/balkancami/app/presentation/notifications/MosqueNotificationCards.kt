package com.balkancami.app.presentation.notifications

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.balkancami.app.R
import com.balkancami.app.core.designsystem.BalkanCard
import com.balkancami.app.core.designsystem.PillTag
import com.balkancami.app.core.designsystem.SectionTitle
import com.balkancami.app.core.designsystem.balkanColors
import com.balkancami.app.domain.model.MosqueNotification
import com.balkancami.app.domain.model.MosqueNotificationType
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * One Facebook notification card. Unread cards carry a gold marker; live streams show a CANLI tag
 * only while the stream is actually running.
 */
@Composable
fun MosqueNotificationCard(
    notification: MosqueNotification,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = balkanColors
    val isLive = notification.type == MosqueNotificationType.LIVE
    BalkanCard(modifier = modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.Top) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceElevated)
                    .border(1.dp, colors.gold.copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isLive) Icons.Rounded.LiveTv else Icons.Rounded.Campaign,
                    contentDescription = null,
                    tint = colors.gold,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = notification.title.ifBlank {
                            stringResource(
                                if (isLive) R.string.mosque_live_title else R.string.mosque_post_title
                            )
                        },
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = if (notification.isRead) FontWeight.Normal else FontWeight.SemiBold,
                        ),
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (notification.isLiveNow) {
                        Spacer(Modifier.width(6.dp))
                        PillTag(text = stringResource(R.string.mosque_live_badge), emphasised = true)
                    }
                    if (!notification.isRead) {
                        Spacer(Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(colors.gold)
                        )
                    }
                }
                if (notification.message.isNotBlank()) {
                    Text(
                        text = notification.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = formatNotificationTime(notification.publishedAtEpochMillis),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                )
            }
        }
    }
}

/**
 * The home screen "Bildirimler" block: the three newest items and a link to the full history.
 * Nothing is invented when the page has no notifications yet.
 */
@Composable
fun MosqueNotificationsSection(
    notifications: List<MosqueNotification>,
    enabled: Boolean,
    unreadCount: Int,
    onSeeAll: () -> Unit,
    onOpen: (MosqueNotification) -> Unit,
) {
    val colors = balkanColors
    SectionTitle(
        text = stringResource(R.string.home_notifications_title),
        modifier = Modifier.padding(top = 4.dp),
        trailing = {
            if (notifications.isNotEmpty()) {
                TextButton(onClick = onSeeAll) {
                    Text(
                        text = stringResource(R.string.home_notifications_see_all),
                        color = colors.gold,
                        style = MaterialTheme.typography.labelMedium,
                    )
                    if (unreadCount > 0) {
                        Spacer(Modifier.width(6.dp))
                        PillTag(text = unreadCount.toString(), emphasised = true)
                    }
                }
            }
        },
    )

    if (notifications.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(colors.surface)
                .border(1.dp, colors.border, RoundedCornerShape(16.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = stringResource(R.string.home_notifications_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
            if (!enabled) {
                Text(
                    text = stringResource(R.string.home_notifications_disabled_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                )
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            notifications.forEach { notification ->
                MosqueNotificationCard(
                    notification = notification,
                    onClick = { onOpen(notification) },
                )
            }
        }
    }
}

/** Short "1 Dec · 21:28" style timestamp in the device time zone. */
fun formatNotificationTime(epochMillis: Long, locale: Locale = Locale.getDefault()): String =
    runCatching {
        DateTimeFormatter.ofPattern("d MMM · HH:mm", locale)
            .format(Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()))
    }.getOrDefault("")
