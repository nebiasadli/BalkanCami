package com.balkancami.app.presentation.notifications

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.balkancami.app.R
import com.balkancami.app.core.designsystem.EmptyStateCard
import com.balkancami.app.core.designsystem.balkanColors
import com.balkancami.app.core.push.FacebookLinkValidator
import com.balkancami.app.domain.model.MosqueNotification
import com.balkancami.app.presentation.common.BalkanSubScreen

/**
 * Full notification history (newest first). The list comes from Room, so the whole screen works
 * offline; the refresh button merges the Cloudflare history when a network is available.
 */
@Composable
fun MosqueNotificationsScreen(
    onBack: () -> Unit,
    viewModel: MosqueNotificationsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = balkanColors
    val context = LocalContext.current

    fun open(notification: MosqueNotification) {
        viewModel.markRead(notification.eventId)
        val url = FacebookLinkValidator.linkOf(notification)
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        runCatching { context.startActivity(intent) }
    }

    BalkanSubScreen(
        title = stringResource(R.string.mosque_notifications_title),
        subtitle = stringResource(R.string.mosque_notifications_subtitle),
        onBack = onBack,
        actions = {
            TextButton(
                onClick = viewModel::refresh,
                enabled = !state.refreshing,
            ) {
                if (state.refreshing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = colors.gold,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.mosque_notifications_refresh),
                        tint = colors.gold,
                    )
                }
            }
        },
    ) {
        if (state.unreadCount > 0) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.mosque_notifications_unread, state.unreadCount),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = viewModel::markAllRead) {
                    Text(
                        text = stringResource(R.string.mosque_notifications_mark_all_read),
                        color = colors.gold,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }

        if (state.offlineOrError && state.items.isNotEmpty()) {
            Text(
                text = stringResource(R.string.mosque_notifications_offline),
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            Spacer(Modifier.height(4.dp))
        }

        if (state.items.isEmpty()) {
            EmptyStateCard(
                title = stringResource(R.string.mosque_notifications_empty),
                message = stringResource(R.string.mosque_notifications_empty_body),
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                state.items.forEach { notification ->
                    MosqueNotificationCard(
                        notification = notification,
                        onClick = { open(notification) },
                    )
                }
                Spacer(Modifier.width(2.dp))
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}
