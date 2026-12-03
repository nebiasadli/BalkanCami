package com.balkancami.app.core.diagnostics

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * Last observed runtime state, surfaced on the notification health screen.
 * Records are observations only; they are never presented as delivery guarantees.
 */
data class DiagnosticsSnapshot(
    val lastPlaybackState: String? = null,
    val lastPlaybackAtEpochMillis: Long? = null,
    val lastAlarmAtEpochMillis: Long? = null,
    val lastAlarmLabel: String? = null,
)

@Singleton
class DiagnosticsStore @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    val snapshot: Flow<DiagnosticsSnapshot> = dataStore.data
        .catch { throwable -> if (throwable is IOException) emit(androidx.datastore.preferences.core.emptyPreferences()) else throw throwable }
        .map { prefs ->
            DiagnosticsSnapshot(
                lastPlaybackState = prefs[PLAYBACK_STATE],
                lastPlaybackAtEpochMillis = prefs[PLAYBACK_AT]?.toLongOrNull(),
                lastAlarmAtEpochMillis = prefs[ALARM_AT]?.toLongOrNull(),
                lastAlarmLabel = prefs[ALARM_LABEL],
            )
        }

    suspend fun current(): DiagnosticsSnapshot = snapshot.first()

    suspend fun recordPlayback(state: String, atMillis: Long) {
        dataStore.edit { prefs ->
            prefs[PLAYBACK_STATE] = state
            prefs[PLAYBACK_AT] = atMillis.toString()
        }
    }

    suspend fun recordAlarm(label: String, atMillis: Long) {
        dataStore.edit { prefs ->
            prefs[ALARM_LABEL] = label
            prefs[ALARM_AT] = atMillis.toString()
        }
    }

    private companion object {
        val PLAYBACK_STATE = stringPreferencesKey("diag_playback_state")
        val PLAYBACK_AT = stringPreferencesKey("diag_playback_at")
        val ALARM_LABEL = stringPreferencesKey("diag_alarm_label")
        val ALARM_AT = stringPreferencesKey("diag_alarm_at")
    }
}
