package com.balkancami.app.presentation.about

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.balkancami.app.R
import com.balkancami.app.core.designsystem.BalkanCard
import com.balkancami.app.core.designsystem.balkanColors
import com.balkancami.app.presentation.common.BalkanSubScreen

/** Privacy policy describing the app's real data behaviour. */
@Composable
fun PrivacyScreen(onBack: () -> Unit) {
    val colors = balkanColors
    BalkanSubScreen(
        title = stringResource(R.string.privacy_title),
        onBack = onBack,
    ) {
        Text(
            text = stringResource(R.string.privacy_updated),
            style = MaterialTheme.typography.labelSmall,
            color = colors.textMuted,
        )
        stringResource(R.string.privacy_body)
            .split("\n\n")
            .forEach { paragraph ->
                BalkanCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = paragraph.trim(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                    )
                }
            }
        Spacer(Modifier.height(8.dp))
    }
}

/** Open source licence notices. */
@Composable
fun LicensesScreen(onBack: () -> Unit) {
    val colors = balkanColors
    BalkanSubScreen(
        title = stringResource(R.string.licenses_title),
        onBack = onBack,
    ) {
        Text(
            text = stringResource(R.string.licenses_intro),
            style = MaterialTheme.typography.bodySmall,
            color = colors.textMuted,
        )
        LICENSES.forEach { entry ->
            BalkanCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = entry.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                )
                Text(
                    text = entry.license,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.gold,
                )
                Text(
                    text = entry.purpose,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

private data class LicenseEntry(val name: String, val license: String, val purpose: String)

private val LICENSES = listOf(
    LicenseEntry(
        "AndroidX Core, Activity, Lifecycle",
        "Apache License 2.0",
        "Platform integration and lifecycle.",
    ),
    LicenseEntry(
        "Jetpack Compose, Material 3",
        "Apache License 2.0",
        "Declarative UI and theming.",
    ),
    LicenseEntry(
        "Navigation Compose",
        "Apache License 2.0",
        "Single activity navigation.",
    ),
    LicenseEntry(
        "Hilt / Dagger",
        "Apache License 2.0",
        "Dependency injection.",
    ),
    LicenseEntry(
        "Room Persistence Library",
        "Apache License 2.0",
        "Offline prayer calendar database.",
    ),
    LicenseEntry(
        "DataStore Preferences",
        "Apache License 2.0",
        "User preferences storage.",
    ),
    LicenseEntry(
        "WorkManager",
        "Apache License 2.0",
        "Calendar synchronisation and maintenance.",
    ),
    LicenseEntry(
        "Media3 ExoPlayer",
        "Apache License 2.0",
        "Full adhan playback and audio focus handling.",
    ),
    LicenseEntry(
        "Retrofit, OkHttp",
        "Apache License 2.0",
        "PrayerTime.info REST client and networking.",
    ),
    LicenseEntry(
        "Kotlin, Kotlin Coroutines, kotlinx.serialization",
        "Apache License 2.0",
        "Language, concurrency and JSON parsing.",
    ),
    LicenseEntry(
        "Jetpack Glance",
        "Apache License 2.0",
        "Home screen widgets.",
    ),
    LicenseEntry(
        "PrayerTime.info prayer times",
        "CC BY 4.0 (creativecommons.org/licenses/by/4.0/)",
        "Brussels prayer time data, used over HTTPS.",
    ),
    LicenseEntry(
        "GeoNames",
        "CC BY 4.0",
        "Place coordinates used by the prayer time dataset.",
    ),
)
