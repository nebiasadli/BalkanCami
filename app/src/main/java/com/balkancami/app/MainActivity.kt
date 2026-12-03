package com.balkancami.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.balkancami.app.core.designsystem.BalkanCamiTheme
import com.balkancami.app.presentation.AppViewModel
import com.balkancami.app.presentation.navigation.BalkanCamiApp
import dagger.hilt.android.AndroidEntryPoint

/**
 * Single activity host. The splash screen is never held artificially: local data is displayed as
 * soon as Compose draws, and the calendar sync continues in the background.
 */
@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    private val appViewModel: AppViewModel by viewModels()

    private var pendingPrayerFocus by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pendingPrayerFocus = intent?.getStringExtra(EXTRA_PRAYER_TYPE)

        setContent {
            val settings by appViewModel.settings.collectAsStateWithLifecycle()
            BalkanCamiTheme(settings = settings) {
                BalkanCamiApp(
                    settings = settings,
                    pendingPrayerFocus = pendingPrayerFocus,
                    onPrayerFocusConsumed = { pendingPrayerFocus = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingPrayerFocus = intent.getStringExtra(EXTRA_PRAYER_TYPE)
    }

    companion object {
        const val EXTRA_PRAYER_TYPE = "extra_prayer_type"
    }
}
