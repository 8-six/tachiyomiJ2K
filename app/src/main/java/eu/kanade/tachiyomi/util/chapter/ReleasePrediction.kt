package eu.kanade.tachiyomi.util.chapter

import java.util.concurrent.TimeUnit

// KMK -->

/**
 * Estimates when the next chapter of a series will appear from its own upload history: the median
 * gap between recent release days added to the latest release. It is a guess, never a promise.
 */
object ReleasePrediction {
    private const val MIN_RELEASE_DAYS = 4
    private const val MAX_GAPS = 10
    private const val MAX_INTERVAL_DAYS = 90L

    /**
     * @param uploadDates chapter upload timestamps in millis; 0 or negative values are ignored.
     * @param now the current time in millis.
     * @return the expected timestamp, or null when there is too little history, the series is
     * released too rarely, or the expected date has already passed (the pattern did not hold).
     */
    fun predictNext(
        uploadDates: List<Long>,
        now: Long,
    ): Long? {
        val releaseDays = releaseDays(uploadDates)
        val median = medianGap(releaseDays) ?: return null
        val expected = ((releaseDays.last() + median) * DAY_MILLIS).toLong()
        return expected.takeIf { it > now }
    }

    // 8SIX -->

    /** The rounded median number of days between recent releases, or null like [predictNext]. */
    fun medianIntervalDays(uploadDates: List<Long>): Int? =
        medianGap(releaseDays(uploadDates))?.let {
            kotlin.math
                .round(it)
                .toInt()
                .coerceAtLeast(1)
        }

    /**
     * Whether a series' next chapter isn't due yet, so a library update can skip it: it's still more than a day (or a
     * quarter of its usual gap, if longer) before the predicted date. Series without a steady pattern, released almost
     * daily, or already past their predicted date (late, so worth checking) are never skipped.
     */
    fun isBeforeReleaseWindow(
        uploadDates: List<Long>,
        now: Long,
    ): Boolean {
        val releaseDays = releaseDays(uploadDates)
        val median = medianGap(releaseDays) ?: return false
        if (median < 2) return false
        val expected = ((releaseDays.last() + median) * DAY_MILLIS).toLong()
        val grace = maxOf(DAY_MILLIS, (median * DAY_MILLIS / 4).toLong())
        return now < expected - grace
    }

    private val DAY_MILLIS = TimeUnit.DAYS.toMillis(1)

    private fun releaseDays(uploadDates: List<Long>) =
        uploadDates
            .filter { it > 0 }
            .map { it / DAY_MILLIS }
            .distinct()
            .sorted()

    private fun medianGap(releaseDays: List<Long>): Double? {
        if (releaseDays.size < MIN_RELEASE_DAYS) return null
        val gaps =
            releaseDays
                .takeLast(MAX_GAPS + 1)
                .zipWithNext { a, b -> b - a }
                .sorted()
        val median =
            if (gaps.size % 2 == 1) {
                gaps[gaps.size / 2].toDouble()
            } else {
                (gaps[gaps.size / 2 - 1] + gaps[gaps.size / 2]) / 2.0
            }
        return median.takeIf { it <= MAX_INTERVAL_DAYS }
    }
    // 8SIX <--
}
// KMK <--
