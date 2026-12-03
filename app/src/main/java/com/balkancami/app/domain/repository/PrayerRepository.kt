package com.balkancami.app.domain.repository

import com.balkancami.app.core.common.PrayerError
import com.balkancami.app.core.database.SyncMetadataEntity
import com.balkancami.app.domain.model.CalendarCoverage
import com.balkancami.app.domain.model.PrayerTimes
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

/** Result of a calendar synchronisation attempt. */
data class RefreshResult(
    val success: Boolean,
    val daysStored: Int,
    val error: PrayerError? = null,
    val message: String? = null,
    val fromCache: Boolean = false,
)

interface PrayerRepository {

    fun observeDay(date: LocalDate): Flow<PrayerTimes?>

    fun observeRange(from: LocalDate, to: LocalDate): Flow<List<PrayerTimes>>

    suspend fun getDay(date: LocalDate): PrayerTimes?

    suspend fun getRange(from: LocalDate, to: LocalDate): List<PrayerTimes>

    /** Returns [date] from the database, fetching the current calendar when missing. */
    suspend fun getOrFetchDay(date: LocalDate): PrayerTimes?

    suspend fun save(days: List<PrayerTimes>)

    suspend fun coverage(): CalendarCoverage

    fun observeCoverage(): Flow<CalendarCoverage>

    /**
     * Returns the stored calendar. A fetch is made only when the data is missing, about to run
     * out, expired (24 h) or [force] is set. A network failure never deletes existing data.
     */
    suspend fun ensureCalendar(force: Boolean = false): RefreshResult

    /**
     * Fetches the current PrayerTime.info calendar (today plus about 30 days).
     *
     * Callers waiting on the same in-flight sync are served from the freshly written cache instead
     * of issuing another request; [force] bypasses that read only for an explicit user refresh.
     */
    suspend fun refresh(force: Boolean = false): RefreshResult

    suspend fun syncMetadata(): SyncMetadataEntity?

    fun observeSyncMetadata(): Flow<SyncMetadataEntity?>

    suspend fun prune(before: LocalDate): Int
}

interface SyncMetadataProvider {
    fun observe(): Flow<SyncMetadataEntity?>
}
