package com.balkancami.app.presentation.donation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import com.balkancami.app.R
import com.balkancami.app.core.designsystem.BalkanCard
import com.balkancami.app.core.designsystem.GoldDivider
import com.balkancami.app.core.designsystem.balkanColors
import com.balkancami.app.domain.model.DonationBankDetails
import com.balkancami.app.presentation.common.AppIntents
import com.balkancami.app.presentation.common.BalkanSubScreen

/**
 * Voluntary support screen. It only displays verified bank details; it never collects payment
 * data, opens a banking session or restricts any app feature.
 */
@Composable
fun DonationScreen(onBack: () -> Unit) {
    val colors = balkanColors
    val context = LocalContext.current
    val details = DonationBankDetails.INSTANCE

    // Resources are read during composition (stringResource), never via LocalContext inside a
    // click lambda, so the text always follows the current locale.
    val shareHeader = stringResource(R.string.donation_share_header)
    val accountHolderLabel = stringResource(R.string.donation_account_holder)
    val accountTypeLabel = stringResource(R.string.donation_account_type)
    val accountTypeValue = stringResource(R.string.donation_account_type_value)
    val ibanLabel = stringResource(R.string.donation_iban)
    val bicLabel = stringResource(R.string.donation_bic)
    val bankLabel = stringResource(R.string.donation_bank)
    val shareLabel = stringResource(R.string.donation_share)
    val fullText = buildString {
        appendLine(shareHeader)
        appendLine()
        appendLine(accountHolderLabel + ": " + details.accountHolderName)
        appendLine(accountTypeLabel + ": " + accountTypeValue)
        appendLine(ibanLabel + ": " + details.iban)
        appendLine(bicLabel + ": " + details.bicSwift)
        append(bankLabel + ": " + details.bankName)
    }

    BalkanSubScreen(
        title = stringResource(R.string.donation_title),
        subtitle = stringResource(R.string.donation_subtitle),
        onBack = onBack,
        actions = {
            IconButton(onClick = {
                AppIntents.shareText(
                    context,
                    fullText,
                    shareLabel,
                )
            }) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = stringResource(R.string.donation_share),
                    tint = colors.gold,
                )
            }
        },
    ) {
        BalkanCard(modifier = Modifier.fillMaxWidth(), highlighted = true) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceElevated),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = colors.gold,
                        modifier = Modifier.size(24.dp),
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
                        text = stringResource(R.string.donation_intro),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
            }
        }

        BalkanCard(modifier = Modifier.fillMaxWidth(), contentPadding = 14.dp) {
            BankRow(
                label = stringResource(R.string.donation_account_holder),
                value = details.accountHolderName,
                copyLabel = stringResource(R.string.donation_copy),
                onCopy = {
                    AppIntents.copyToClipboard(
                        context,
                        "Balkan Cami",
                        details.accountHolderName,
                        R.string.donation_copied,
                    )
                },
            )
            GoldDivider()
            BankRow(
                label = stringResource(R.string.donation_account_type),
                value = stringResource(R.string.donation_account_type_value),
                copyLabel = null,
                onCopy = null,
            )
            GoldDivider()
            BankRow(
                label = stringResource(R.string.donation_iban),
                value = details.iban,
                copyLabel = stringResource(R.string.donation_copy),
                onCopy = {
                    AppIntents.copyToClipboard(
                        context,
                        "IBAN",
                        details.ibanCompact,
                        R.string.donation_copied_iban,
                    )
                },
                emphasised = true,
            )
            GoldDivider()
            BankRow(
                label = stringResource(R.string.donation_bic),
                value = details.bicSwift,
                copyLabel = stringResource(R.string.donation_copy),
                onCopy = {
                    AppIntents.copyToClipboard(
                        context,
                        "BIC/SWIFT",
                        details.bicSwift,
                        R.string.donation_copied_bic,
                    )
                },
                emphasised = true,
            )
            GoldDivider()
            BankRow(
                label = stringResource(R.string.donation_bank),
                value = details.bankName,
                copyLabel = null,
                onCopy = null,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CopyAction(
                text = stringResource(R.string.donation_copy_all),
                modifier = Modifier.weight(1f),
                onClick = {
                    AppIntents.copyToClipboard(
                        context,
                        "Balkan Cami",
                        fullText,
                        R.string.donation_copied_all,
                    )
                },
            )
            CopyAction(
                text = stringResource(R.string.donation_share),
                modifier = Modifier.weight(1f),
                onClick = {
                    AppIntents.shareText(
                        context,
                        fullText,
                        shareLabel,
                    )
                },
            )
        }

        Text(
            text = stringResource(R.string.donation_note),
            style = MaterialTheme.typography.labelSmall,
            color = colors.textMuted,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun BankRow(
    label: String,
    value: String,
    copyLabel: String?,
    onCopy: (() -> Unit)?,
    emphasised: Boolean = false,
) {
    val colors = balkanColors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = colors.gold,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = (if (emphasised) {
                    MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                } else {
                    MaterialTheme.typography.bodyMedium
                }).copy(textDirection = TextDirection.Ltr),
                color = colors.textPrimary,
                textAlign = TextAlign.Start,
            )
        }
        if (onCopy != null && copyLabel != null) {
            IconButton(onClick = onCopy) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = copyLabel,
                    tint = colors.gold,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun CopyAction(
    text: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = balkanColors
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surfaceElevated)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.AccountBalance,
            contentDescription = null,
            tint = colors.gold,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = colors.textPrimary,
        )
    }
}
