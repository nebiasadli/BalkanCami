package com.balkancami.app.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.balkancami.app.domain.model.AppLanguage
import com.balkancami.app.domain.model.AppSettings
import com.balkancami.app.domain.model.BulkNotificationSettings
import com.balkancami.app.domain.model.GlobalNotificationPreference
import com.balkancami.app.domain.model.MosqueNotificationSettings
import com.balkancami.app.domain.model.NotificationSoundType
import com.balkancami.app.domain.model.PrayerNotificationPreference
import com.balkancami.app.domain.model.PrayerSoundMode
import com.balkancami.app.domain.model.PrayerType
import com.balkancami.app.domain.model.ReminderOptions
import com.balkancami.app.domain.model.ThemeMode
import com.balkancami.app.domain.model.TimeFormatPreference
import com.balkancami.app.domain.repository.SettingsRepository
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : SettingsRepository {

    private val preferences: Flow<Preferences> = dataStore.data.catch { throwable ->
        if (throwable is IOException) emit(emptyPreferences()) else throw throwable
    }

    override val settings: Flow<AppSettings> = preferences.map { it.toAppSettings() }

    override val notificationPreferences: Flow<GlobalNotificationPreference> =
        preferences.map { prefs ->
            GlobalNotificationPreference(
                masterEnabled = prefs[Keys.MASTER_ENABLED] ?: true,
                preferences = PrayerType.entries.associateWith { type -> prefs.toPrayerPreference(type) },
            )
        }

    override val bulkNotification: Flow<BulkNotificationSettings> =
        preferences.map { it.toBulkSettings() }

    override val mosqueNotifications: Flow<MosqueNotificationSettings> =
        preferences.map { it.toMosqueSettings() }

    override suspend fun currentSettings(): AppSettings = settings.first()

    override suspend fun currentMosqueNotifications(): MosqueNotificationSettings =
        mosqueNotifications.first()

    override suspend fun currentNotificationPreferences(): GlobalNotificationPreference =
        notificationPreferences.first()

    override suspend fun setThemeMode(mode: ThemeMode) = put(Keys.THEME_MODE, mode.name)

    override suspend fun setLanguage(language: AppLanguage) = put(Keys.LANGUAGE, language.tag ?: "")

    override suspend fun setTimeFormat(format: TimeFormatPreference) =
        put(Keys.TIME_FORMAT, format.name)

    override suspend fun setAnimationsEnabled(enabled: Boolean) = put(Keys.ANIMATIONS, enabled)

    override suspend fun setQiblaVibrationEnabled(enabled: Boolean) =
        put(Keys.QIBLA_VIBRATION, enabled)

    override suspend fun setOnboarded(value: Boolean) = put(Keys.ONBOARDED, value)

    override suspend fun setMasterEnabled(enabled: Boolean) = put(Keys.MASTER_ENABLED, enabled)

    override suspend fun updatePrayerPreference(
        type: PrayerType,
        transform: (PrayerNotificationPreference) -> PrayerNotificationPreference,
    ) {
        val current = dataStore.data.first().toPrayerPreference(type)
        val updated = sanitize(transform(current))
        writePrayer(updated)
    }

    override suspend fun updateBulkNotification(
        transform: (BulkNotificationSettings) -> BulkNotificationSettings,
    ) {
        val current = dataStore.data.first().toBulkSettings()
        val updated = sanitizeBulk(transform(current))
        dataStore.edit { prefs ->
            prefs[Keys.BULK_ENABLED] = updated.notificationEnabled
            prefs[Keys.BULK_SOUND_MODE] = updated.soundMode.name
            prefs[Keys.BULK_VIBRATION] = updated.vibrationEnabled
            prefs[Keys.BULK_PRE_ENABLED] = updated.preReminderEnabled
            prefs[Keys.BULK_PRE_MINUTES] = updated.preReminderMinutes
        }
    }

    override suspend fun applyBulkToAllPrayers() {
        val snapshot = dataStore.data.first()
        val bulk = snapshot.toBulkSettings()
        PrayerType.entries.forEach { type ->
            // Bulk never writes a forbidden mode: sunrise keeps the valid sound it already had.
            val current = snapshot.toPrayerPreference(type)
            writePrayer(
                sanitize(
                    PrayerNotificationPreference(
                        prayerType = type,
                        notificationEnabled = bulk.notificationEnabled,
                        soundMode = if (bulk.soundMode.isAllowedFor(type)) {
                            bulk.soundMode
                        } else {
                            current.soundMode
                        },
                        vibrationEnabled = bulk.vibrationEnabled,
                        preReminderEnabled = bulk.preReminderEnabled,
                        preReminderMinutes = bulk.preReminderMinutes,
                        preReminderSoundType = bulk.soundMode.toReminderSound(),
                    )
                )
            )
        }
    }

    override suspend fun updateMosqueNotifications(
        transform: (MosqueNotificationSettings) -> MosqueNotificationSettings,
    ) {
        val current = dataStore.data.first().toMosqueSettings()
        val updated = transform(current)
        dataStore.edit { prefs ->
            prefs[Keys.MOSQUE_POSTS] = updated.postsEnabled
            prefs[Keys.MOSQUE_LIVE] = updated.liveEnabled
            prefs[Keys.MOSQUE_SOUND] = updated.soundEnabled
            prefs[Keys.MOSQUE_VIBRATION] = updated.vibrationEnabled
        }
    }

    private fun sanitizeBulk(bulk: BulkNotificationSettings): BulkNotificationSettings =
        bulk.copy(
            preReminderMinutes = bulk.preReminderMinutes.coerceIn(
                ReminderOptions.MIN_MINUTES,
                ReminderOptions.MAX_MINUTES,
            ),
        )

    private suspend fun writePrayer(pref: PrayerNotificationPreference) {
        dataStore.edit { prefs ->
            prefs[Keys.enabled(pref.prayerType)] = pref.notificationEnabled
            prefs[Keys.soundMode(pref.prayerType)] = pref.soundMode.name
            prefs[Keys.vibration(pref.prayerType)] = pref.vibrationEnabled
            prefs[Keys.preEnabled(pref.prayerType)] = pref.preReminderEnabled
            prefs[Keys.preMinutes(pref.prayerType)] = pref.preReminderMinutes
            prefs[Keys.preSound(pref.prayerType)] = pref.preReminderSoundType.name
        }
    }

    /** Enforces the hard rules regardless of what the UI asks for. */
    private fun sanitize(pref: PrayerNotificationPreference): PrayerNotificationPreference =
        pref.copy(
            soundMode = if (pref.soundMode.isAllowedFor(pref.prayerType)) {
                pref.soundMode
            } else {
                PrayerSoundMode.SHORT_ADHAN
            },
            preReminderMinutes = pref.preReminderMinutes.coerceIn(
                ReminderOptions.MIN_MINUTES,
                ReminderOptions.MAX_MINUTES,
            ),
        )

    private suspend fun put(key: Preferences.Key<String>, value: String) {
        dataStore.edit { it[key] = value }
    }

    private suspend fun put(key: Preferences.Key<Boolean>, value: Boolean) {
        dataStore.edit { it[key] = value }
    }

    private fun Preferences.toAppSettings(): AppSettings {
        val defaults = AppSettings.DEFAULT
        return AppSettings(
            themeMode = this[Keys.THEME_MODE]
                ?.let { name -> ThemeMode.entries.firstOrNull { it.name == name } }
                ?: defaults.themeMode,
            language = AppLanguage.fromTag(this[Keys.LANGUAGE]),
            timeFormat = this[Keys.TIME_FORMAT]
                ?.let { name -> TimeFormatPreference.entries.firstOrNull { it.name == name } }
                ?: defaults.timeFormat,
            animationsEnabled = this[Keys.ANIMATIONS] ?: defaults.animationsEnabled,
            qiblaVibrationEnabled = this[Keys.QIBLA_VIBRATION] ?: defaults.qiblaVibrationEnabled,
            onboarded = this[Keys.ONBOARDED] ?: defaults.onboarded,
        )
    }

    private fun Preferences.toBulkSettings(): BulkNotificationSettings {
        val defaults = BulkNotificationSettings()
        // New key first, then the old sound/full-adhan pair, then the first-run default.
        val mode = this[Keys.BULK_SOUND_MODE]
            ?.let { PrayerSoundMode.fromNameOrDefault(it) }
            ?: PrayerSoundMode.fromLegacy(
                soundName = this[Keys.BULK_SOUND],
                fullAdhanEnabled = this[Keys.BULK_FULL_ADHAN] == true,
                prayerType = PrayerType.FAJR,
            )
        return BulkNotificationSettings(
            notificationEnabled = this[Keys.BULK_ENABLED] ?: defaults.notificationEnabled,
            soundMode = mode,
            vibrationEnabled = this[Keys.BULK_VIBRATION] ?: defaults.vibrationEnabled,
            preReminderEnabled = this[Keys.BULK_PRE_ENABLED] ?: defaults.preReminderEnabled,
            preReminderMinutes = (this[Keys.BULK_PRE_MINUTES] ?: defaults.preReminderMinutes)
                .coerceIn(ReminderOptions.MIN_MINUTES, ReminderOptions.MAX_MINUTES),
        )
    }

    private fun Preferences.toMosqueSettings(): MosqueNotificationSettings {
        val defaults = MosqueNotificationSettings()
        return MosqueNotificationSettings(
            postsEnabled = this[Keys.MOSQUE_POSTS] ?: defaults.postsEnabled,
            liveEnabled = this[Keys.MOSQUE_LIVE] ?: defaults.liveEnabled,
            soundEnabled = this[Keys.MOSQUE_SOUND] ?: defaults.soundEnabled,
            vibrationEnabled = this[Keys.MOSQUE_VIBRATION] ?: defaults.vibrationEnabled,
        )
    }

    private fun Preferences.toPrayerPreference(type: PrayerType): PrayerNotificationPreference {
        val defaults = PrayerNotificationPreference.default(type)
        // Stored mode wins. Otherwise the legacy pair is migrated once, preserving the user's
        // explicit choice, and a fresh install lands on the short adhan.
        val mode = this[Keys.soundMode(type)]
            ?.let { PrayerSoundMode.forPrayer(it, type) }
            ?: PrayerSoundMode.fromLegacy(
                soundName = this[Keys.sound(type)],
                fullAdhanEnabled = this[Keys.fullAdhan(type)] == true,
                prayerType = type,
            )
        return PrayerNotificationPreference(
            prayerType = type,
            notificationEnabled = this[Keys.enabled(type)] ?: defaults.notificationEnabled,
            soundMode = mode,
            vibrationEnabled = this[Keys.vibration(type)] ?: defaults.vibrationEnabled,
            preReminderEnabled = this[Keys.preEnabled(type)] ?: defaults.preReminderEnabled,
            preReminderMinutes = (this[Keys.preMinutes(type)] ?: defaults.preReminderMinutes)
                .coerceIn(ReminderOptions.MIN_MINUTES, ReminderOptions.MAX_MINUTES),
            preReminderSoundType = NotificationSoundType.fromNameOrDefault(
                this[Keys.preSound(type)] ?: defaults.preReminderSoundType.name
            ),
        )
    }

    private object Keys {
        val MASTER_ENABLED = booleanPreferencesKey("master_enabled")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE = stringPreferencesKey("language_tag")
        val TIME_FORMAT = stringPreferencesKey("time_format")
        val ANIMATIONS = booleanPreferencesKey("animations_enabled")
        val QIBLA_VIBRATION = booleanPreferencesKey("qibla_vibration")
        val ONBOARDED = booleanPreferencesKey("onboarded")
        val BULK_ENABLED = booleanPreferencesKey("bulk_enabled")
        val BULK_SOUND_MODE = stringPreferencesKey("bulk_sound_mode")
        val BULK_VIBRATION = booleanPreferencesKey("bulk_vibration")
        val BULK_PRE_ENABLED = booleanPreferencesKey("bulk_pre_enabled")
        val BULK_PRE_MINUTES = intPreferencesKey("bulk_pre_minutes")
        val MOSQUE_POSTS = booleanPreferencesKey("mosque_posts_enabled")
        val MOSQUE_LIVE = booleanPreferencesKey("mosque_live_enabled")
        val MOSQUE_SOUND = booleanPreferencesKey("mosque_sound_enabled")
        val MOSQUE_VIBRATION = booleanPreferencesKey("mosque_vibration_enabled")

        fun enabled(type: PrayerType) = booleanPreferencesKey("prayer_${type.name}_enabled")
        fun soundMode(type: PrayerType) = stringPreferencesKey("prayer_${type.name}_sound_mode")
        fun vibration(type: PrayerType) = booleanPreferencesKey("prayer_${type.name}_vibration")
        fun preEnabled(type: PrayerType) = booleanPreferencesKey("prayer_${type.name}_pre_enabled")
        fun preMinutes(type: PrayerType) = intPreferencesKey("prayer_${type.name}_pre_minutes")
        fun preSound(type: PrayerType) = stringPreferencesKey("prayer_${type.name}_pre_sound")

        // Read-only legacy keys kept only for the one-time sound model migration.
        val BULK_SOUND = stringPreferencesKey("bulk_sound")
        val BULK_FULL_ADHAN = booleanPreferencesKey("bulk_full_adhan")
        fun sound(type: PrayerType) = stringPreferencesKey("prayer_${type.name}_sound")
        fun fullAdhan(type: PrayerType) = booleanPreferencesKey("prayer_${type.name}_full_adhan")
    }
}
