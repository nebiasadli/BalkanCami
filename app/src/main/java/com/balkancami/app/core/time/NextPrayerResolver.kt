package com.balkancami.app.core.time

import com.balkancami.app.domain.model.NextPrayer
import com.balkancami.app.domain.model.PrayerTimes
import java.time.Duration
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Resolves the next prayer from the local calendar.
 *
 * The countdown is always recomputed from the real clock; nothing is decremented from a previous
 * value. After Isha the resolver moves to the next day's Fajr, and a midnight rollover is handled
 * by simply passing the new "today". A missing calendar returns null so the UI can show an honest
 * empty state instead of fake times.
 */
@Singleton
class NextPrayerResolver @Inject constructor() {

    fun resolve(
        now: Instant,
        today: PrayerTimes?,
        tomorrow: PrayerTimes?,
    ): NextPrayer? {
        val todaysUpcoming = today?.chronological()?.filter { it.second.isAfter(now) }.orEmpty()
        if (todaysUpcoming.isNotEmpty()) {
            val next = todaysUpcoming.first()
            return NextPrayer(
                type = next.first,
                date = today!!.date,
                instant = next.second,
                remaining = Duration.between(now, next.second),
                previousInstant = today.chronological().lastOrNull { !it.second.isAfter(now) }?.second,
            )
        }

        val tomorrows = tomorrow?.chronological().orEmpty()
        if (tomorrows.isNotEmpty()) {
            val next = tomorrows.first()
            return NextPrayer(
                type = next.first,
                date = tomorrow!!.date,
                instant = next.second,
                remaining = Duration.between(now, next.second),
                previousInstant = today?.chronological()?.lastOrNull()?.second,
            )
        }
        return null
    }

    /**
     * Fraction of the current interval that has elapsed, used by the circular progress ring.
     * Returns 0 when the previous entry is unknown.
     */
    fun progress(now: Instant, next: NextPrayer): Float {
        val previous = next.previousInstant ?: return 0f
        val total = Duration.between(previous, next.instant).seconds
        if (total <= 0) return 0f
        val elapsed = Duration.between(previous, now).seconds
        return (elapsed.toDouble() / total.toDouble()).toFloat().coerceIn(0f, 1f)
    }

    /** True when [now] falls on a different day than the supplied calendar entry. */
    fun isStale(today: PrayerTimes?, currentDate: java.time.LocalDate): Boolean =
        today == null || today.date != currentDate
}
