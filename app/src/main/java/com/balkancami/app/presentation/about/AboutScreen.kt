package com.balkancami.app.presentation.about

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.balkancami.app.BuildConfig
import com.balkancami.app.R
import com.balkancami.app.core.designsystem.BalkanCard
import com.balkancami.app.core.designsystem.DiagnosticRow
import com.balkancami.app.core.designsystem.SettingRow
import com.balkancami.app.core.designsystem.balkanColors
import com.balkancami.app.domain.model.MosqueInfo
import com.balkancami.app.presentation.common.AppIntents
import com.balkancami.app.presentation.common.BalkanSubScreen

@Composable
fun AboutScreen(
    onBack: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenLicenses: () -> Unit,
) {
    val colors = balkanColors
    val context = LocalContext.current
    val shareBody = stringResource(R.string.about_share_body, BuildConfig.VERSION_NAME)
    val shareTitle = stringResource(R.string.settings_share_app)

    BalkanSubScreen(
        title = stringResource(R.string.settings_about),
        onBack = onBack,
        actions = {
            androidx.compose.material3.IconButton(onClick = {
                AppIntents.shareText(context, shareBody, shareTitle)
            }) {
                androidx.compose.material3.Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = stringResource(R.string.settings_share_app),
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
                        .size(110.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, colors.gold.copy(alpha = 0.6f), CircleShape),
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(R.string.about_version, BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.gold,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.about_free_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                )
            }
        }

        BalkanCard(modifier = Modifier.fillMaxWidth()) {
            DiagnosticRow(
                label = stringResource(R.string.about_developer),
                value = MosqueInfo.DEVELOPER,
            )
            DiagnosticRow(
                label = stringResource(R.string.about_publisher),
                value = MosqueInfo.PUBLISHER,
            )
            DiagnosticRow(
                label = stringResource(R.string.about_location),
                value = stringResource(R.string.mosque_city),
            )
            DiagnosticRow(
                label = stringResource(R.string.about_contact_person),
                value = MosqueInfo.CONTACT_NAME,
            )
            DiagnosticRow(
                label = stringResource(R.string.about_contact),
                value = MosqueInfo.PHONE,
            )
            DiagnosticRow(
                label = stringResource(R.string.about_copyright_label),
                value = MosqueInfo.COPYRIGHT,
            )
        }

        BalkanCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.about_about_title),
                style = MaterialTheme.typography.titleSmall,
                color = colors.gold,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.mosque_about_body),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
            )
        }

        BalkanCard(modifier = Modifier.fillMaxWidth(), contentPadding = 8.dp) {
            SettingRow(
                title = stringResource(R.string.settings_privacy),
                icon = Icons.Rounded.Description,
                onClick = onOpenPrivacy,
            )
            SettingRow(
                title = stringResource(R.string.settings_licenses),
                icon = Icons.Rounded.Info,
                onClick = onOpenLicenses,
            )
            SettingRow(
                title = MosqueInfo.PHONE,
                subtitle = MosqueInfo.CONTACT_NAME,
                icon = Icons.Rounded.Phone,
                onClick = { AppIntents.dial(context) },
            )
        }

        Text(
            text = stringResource(R.string.about_disclaimer),
            style = MaterialTheme.typography.labelSmall,
            color = colors.textMuted,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Spacer(Modifier.height(8.dp))
    }
}
