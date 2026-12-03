package com.balkancami.app.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import java.time.Instant
import java.time.LocalDate

/** Converts Java Time and enum values so entities stay strongly typed. */
class RoomConverters {

    @TypeConverter
    fun localDateToString(value: LocalDate?): String? = value?.toString()

    @TypeConverter
    fun stringToLocalDate(value: String?): LocalDate? =
        value?.takeIf { it.isNotBlank() }?.let { LocalDate.parse(it) }

    @TypeConverter
    fun instantToLong(value: Instant?): Long? = value?.toEpochMilli()

    @TypeConverter
    fun longToInstant(value: Long?): Instant? = value?.let { Instant.ofEpochMilli(it) }
}

@Database(
    entities = [
        PrayerDayEntity::class,
        SyncMetadataEntity::class,
        NotificationScheduleEntity::class,
        NotificationHistoryEntity::class,
        MosqueNotificationEntity::class,
    ],
    version = AppDatabase.VERSION,
    exportSchema = true,
)
@TypeConverters(RoomConverters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun prayerDayDao(): PrayerDayDao
    abstract fun syncMetadataDao(): SyncMetadataDao
    abstract fun notificationScheduleDao(): NotificationScheduleDao
    abstract fun notificationHistoryDao(): NotificationHistoryDao
    abstract fun mosqueNotificationDao(): MosqueNotificationDao

    companion object {
        const val VERSION = 4
        const val NAME = "balkan_cami.db"

        /**
         * Migration strategy: every future schema change must ship an explicit Migration and the
         * exported schema (app/schemas) is committed. Destructive fallback is only applied when the
         * database is *downgraded* (for example after an app rollback), never on upgrade.
         */
        /** 1.2.0 adds the Facebook notification cache. Existing prayer data is untouched. */
        val MIGRATION_1_2 = object : androidx.room.migration.Migration(1, 2) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `mosque_notifications` (" +
                        "`eventId` TEXT NOT NULL, " +
                        "`type` TEXT NOT NULL, " +
                        "`title` TEXT NOT NULL, " +
                        "`message` TEXT NOT NULL, " +
                        "`permalink` TEXT, " +
                        "`thumbnailUrl` TEXT, " +
                        "`liveStatus` TEXT, " +
                        "`publishedAtEpochMillis` INTEGER NOT NULL, " +
                        "`receivedAtEpochMillis` INTEGER NOT NULL, " +
                        "`isRead` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`eventId`))"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_mosque_notifications_publishedAtEpochMillis` " +
                        "ON `mosque_notifications` (`publishedAtEpochMillis`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_mosque_notifications_isRead` " +
                        "ON `mosque_notifications` (`isRead`)"
                )
            }
        }

        /**
         * 1.3.x moves the prayer source from AlAdhan to PrayerTime.info.
         *
         * - the provider metadata columns are added;
         * - the unused calculation profile table is dropped;
         * - every future AlAdhan row is removed (past rows are kept as history) so an old time can
         *   never be shown or scheduled again;
         * - the mirrored alarm rows are cleared because their times are now stale. The scheduler
         *   rebuilds the window from the validated new calendar on the next start.
         */
        val MIGRATION_2_3 = object : androidx.room.migration.Migration(2, 3) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `prayer_days` ADD COLUMN `apiMethod` TEXT")
                db.execSQL("ALTER TABLE `prayer_days` ADD COLUMN `apiGeneratedAtEpochMillis` INTEGER")
                db.execSQL("ALTER TABLE `sync_metadata` ADD COLUMN `methodLabel` TEXT")
                db.execSQL("ALTER TABLE `sync_metadata` ADD COLUMN `authorityLabel` TEXT")
                db.execSQL("ALTER TABLE `sync_metadata` ADD COLUMN `licenseLabel` TEXT")
                db.execSQL("ALTER TABLE `sync_metadata` ADD COLUMN `generatedAtIso` TEXT")
                db.execSQL("DROP TABLE IF EXISTS `calculation_profiles`")
                // date('now') is UTC, while the app's calendar days are Europe/Brussels. Brussels
                // is one or two hours ahead, so just after local midnight the UTC date is still
                // yesterday and a strict comparison would keep a stale "today" row. The -1 day
                // slack covers any offset without ever deleting past history.
                db.execSQL(
                    "DELETE FROM `prayer_days` " +
                        "WHERE `source` IN ('ALADHAN_API') AND `dateIso` >= date('now','-1 day')"
                )
                db.execSQL("DELETE FROM `notification_schedules`")
            }
        }

        /**
         * 1.3.2 safety net for databases upgraded by an earlier build.
         *
         * It repeats the timezone-safe AlAdhan cleanup (the first migration compared the UTC date)
         * and drops every mirrored alarm row so the next start rebuilds the window from the
         * current PrayerTime.info calendar only.
         */
        val MIGRATION_3_4 = object : androidx.room.migration.Migration(3, 4) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL(
                    "DELETE FROM `prayer_days` " +
                        "WHERE `source` IN ('ALADHAN_API') AND `dateIso` >= date('now','-2 day')"
                )
                db.execSQL("DELETE FROM `notification_schedules`")
            }
        }

        val ALL_MIGRATIONS: Array<androidx.room.migration.Migration> =
            arrayOf(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
    }
}
