package eu.kanade.tachiyomi.core.data.stats

import eu.kanade.tachiyomi.domain.library.SeriesType
import eu.kanade.tachiyomi.domain.library.SeriesTypeClassifier
import java.time.Instant
import kotlin.math.roundToInt

/** What a work counts as in the detailed statistics, with the app's names and the trackers' 10 point scale. */
internal class StatsWorkFacts(
    private val lookup: StatsLookup,
) {
    fun seriesType(work: StatsWork): SeriesType =
        SeriesTypeClassifier.classify(tags = work.genres, sourceName = lookup.sourceName(work.sourceId))

    fun language(work: StatsWork): String? = lookup.sourceLanguage(work.sourceId)

    fun startYear(work: StatsWork): Int? =
        work.firstReadAt?.let { millis -> Instant.ofEpochMilli(millis).atZone(lookup.zone()).year }

    fun categoryIds(work: StatsWork): List<Long> =
        work.categories.map { category -> category.id }.ifEmpty { listOf(StatsCategory.DEFAULT_ID) }

    /** A scored track on 10 points; unscored tracks have none. */
    fun trackScore(track: StatsTrack): Double? =
        if (track.score > 0.0) lookup.tenPointScore(syncId = track.syncId, score = track.score) else null

    /** The mean of a work's scored trackers, on 10 points. */
    fun workScore(work: StatsWork): Double? = averageOrNull(work.tracks.mapNotNull(::trackScore))

    /** J2K's group score: the mean of the works' scores, to two decimals. */
    fun meanScore(works: List<StatsWork>): Double? =
        averageOrNull(works.mapNotNull(::workScore))?.let(::roundToTwoDecimals)
}

internal fun averageOrNull(values: List<Double>): Double? = if (values.isEmpty()) null else values.average()

internal fun roundToTwoDecimals(value: Double): Double = (value * HUNDRED).roundToInt() / HUNDRED

private const val HUNDRED = 100.0
