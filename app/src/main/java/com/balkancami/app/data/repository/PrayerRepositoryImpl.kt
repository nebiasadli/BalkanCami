package com.balkancami.app.data.repository

import com.balkancami.app.core.common.ApiException
import com.balkancami.app.core.common.ConnectivityChecker
import com.balkancami.app.core.common.InvalidPrayerDataException
import com.balkancami.app.core.common.PrayerError
import com.balkancami.app.core.database.PrayerDayDao
import com.balkancami.app.core.database.SyncMetadataDao
import com.balkancami.app.core.database.SyncMetadataEntity
import com.balkancami.app.core.network.PrayerDataMapper
import com.balkancami.app.core.network.PrayerTimeInfoApi
import com.balkancami.app.core.time.BrusselsTimeProvider
import com.balkancami.app.data.mapper.toDomain
import com.balkancami.app.data.mapper.toEntity
import com.balkancami.app.domain.model.CalendarCoverage
import com.balkancami.app.domain.model.PrayerSourceMetadata
import com.balkancami.app.domain.model.PrayerTimes
import com.balkancami.app.domain.repository.PrayerRepository
import com.balkancami.app.domain.repository.RefreshResult
import java.io.IOException
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerializationException

/**
 * Single source of truth for the Brussels prayer calendar, backed by PrayerTime.info.
 *
 * The provider serves a rolling ~30 day window. The app therefore never invents a yearly
 * calendar: it stores exactly the days it was given, keeps older valid days as history and
 * refreshes the window roughly once a day. A failed or invalid response never touches the
 * previously validated data.
 */
