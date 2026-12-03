package com.balkancami.app.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface PrayerDayDao {

    @Upsert
    suspend fun upsertAll(days: List<PrayerDayEntity>)

    @Upsert
    suspend fun upsert(day: PrayerDayEntity)

    @Query("SELECT * FROM prayer_days WHERE dateIso = :dateIso LIMIT 1")
    suspend fun getByDate(dateIso: String): PrayerDayEntity?

    @Query("SELECT * FROM prayer_days WHERE dateIso = :dateIso LIMIT 1")
    fun observeDate(dateIso: String): Flow<PrayerDayEntity?>

    @Query("SELECT * FROM prayer_days WHERE dateIso BETWEEN :fromIso AND :toIso ORDER BY dateIso ASC")
    suspend fun getRange(fromIso: String, toIso: String): List<PrayerDayEntity>

    @Query("SELECT * FROM prayer_days WHERE dateIso BETWEEN :fromIso AND :toIso ORDER BY dateIso ASC")
    fun observeRange(fromIso: String, toIso: String): Flow<List<PrayerDayEntity>>

    @Query("SELECT MIN(dateIso) AS minDate, MAX(dateIso) AS maxDate, COUNT(*) AS dayCount FROM prayer_days")
    suspend fun coverage(): CoverageRow

    @Query("SELECT MIN(dateIso) AS minDate, MAX(dateIso) AS maxDate, COUNT(*) AS dayCount FROM prayer_days")
    fun observeCoverage(): Flow<CoverageRow>

    @Query("DELETE FROM prayer_days WHERE dateIso < :beforeIso")
    suspend fun deleteBefore(beforeIso: String): Int

    @Query("SELECT COUNT(*) FROM prayer_days")
    suspend fun count(): Int

    @Query("SELECT COUNT(*) FROM prayer_days WHERE dateIso BETWEEN :fromIso AND :toIso")
    suspend fun countInRange(fromIso: String, toIso: String): Int
}

@Dao
interface SyncMetadataDao {

    @Upsert
    suspend fun upsert(metadata: SyncMetadataEntity)

    @Query("SELECT * FROM sync_metadata WHERE id = :id LIMIT 1")
    suspend fun get(id: String = SyncMetadataEntity.SINGLETON_ID): SyncMetadataEntity?

    @Query("SELECT * FROM sync_metadata WHERE id = :id LIMIT 1")
    fun observe(id: String = SyncMetadataEntity.SINGLETON_ID): Flow<SyncMetadataEntity?>
}

@Dao
interface NotificationScheduleDao {

    @Upsert
    suspend fun upsertAll(schedules: List<NotificationScheduleEntity>)

    @Upsert
    suspend fun upsert(schedule: NotificationScheduleEntity)

    @Query("DELETE FROM notification_schedules WHERE prayerDateIso = :prayerDateIso AND prayerType = :prayerType AND eventType = :eventType")
    suspend fun delete(prayerDateIso: String, prayerType: String, eventType: String)

    @Query("DELETE FROM notification_schedules WHERE prayerDateIso BETWEEN :fromIso AND :toIso")
    suspend fun deleteRange(fromIso: String, toIso: String)

    @Query("DELETE FROM notification_schedules")
    suspend fun clear()

    @Query("SELECT * FROM notification_schedules WHERE triggerAtEpochMillis > :now ORDER BY triggerAtEpochMillis ASC LIMIT 1")
    suspend fun nextAfter(now: Long): NotificationScheduleEntity?

    @Query("SELECT * FROM notification_schedules WHERE triggerAtEpochMillis > :now ORDER BY triggerAtEpochMillis ASC LIMIT 1")
    fun observeNextAfter(now: Long): Flow<NotificationScheduleEntity?>

    @Query("SELECT COUNT(*) FROM notification_schedules WHERE triggerAtEpochMillis > :now")
    suspend fun countPending(now: Long): Int

    @Query("DELETE FROM notification_schedules WHERE triggerAtEpochMillis < :before")
    suspend fun deleteOlderThan(before: Long): Int
}

@Dao
interface MosqueNotificationDao {

    /** Returns -1 when the event id already exists, so callers can skip duplicate alerts. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entity: MosqueNotificationEntity): Long

    @Query("SELECT * FROM mosque_notifications ORDER BY publishedAtEpochMillis DESC LIMIT :limit")
    fun observeLatest(limit: Int): Flow<List<MosqueNotificationEntity>>

    @Query("SELECT * FROM mosque_notifications ORDER BY publishedAtEpochMillis DESC LIMIT :limit")
    suspend fun latest(limit: Int): List<MosqueNotificationEntity>

    @Query("SELECT COUNT(*) FROM mosque_notifications WHERE isRead = 0")
    fun observeUnreadCount(): Flow<Int>

    /** Live status update that deliberately leaves isRead untouched. */
    @Query("UPDATE mosque_notifications SET liveStatus = :liveStatus WHERE eventId = :eventId")
    suspend fun updateLiveStatus(eventId: String, liveStatus: String?)

    @Query("UPDATE mosque_notifications SET isRead = 1 WHERE eventId = :eventId")
    suspend fun markRead(eventId: String)

    @Query("UPDATE mosque_notifications SET isRead = 1")
    suspend fun markAllRead()

    @Query("SELECT COUNT(*) FROM mosque_notifications")
    suspend fun count(): Int

    @Query("DELETE FROM mosque_notifications WHERE publishedAtEpochMillis < :beforeMillis")
    suspend fun deleteOlderThan(beforeMillis: Long): Int

    /** Keeps the newest [limit] rows so the local cache can never grow without bound. */
    @Query(
        "DELETE FROM mosque_notifications WHERE eventId NOT IN " +
            "(SELECT eventId FROM mosque_notifications ORDER BY publishedAtEpochMillis DESC LIMIT :limit)"
    )
    suspend fun trimTo(limit: Int): Int
}

@Dao
interface NotificationHistoryDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: NotificationHistoryEntity): Long

    @Query("SELECT * FROM notification_history ORDER BY firedAtEpochMillis DESC LIMIT :limit")
    fun observeRecent(limit: Int = 20): Flow<List<NotificationHistoryEntity>>

    @Query("SELECT * FROM notification_history ORDER BY firedAtEpochMillis DESC LIMIT 1")
    suspend fun latest(): NotificationHistoryEntity?

    @Query("SELECT * FROM notification_history WHERE prayerDateIso = :prayerDateIso AND prayerType = :prayerType AND eventType = :eventType AND outcome = :outcome LIMIT 1")
    suspend fun find(prayerDateIso: String, prayerType: String, eventType: String, outcome: String): NotificationHistoryEntity?

    /** True when this exact alarm already produced a notification (duplicate broadcast guard). */
    @Query(
        "SELECT COUNT(*) FROM notification_history WHERE prayerDateIso = :prayerDateIso " +
            "AND prayerType = :prayerType AND eventType = :eventType " +
            "AND outcome IN ('SHOWN', 'PLAYING') AND firedAtEpochMillis >= :sinceMillis"
    )
    suspend fun countHandled(
        prayerDateIso: String,
        prayerType: String,
        eventType: String,
        sinceMillis: Long,
    ): Int

    @Query("DELETE FROM notification_history WHERE firedAtEpochMillis < :before")
    suspend fun deleteOlderThan(before: Long): Int
}
