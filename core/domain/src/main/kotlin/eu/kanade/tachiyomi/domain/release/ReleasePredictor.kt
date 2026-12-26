package eu.kanade.tachiyomi.domain.release

import eu.kanade.tachiyomi.domain.library.PublicationStatus
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * Estimates when a work releases next from the days its last chapters came out. The rule and its limits are
 * in the project's OpenChamber knowledge.
 */
object ReleasePredictor {
    /** How far back the chapter dates matter, enough for the slowest work that still gets a date. */
    const val HISTORY_DAYS = 400L

    private const val MIN_RELEASE_DAYS = 4
    private const val MIN_REGULAR_GAPS = 4
    private const val RECENT_GAPS = 8
    private const val MAX_INTERVAL_DAYS = 62
    private const val MIN_REPEATED_INTERVAL_DAYS = 5
    private const val SAME_CHAPTER_DAYS = 60L
    private const val MIN_SILENCE_DAYS = 14
    private const val SILENT_INTERVALS = 3
    private const val REGULAR_MISSED_RELEASES = 1
    private const val REGULAR_SHARE = 0.75
    private const val TOLERANCE_DIVISOR = 5

    /** Works a source calls ongoing, and those it says nothing about, as many sources send no status. */
    val activeStatuses: Set<Int> = setOf(PublicationStatus.UNKNOWN.ordinal, PublicationStatus.ONGOING.ordinal)

    /**
     * The releases expected from [today] to [until], both included, with days counted in [zone]. Returns null when
     * the work ended or paused, has too few dated releases, is too slow, or has been silent for too long.
     */
    fun predict(
        history: ReleaseHistory,
        today: LocalDate,
        until: LocalDate,
        zone: ZoneId,
    ): ReleaseForecast? {
        if (history.status !in activeStatuses) return null

        val uploads = releaseDays(history.uploads(zone = zone, today = today))
        val isUploadDated = uploads.size >= MIN_RELEASE_DAYS
        val days = if (isUploadDated) uploads else releaseDays(history.fetches(zone = zone, today = today))

        return if (days.size < MIN_RELEASE_DAYS) {
            null
        } else {
            forecast(days = days, isUploadDated = isUploadDated, today = today, until = until)
        }
    }

    private fun forecast(
        days: List<ReleaseDay>,
        isUploadDated: Boolean,
        today: LocalDate,
        until: LocalDate,
    ): ReleaseForecast? {
        val gaps =
            days
                .takeLast(RECENT_GAPS + 1)
                .zipWithNext { earlier, later -> ChronoUnit.DAYS.between(earlier.date, later.date).toInt() }

        val interval = median(gaps)
        val silence = ChronoUnit.DAYS.between(days.last().date, today).toInt()

        if (interval > MAX_INTERVAL_DAYS || silence > (SILENT_INTERVALS * interval).coerceAtLeast(MIN_SILENCE_DAYS)) {
            return null
        }

        // A late work moves forward by whole intervals, so a weekly series keeps its weekday.
        val steps = (silence + interval - 1).floorDiv(interval).coerceAtLeast(1)
        val isRegular = isUploadDated && isEven(gaps, interval) && steps - 1 <= REGULAR_MISSED_RELEASES
        val first =
            days
                .last()
                .date
                .plusDays(steps.toLong() * interval)
        val dates = generateSequence(first) { date -> date.plusDays(interval.toLong()) }.takeWhile { it <= until }
        // One date is enough for an uneven work, and a daily one would fill every day of the calendar.
        val shown = if (isRegular && interval >= MIN_REPEATED_INTERVAL_DAYS) dates else dates.take(1)
        val numbers = NextNumbers.after(days)
        val releases =
            shown
                .mapIndexed { index, date -> PredictedRelease(date = date, chapterNumber = numbers?.numberAt(index)) }
                .toList()

        return if (releases.isEmpty()) {
            null
        } else {
            ReleaseForecast(
                intervalDays = interval,
                confidence = if (isRegular) ReleaseConfidence.REGULAR else ReleaseConfidence.ROUGH,
                releases = releases,
            )
        }
    }

    private fun isEven(
        gaps: List<Int>,
        interval: Int,
    ): Boolean {
        val tolerance = (interval / TOLERANCE_DIVISOR).coerceAtLeast(1)
        val even = gaps.count { gap -> abs(gap - interval) <= tolerance }

        return gaps.size >= MIN_REGULAR_GAPS && even >= gaps.size * REGULAR_SHARE
    }

    private fun ReleaseHistory.uploads(
        zone: ZoneId,
        today: LocalDate,
    ): List<Pair<LocalDate, Double?>> =
        chapters.mapNotNull { chapter ->
            dayOf(millis = chapter.dateUpload, zone = zone)
                ?.takeIf { day -> day <= today }
                ?.let { day -> day to chapter.number }
        }

    // Chapters stored when the work was added share one fetch date, so only the ones a later update found count.
    private fun ReleaseHistory.fetches(
        zone: ZoneId,
        today: LocalDate,
    ): List<Pair<LocalDate, Double?>> =
        chapters.mapNotNull { chapter ->
            dayOf(millis = chapter.dateFetch, zone = zone)
                ?.takeIf { day -> chapter.dateFetch > dateAdded && day <= today }
                ?.let { day -> day to chapter.number }
        }

    private fun dayOf(
        millis: Long,
        zone: ZoneId,
    ): LocalDate? = if (millis > 0L) Instant.ofEpochMilli(millis).atZone(zone).toLocalDate() else null

    // One entry per day, oldest first; the same chapter from a second group soon after is not a new release.
    private fun releaseDays(chapters: List<Pair<LocalDate, Double?>>): List<ReleaseDay> {
        val seen = mutableMapOf<Double, LocalDate>()

        val sorted = chapters.sortedBy { (day, _) -> day }
        val fresh =
            sorted.filter { (day, number) ->
                val first = number?.takeIf { it >= 0.0 }?.let { known -> seen.getOrPut(known) { day } } ?: day

                ChronoUnit.DAYS.between(first, day) !in 1..SAME_CHAPTER_DAYS
            }

        val numbersByDay = fresh.groupBy({ (day, _) -> day }, { (_, number) -> number })

        return numbersByDay.map { (day, numbers) ->
            ReleaseDay(date = day, lastNumber = numbers.filterNotNull().filter { it >= 0.0 }.maxOrNull())
        }
    }

    private data class ReleaseDay(
        val date: LocalDate,
        val lastNumber: Double?,
    )

    /** The chapter each coming release starts at: one after the last, then [step] more every time. */
    private class NextNumbers(
        val first: Int,
        val step: Int,
    ) {
        fun numberAt(index: Int): Int = first + index * step

        companion object {
            fun after(days: List<ReleaseDay>): NextNumbers? {
                val numbers = days.takeLast(RECENT_GAPS + 1).map { day -> day.lastNumber }
                val last = numbers.last()
                val previous = numbers[numbers.lastIndex - 1]
                val isStuck = last != null && previous != null && last <= previous

                if (last == null || isStuck) return null

                val steps =
                    numbers.zipWithNext { earlier, later ->
                        if (earlier == null || later == null) 1 else (floor(later) - floor(earlier)).toInt()
                    }

                return NextNumbers(first = floor(last).toInt() + 1, step = median(steps).coerceAtLeast(1))
            }
        }
    }
}

private fun median(values: List<Int>): Int {
    val sorted = values.sorted()
    val middle = sorted.size / 2

    return if (sorted.size % 2 == 1) {
        sorted[middle]
    } else {
        ((sorted[middle - 1] + sorted[middle]) / 2.0).roundToInt()
    }
}
