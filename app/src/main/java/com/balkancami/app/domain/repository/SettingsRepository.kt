package com.balkancami.app.domain.repository

import com.balkancami.app.domain.model.AppLanguage
import com.balkancami.app.domain.model.AppSettings
import com.balkancami.app.domain.model.BulkNotificationSettings
import com.balkancami.app.domain.model.GlobalNotificationPreference
import com.balkancami.app.domain.model.MosqueNotificationSettings
import com.balkancami.app.domain.model.PrayerNotificationPreference
import com.balkancami.app.domain.model.PrayerType
import com.balkancami.app.domain.model.ThemeMode
import com.balkancami.app.domain.model.TimeFormatPreference
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {

    val settings: Flow<AppSettings>
    val notificationPreferences: Flow<GlobalNotificationPreference>
    val bulkNotification: Flow<BulkNotificationSettings>
    val mosqueNotifications: Flow<MosqueNotificationSettings>

    suspend fun currentSettings(): AppSettings

    suspend fun currentMosqueNotifications(): MosqueNotificationSettings

    suspend fun currentNotificationPreferences(): GlobalNotificationPreference

    suspend fun setThemeMode(mode: ThemeMode)

    suspend fun setLanguage(language: AppLanguage)

    suspend fun setTimeFormat(format: TimeFormatPreference)

    suspend fun setAnimationsEnabled(enabled: Boolean)

    suspend fun setQiblaVibrationEnabled(enabled: Boolean)

    suspend fun setOnboarded(value: Boolean)

    suspend fun setMasterEnabled(enabled: Boolean)

    suspend fun updatePrayerPreference(
        type: PrayerType,
        transform: (PrayerNotificationPreference) -> PrayerNotificationPreference,
    )

    /** Persists the bulk template without touching the individual prayers yet. */
    suspend fun updateBulkNotification(
        transform: (BulkNotificationSettings) -> BulkNotificationSettings,
    )

    /** Copies the stored bulk template to all six daily entries; sunrise never gets a full adhan. */
    suspend fun applyBulkToAllPrayers()

    suspend fun updateMosqueNotifications(
        transform: (MosqueNotificationSettings) -> MosqueNotificationSettings,
    )

}
