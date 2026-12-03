package com.balkancami.app.presentation.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.balkancami.app.domain.model.AppSettings
import com.balkancami.app.presentation.about.AboutScreen
import com.balkancami.app.presentation.about.LicensesScreen
import com.balkancami.app.presentation.about.PrivacyScreen
import com.balkancami.app.presentation.audio.AudioSettingsScreen
import com.balkancami.app.presentation.calendar.CalendarScreen
import com.balkancami.app.presentation.donation.DonationScreen
import com.balkancami.app.presentation.home.HomeScreen
import com.balkancami.app.presentation.mosque.MosqueScreen
import com.balkancami.app.presentation.notifications.NotificationHealthScreen
import com.balkancami.app.presentation.notifications.MosqueNotificationsScreen
import com.balkancami.app.presentation.notifications.NotificationSettingsScreen
import com.balkancami.app.presentation.qibla.QiblaScreen
import com.balkancami.app.presentation.settings.SettingsScreen

@Composable
fun BalkanCamiApp(
    settings: AppSettings,
    pendingPrayerFocus: String?,
    onPrayerFocusConsumed: () -> Unit,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute in TopLevelDestination.routes

    // A notification tap always opens that prayer's notification settings.
    LaunchedEffect(pendingPrayerFocus) {
        val focus = pendingPrayerFocus ?: return@LaunchedEffect
        navController.navigate(Routes.notifications(focus)) { launchSingleTop = true }
        onPrayerFocusConsumed()
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        bottomBar = {
            AnimatedVisibility(
                visible = showBottomBar,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
            ) {
                BalkanBottomBar(currentRoute = currentRoute) { destination ->
                    navController.navigate(destination.route) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier.padding(padding),
        ) {
            composable(Routes.HOME) {
                HomeScreen(
                    onOpenPrayerSettings = { type ->
                        navController.navigate(Routes.notifications(type.name))
                    },
                    onOpenCalendar = { navController.navigate(Routes.CALENDAR) },
                    onOpenMosque = { navController.navigate(Routes.MOSQUE) },
                    onOpenNotificationCenter = {
                        navController.navigate(Routes.NOTIFICATION_CENTER)
                    },
                )
            }

            composable(Routes.NOTIFICATION_CENTER) {
                MosqueNotificationsScreen(onBack = { navController.popBackStack() })
            }

            composable(Routes.CALENDAR) {
                CalendarScreen(
                    onBack = { navController.popBackStack() },
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                )
            }

            composable(Routes.QIBLA) {
                QiblaScreen(onBack = { navController.popBackStack() })
            }

            composable(Routes.MOSQUE) {
                MosqueScreen(
                    onBack = { navController.popBackStack() },
                    onOpenDonation = { navController.navigate(Routes.DONATION) },
                )
            }

            composable(Routes.DONATION) {
                DonationScreen(onBack = { navController.popBackStack() })
            }

            composable(Routes.SETTINGS) {
                SettingsScreen(
                    onBack = { navController.popBackStack() },
                    onOpenNotifications = { navController.navigate(Routes.notifications()) },
                    onOpenAudio = { navController.navigate(Routes.AUDIO) },
                    onOpenHealth = { navController.navigate(Routes.HEALTH) },
                    onOpenAbout = { navController.navigate(Routes.ABOUT) },
                    onOpenPrivacy = { navController.navigate(Routes.PRIVACY) },
                    onOpenLicenses = { navController.navigate(Routes.LICENSES) },
                    onOpenCalendar = { navController.navigate(Routes.CALENDAR) },
                    onOpenQibla = { navController.navigate(Routes.QIBLA) },
                )
            }

            composable(
                route = Routes.NOTIFICATIONS,
                arguments = listOf(
                    navArgument("focus") {
                        type = NavType.StringType
                        defaultValue = Routes.FOCUS_NONE
                    }
                ),
            ) { entry ->
                val focus = entry.arguments?.getString("focus")
                NotificationSettingsScreen(
                    focusPrayer = focus?.takeIf { it != Routes.FOCUS_NONE },
                    onBack = { navController.popBackStack() },
                    onOpenAudio = { navController.navigate(Routes.AUDIO) },
                    onOpenHealth = { navController.navigate(Routes.HEALTH) },
                )
            }

            composable(Routes.AUDIO) {
                AudioSettingsScreen(onBack = { navController.popBackStack() })
            }

            composable(Routes.HEALTH) {
                NotificationHealthScreen(
                    onBack = { navController.popBackStack() },
                    onOpenAudio = { navController.navigate(Routes.AUDIO) },
                )
            }

            composable(Routes.ABOUT) {
                AboutScreen(
                    onBack = { navController.popBackStack() },
                    onOpenPrivacy = { navController.navigate(Routes.PRIVACY) },
                    onOpenLicenses = { navController.navigate(Routes.LICENSES) },
                )
            }

            composable(Routes.PRIVACY) {
                PrivacyScreen(onBack = { navController.popBackStack() })
            }

            composable(Routes.LICENSES) {
                LicensesScreen(onBack = { navController.popBackStack() })
            }
        }
    }

}
