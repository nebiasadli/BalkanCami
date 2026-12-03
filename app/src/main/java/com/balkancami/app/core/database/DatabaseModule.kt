package com.balkancami.app.core.database

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, AppDatabase.NAME)
            .addMigrations(*AppDatabase.ALL_MIGRATIONS)
            .fallbackToDestructiveMigrationOnDowngrade(dropAllTables = true)
            .build()

    @Provides
    fun providePrayerDayDao(database: AppDatabase): PrayerDayDao = database.prayerDayDao()

    @Provides
    fun provideSyncMetadataDao(database: AppDatabase): SyncMetadataDao = database.syncMetadataDao()

    @Provides
    fun provideNotificationScheduleDao(database: AppDatabase): NotificationScheduleDao =
        database.notificationScheduleDao()

    @Provides
    fun provideNotificationHistoryDao(database: AppDatabase): NotificationHistoryDao =
        database.notificationHistoryDao()

    @Provides
    fun provideMosqueNotificationDao(database: AppDatabase): MosqueNotificationDao =
        database.mosqueNotificationDao()

    @Provides
    @Singleton
    fun provideApplicationScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
}
