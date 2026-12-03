package com.balkancami.app.core.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * One Brussels calendar day, stored as absolute epoch millis per prayer.
 *
 * `apiMethod` and `apiGeneratedAtEpochMillis` record what the provider stated for the entry, so a
 * stale calendar can be recognised without another request.
 */
@Entity(tableName = "prayer_days")
data class PrayerDayEntity(
    @PrimaryKey val dateIso: String,
    val fajrEpochMillis: Long,
    val imsakEpochMillis: Long?,
    val sunriseEpochMillis: Long,
    val dhuhrEpochMillis: Long,
    val asrEpochMillis: Long,
    val maghribEpochMillis: Long,
    val ishaEpochMillis: Long,
    val hijriDay: Int,
    val hijriMonth: Int,
    val hijriMonthName: String,
    val hijriYear: Int,
    val timezone: String,
    val calculationProfileId: String,
    val source: String,
    val updatedAtEpochMillis: Long,
    val apiMethod: String? = null,
    val apiGeneratedAtEpochMillis: Long? = null,
)

/** Tracks calendar coverage and the provider metadata of the last successful sync. */
@Entity(tableName = "sync_metadata")
data class SyncMetadataEntity(
    @PrimaryKey val id: String = SINGLETON_ID,
    val lastSyncAtEpochMillis: Long?,
    val coveredFromIso: String?,
    val coveredToIso: String?,
    val status: String,
    val lastError: String?,
    val methodLabel: String? = null,
    val authorityLabel: String? = null,
    val licenseLabel: String? = null,
    val generatedAtIso: String? = null,
) {
    companion object {
        const val SINGLETON_ID = "default"
        const val STATUS_NEVER = "NEVER"
        const val STATUS_OK = "OK"
        const val STATUS_PARTIAL = "PARTIAL"
        const val STATUS_FAILED = "FAILED"
        const val STATUS_RUNNING = "RUNNING"
    }
}

/** Alarms currently handed to AlarmManager, mirrored locally for diagnostics. */
@Entity(
    tableName = "notification_schedules",
    indices = [Index("triggerAtEpochMillis"), Index("prayerDateIso")],
)
data class NotificationScheduleEntity(
    @PrimaryKey val requestCode: Int,
    val prayerDateIso: String,
    val prayerType: String,
    val eventType: String,
    val triggerAtEpochMillis: Long,
    val createdAtEpochMillis: Long,
    val exact: Boolean,
)

/** What actually happened when an alarm fired, used by the health screen. */
@Entity(
    tableName = "notification_history",
    indices = [Index("firedAtEpochMillis")],
)
data class NotificationHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val prayerDateIso: String,
    val prayerType: String,
    val eventType: String,
    val scheduledAtEpochMillis: Long,
    val firedAtEpochMillis: Long,
    val outcome: String,
    val message: String?,
) {
    companion object {
        const val OUTCOME_SHOWN = "SHOWN"
        const val OUTCOME_SKIPPED = "SKIPPED"
        const val OUTCOME_PLAYING = "PLAYING"
        const val OUTCOME_FAILED = "FAILED"
    }
}

/**
 * Locally cached Facebook / mosque notification.
 *
 * Only public page content is stored (title, short message, verified permalink, thumbnail), never
 * Facebook user data. The primary key is the backend event id, which makes duplicate pushes and
 * duplicate history syncs impossible.
 */
@Entity(
    tableName = "mosque_notifications",
    indices = [Index("publishedAtEpochMillis"), Index("isRead")],
)
data class MosqueNotificationEntity(
    @PrimaryKey val eventId: String,
    val type: String,
    val title: String,
    val message: String,
    val permalink: String?,
    val thumbnailUrl: String?,
    val liveStatus: String?,
    val publishedAtEpochMillis: Long,
    val receivedAtEpochMillis: Long,
    val isRead: Boolean,
)

/** Projection used to report calendar coverage. */
data class CoverageRow(
    val minDate: String?,
    val maxDate: String?,
    val dayCount: Int,
)
