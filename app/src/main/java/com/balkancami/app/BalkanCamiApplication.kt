package com.balkancami.app

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.balkancami.app.core.alarm.PrayerAlarmScheduler
import com.balkancami.app.core.notifications.NotificationChannels
import com.balkancami.app.core.push.NotificationTopics
import com.balkancami.app.core.time.BrusselsTimeProvider
import com.balkancami.app.data.sync.PrayerWorkScheduler
import com.balkancami.app.di.ApplicationScope
import com.balkancami.app.domain.model.AppLanguage
import com.balkancami.app.domain.repository.PrayerRepository
import com.balkancami.app.domain.repository.SettingsRepository
import com.balkancami.app.widget.PrayerWidgetUpdater
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Application entry point.
 *
 * Startup work is deliberately light: no artificial splash delay, no blocking network call. Local
 * data is shown immediately and the calendar only syncs in the background when it is actually
 * missing or expired.
 */
@HiltAndroidApp
class BalkanCamiApplication : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var settingsRepository: SettingsRepository

    @Inject
    lateinit var prayerRepository: PrayerRepository

    @Inject
    lateinit var alarmScheduler: PrayerAlarmScheduler

    @Inject
    lateinit var timeProvider: BrusselsTimeProvider

    @Inject
    @ApplicationScope
    lateinit var applicationScope: CoroutineScope

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        NotificationChannels.ensureCreated(this)

        applicationScope.launch {
            applyStoredLanguage()
            runCatching {
                NotificationTopics.sync(settingsRepository.currentMosqueNotifications())
            }
            PrayerWorkScheduler.schedulePeriodicSync(this@BalkanCamiApplication)

            val coverage = prayerRepository.coverage()
            val today = timeProvider.today()
            // The provider serves a rolling ~30 day window; only ask again when it is running out.
            if (!coverage.contains(today) || coverage.endsBefore(today.plusDays(3))) {
                PrayerWorkScheduler.requestImmediateSync(this@BalkanCamiApplication)
            }

            // Restore the rolling alarm window on every cold start, cheap and idempotent.
            runCatching { alarmScheduler.rescheduleWindow() }
            runCatching { PrayerWidgetUpdater.updateAll(this@BalkanCamiApplication) }
        }
    }

    private suspend fun applyStoredLanguage() {
        val language = settingsRepository.currentSettings().language
        val tags = language.tag
        val current = AppCompatDelegate.getApplicationLocales().toLanguageTags()
        if (tags == null) {
            if (current.isNotEmpty()) {
                AppCompatDelegate.setApplicationLocales(LocaleListCompat.getEmptyLocaleList())
            }
        } else if (current != tags) {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tags))
        }
    }
}