@Singleton
class PrayerRepositoryImpl @Inject constructor(
    private val api: PrayerTimeInfoApi,
    private val mapper: PrayerDataMapper,
    private val prayerDayDao: PrayerDayDao,
    private val syncMetadataDao: SyncMetadataDao,
    private val timeProvider: BrusselsTimeProvider,
    private val connectivity: ConnectivityChecker,
) : PrayerRepository {

    private val syncMutex = Mutex()

    override fun observeDay(date: LocalDate): Flow<PrayerTimes?> =
        prayerDayDao.observeDate(date.toString()).map { it?.toDomain() }

    override fun observeRange(from: LocalDate, to: LocalDate): Flow<List<PrayerTimes>> =
        prayerDayDao.observeRange(from.toString(), to.toString())
            .map { days -> days.map { it.toDomain() } }

    override suspend fun getDay(date: LocalDate): PrayerTimes? =
        prayerDayDao.getByDate(date.toString())?.toDomain()

    override suspend fun getRange(from: LocalDate, to: LocalDate): List<PrayerTimes> =
        prayerDayDao.getRange(from.toString(), to.toString()).map { it.toDomain() }

    override suspend fun getOrFetchDay(date: LocalDate): PrayerTimes? {
        getDay(date)?.let { return it }
        val result = refresh()
        if (!result.success && result.daysStored == 0) return null
        return getDay(date)
    }

    override suspend fun save(days: List<PrayerTimes>) {
        if (days.isEmpty()) return
        prayerDayDao.upsertAll(days.map { it.toEntity() })
    }

    override suspend fun coverage(): CalendarCoverage = prayerDayDao.coverage().toDomain()

    override fun observeCoverage(): Flow<CalendarCoverage> =
        prayerDayDao.observeCoverage().map { it.toDomain() }.catch { emit(CalendarCoverage(null, null, 0)) }

    override suspend fun syncMetadata(): SyncMetadataEntity? = syncMetadataDao.get()

    override fun observeSyncMetadata(): Flow<SyncMetadataEntity?> = syncMetadataDao.observe()

    override suspend fun prune(before: LocalDate): Int = prayerDayDao.deleteBefore(before.toString())

    override suspend fun ensureCalendar(force: Boolean): RefreshResult {
        val today = timeProvider.today()
        val coverage = coverage()
        val metadata = syncMetadataDao.get()
        val lastSync = metadata?.lastSyncAtEpochMillis
        val ageMillis = lastSync?.let { timeProvider.instant().toEpochMilli() - it }
        val fresh = ageMillis != null && ageMillis in 0 until CACHE_TTL_MILLIS
        val coversWindow = coverage.contains(today) && !coverage.endsBefore(today.plusDays(MIN_WINDOW_DAYS))

        if (!force && fresh && coversWindow && metadata?.status == SyncMetadataEntity.STATUS_OK) {
            return RefreshResult(success = true, daysStored = 0, fromCache = true)
        }

        if (!connectivity.isOnline()) {
            return RefreshResult(
                success = coverage.contains(today),
                daysStored = 0,
                error = if (coverage.contains(today)) null else PrayerError.OFFLINE,
                fromCache = true,
            )
        }

        return refresh(force = force)
    }

    override suspend fun refresh(force: Boolean): RefreshResult = syncMutex.withLock {
        val today = timeProvider.today()

        // A caller that waited behind a just-finished sync must not issue the same request again.
        // The freshness check is repeated *inside* the lock, after the previous holder released it.
        if (!force) {
            val current = syncMetadataDao.get()
            val age = current?.lastSyncAtEpochMillis?.let {
                timeProvider.instant().toEpochMilli() - it
            }
            val cov = coverage()
            if (current?.status == SyncMetadataEntity.STATUS_OK &&
                age != null && age in 0 until COALESCE_WINDOW_MILLIS &&
                cov.contains(today) && cov.days > 0
            ) {
                return@withLock RefreshResult(success = true, daysStored = 0, fromCache = true)
            }
        }

        if (!connectivity.isOnline()) {
            return@withLock RefreshResult(
                success = coverage().contains(today),
                daysStored = 0,
                error = PrayerError.OFFLINE,
                fromCache = true,
            )
        }

        markSync(SyncMetadataEntity.STATUS_RUNNING, lastError = null)
        try {
            val response = api.brussels()
            val report = mapper.mapWithReport(response, timeProvider.instant())
            val days = report.days
            val metadata = mapper.metadata(response, timeProvider.instant())

            // Every day is validated individually; a partially valid payload is still written but
            // reported as PARTIAL so the health screen can show that some dates were dropped.
            val status = if (report.rejectedDays > 0) {
                SyncMetadataEntity.STATUS_PARTIAL
            } else {
                SyncMetadataEntity.STATUS_OK
            }
            prayerDayDao.upsertAll(days.map { it.toEntity() })
            markSync(
                status = status,
                lastError = null,
                metadata = metadata,
            )
            val stored = prayerDayDao.countInRange(
                days.first().date.toString(),
                days.last().date.toString(),
            )
            return@withLock RefreshResult(
                success = true,
                daysStored = if (stored > 0) stored else days.size,
                message = if (report.rejectedDays > 0) {
                    "${report.rejectedDays} of ${report.totalDays} days were invalid"
                } else {
                    null
                },
            )
        } catch (t: Throwable) {
            if (t is kotlinx.coroutines.CancellationException) throw t
            val error = classify(t)
            markSync(SyncMetadataEntity.STATUS_FAILED, error, t.message)
            return@withLock RefreshResult(
                success = false,
                daysStored = 0,
                error = error,
                message = t.message,
                fromCache = coverage().contains(today),
            )
        }
    }

    private suspend fun markSync(
        status: String,
        lastError: PrayerError?,
        lastMessage: String? = null,
        metadata: PrayerSourceMetadata? = null,
    ) {
        val current = syncMetadataDao.get()
        val cov = runCatching { coverage() }.getOrNull()
        val success = status != SyncMetadataEntity.STATUS_RUNNING &&
            status != SyncMetadataEntity.STATUS_FAILED
        syncMetadataDao.upsert(
            SyncMetadataEntity(
                lastSyncAtEpochMillis = when {
                    status == SyncMetadataEntity.STATUS_RUNNING -> current?.lastSyncAtEpochMillis
                    success -> timeProvider.instant().toEpochMilli()
                    else -> current?.lastSyncAtEpochMillis
                },
                coveredFromIso = cov?.from?.toString(),
                coveredToIso = cov?.to?.toString(),
                status = status,
                lastError = if (success) null else lastError?.name ?: lastMessage?.take(200),
                methodLabel = metadata?.method ?: current?.methodLabel,
                authorityLabel = metadata?.authority ?: current?.authorityLabel,
                licenseLabel = metadata?.license ?: current?.licenseLabel,
                generatedAtIso = metadata?.generatedAt?.toString() ?: current?.generatedAtIso,
            )
        )
    }

    private fun classify(t: Throwable): PrayerError = when (t) {
        is InvalidPrayerDataException -> PrayerError.INVALID_DATA
        is ApiException -> PrayerError.API_ERROR
        is SerializationException -> PrayerError.MALFORMED_RESPONSE
        is IOException -> if (connectivity.isOnline()) PrayerError.API_UNREACHABLE else PrayerError.OFFLINE
        else -> PrayerError.UNKNOWN
    }

    private companion object {
        /** The provider asks for at most one request a day; the UI never triggers one per screen. */
        const val CACHE_TTL_MILLIS = 24 * 60 * 60 * 1000L

        /** Concurrent callers arriving right after a completed sync reuse its result. */
        const val COALESCE_WINDOW_MILLIS = 60 * 1000L
        const val MIN_WINDOW_DAYS = 3L
    }
}

/** Convenience for the day count of a month (used by tests and calendar screens). */
fun YearMonth.dayCount(): Int = lengthOfMonth()
