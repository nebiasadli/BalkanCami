package com.balkancami.app.core.database

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Room migration tests. They need an emulator or device; in a code-only environment they compile
 * but are reported as DEVICE TEST REQUIRED instead of being claimed as passed.
 */
@RunWith(AndroidJUnit4::class)
class DatabaseMigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java,
    )

    @Test
    fun migrate2To4KeepsPrayerHistoryAndClearsStaleAlarms() {
        helper.createDatabase(TEST_DB, 2).use { db ->
            db.execSQL(
                "INSERT INTO prayer_days (dateIso, fajrEpochMillis, imsakEpochMillis, sunriseEpochMillis, " +
                    "dhuhrEpochMillis, asrEpochMillis, maghribEpochMillis, ishaEpochMillis, hijriDay, " +
                    "hijriMonth, hijriMonthName, hijriYear, timezone, calculationProfileId, source, " +
                    "updatedAtEpochMillis) VALUES ('2020-01-01', 1, 1, 2, 3, 4, 5, 6, 1, 1, 'Muharrem', " +
                    "1441, 'Europe/Brussels', 'old', 'ALADHAN_API', 1)"
            )
            db.execSQL(
                "INSERT INTO notification_schedules (requestCode, prayerDateIso, prayerType, eventType, " +
                    "triggerAtEpochMillis, createdAtEpochMillis, exact) VALUES (1, '2030-01-01', 'FAJR', " +
                    "'PRAYER_TIME', 1, 1, 1)"
            )
        }

        helper.runMigrationsAndValidate(
            TEST_DB,
            4,
            true,
            AppDatabase.MIGRATION_2_3,
            AppDatabase.MIGRATION_3_4,
        ).use { db ->
            // Historical rows survive (user data is never destroyed by an upgrade).
            db.query("SELECT COUNT(*) FROM prayer_days WHERE dateIso = '2020-01-01'").use { cursor ->
                cursor.moveToFirst()
                check(cursor.getInt(0) == 1) { "prayer history was lost" }
            }
            // Alarms mirrored before the provider migration are rebuilt from the new calendar.
            db.query("SELECT COUNT(*) FROM notification_schedules").use { cursor ->
                cursor.moveToFirst()
                check(cursor.getInt(0) == 0) { "stale alarm rows survived" }
            }
        }
    }

    private companion object {
        const val TEST_DB = "migration-test.db"
    }
}
