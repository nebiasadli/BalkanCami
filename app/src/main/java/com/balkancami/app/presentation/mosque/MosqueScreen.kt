package com.balkancami.app.presentation.mosque

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.balkancami.app.R
import com.balkancami.app.core.designsystem.BalkanCard
import com.balkancami.app.core.designsystem.GoldDivider
import com.balkancami.app.core.designsystem.SettingRow
import com.balkancami.app.core.designsystem.balkanColors
import com.balkancami.app.domain.model.MosqueInfo
import com.balkancami.app.presentation.common.AppIntents
import com.balkancami.app.presentation.common.BalkanSubScreen

/** Fixed, verified mosque information. No unverified addresses, e-mails or websites are shown. */
@Composable
fun MosqueScreen(onBack: () -> Unit, onOpenDonation: () -> Unit) {
    val colors = balkanColors
    val context = LocalContext.current

    BalkanSubScreen(
        title = stringResource(R.string.nav_mosque),
        subtitle = stringResource(R.string.mosque_city),
        onBack = onBack,
        actions = {
            androidx.compose.material3.IconButton(onClick = { AppIntents.shareMosqueInfo(context) }) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = stringResource(R.string.mosque_share),
                    tint = colors.gold,
                )
            }
        },
    ) {
        BalkanCard(modifier = Modifier.fillMaxWidth(), highlighted = true) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Image(
                    painter = painterResource(R.drawable.logo_full),
                    contentDescription = stringResource(R.string.cd_app_logo),
                    modifier = Modifier
                        .size(120.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, colors.gold.copy(alpha = 0.6f), CircleShape),
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = MosqueInfo.NAME,
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = MosqueInfo.LOCATION_NAME,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.gold,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(R.string.mosque_city),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                    textAlign = TextAlign.Center,
                )
            }
        }

        BalkanCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.mosque_about_title),
                style = MaterialTheme.typography.titleMedium,
                color = colors.gold,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.mosque_about_body),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
        }

        BalkanCard(
            modifier = Modifier.fillMaxWidth(),
            highlighted = true,
            onClick = onOpenDonation,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceElevated),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VolunteerActivism,
                        contentDescription = null,
                        tint = colors.gold,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.donation_support_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = stringResource(R.string.donation_support_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = stringResource(R.string.donation_title),
                    tint = colors.gold,
                )
            }
        }

        BalkanCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.mosque_contact_title),
                style = MaterialTheme.typography.titleMedium,
                color = colors.gold,
            )
            Spacer(Modifier.height(4.dp))
            SettingRow(
                title = MosqueInfo.CONTACT_NAME,
                subtitle = stringResource(R.string.mosque_contact_person),
                icon = Icons.Rounded.Phone,
            )
            SettingRow(
                title = MosqueInfo.PHONE,
                subtitle = stringResource(R.string.mosque_call_hint),
                icon = Icons.Rounded.Phone,
                onClick = { AppIntents.dial(context) },
            )
            Spacer(Modifier.height(4.dp))
            GoldDivider()
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.Top) {
                Icon(
                    imageVector = Icons.Rounded.Place,
                    contentDescription = null,
                    tint = colors.gold,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.mosque_address_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = stringResource(R.string.mosque_address),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SmallAction(
                    text = stringResource(R.string.mosque_map),
                    icon = Icons.Rounded.Map,
                    modifier = Modifier.weight(1f),
                    onClick = { AppIntents.openMaps(context) },
                )
                SmallAction(
                    text = stringResource(R.string.mosque_copy_address),
                    icon = Icons.Rounded.ContentCopy,
                    modifier = Modifier.weight(1f),
                    onClick = { AppIntents.copyAddress(context) },
                )
            }
        }

        BalkanCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.mosque_links_title),
                style = MaterialTheme.typography.titleMedium,
                color = colors.gold,
            )
            Spacer(Modifier.height(4.dp))
            SettingRow(
                title = stringResource(R.string.mosque_facebook),
                subtitle = stringResource(R.string.mosque_external_hint),
                icon = Icons.Rounded.Link,
                onClick = { AppIntents.openUrl(context, MosqueInfo.FACEBOOK_URL) },
            )
            SettingRow(
                title = stringResource(R.string.mosque_tiktok),
                subtitle = stringResource(R.string.mosque_external_hint),
                icon = Icons.Rounded.Link,
                onClick = { AppIntents.openUrl(context, MosqueInfo.TIKTOK_URL) },
            )
        }

        Text(
            text = stringResource(R.string.mosque_external_note),
            style = MaterialTheme.typography.labelSmall,
            color = colors.textMuted,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}

@Composable
private fun SmallAction(
    text: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = balkanColors
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(14.dp))
            .background(colors.surfaceElevated)
            .border(
                1.dp,
                colors.border,
                androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.gold,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = colors.textPrimary,
        )
    }
}
