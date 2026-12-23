package eu.kanade.tachiyomi.domain.library

import java.time.Instant
import java.time.ZoneId
import kotlin.math.roundToInt

/**
 * What J2K's filtered library shows, such as the works behind one row of the statistics. It takes the place of the
 * library's own filter; an empty set or a null does not narrow anything.
 */
data class LibraryScope(
    val statuses: Set<PublicationStatus> = emptySet(),
    val seriesTypes: Set<SeriesType> = emptySet(),
    val sourceIds: Set<Long> = emptySet(),
    /** Source languages; an empty tag is a source whose language is unknown. */
    val languageTags: Set<String> = emptySet(),
    /** Category ids; [NO_CATEGORY] is the works in no category. */
    val categoryIds: Set<Long> = emptySet(),
    /** Tags the work must all have, whatever their case. */
    val tags: List<String> = emptyList(),
    val tracked: FilterState = FilterState.IGNORE,
    /** Narrows [tracked] to one tracker. */
    val trackerId: Long? = null,
    /** The mean score rounded to 1..10, or [NOT_RATED]. */
    val score: Int? = null,
    /** The year the work was first read, or [NOT_STARTED]. */
    val startYear: Int? = null,
    val chapters: IntRange? = null,
) {
    companion object {
        const val NO_CATEGORY = 0L
        const val NOT_RATED = 0
        const val NOT_STARTED = 0
    }
}

fun LibraryScope.matches(
    entry: LibraryEntry,
    zone: ZoneId = ZoneId.systemDefault(),
): Boolean {
    val details = entry.details
    val filter = LibraryFilter(tracked = tracked, trackerId = trackerId, tags = tags)

    return filter.matches(entry) &&
        isIn(statuses, details.publication.status) &&
        isIn(seriesTypes, details.publication.seriesType) &&
        isIn(sourceIds, entry.key.sourceId) &&
        isIn(languageTags, details.source.languageTag.orEmpty()) &&
        isIn(categoryIds, details.category?.id ?: LibraryScope.NO_CATEGORY) &&
        (score == null || score == roundedScore(details.activity.tracking.score)) &&
        (startYear == null || startYear == firstReadYear(details.activity, zone)) &&
        // The statistics count every chapter, hidden ones included.
        (chapters == null || entry.chapters.listed in chapters)
}

private fun <T> isIn(
    picked: Set<T>,
    value: T?,
): Boolean = picked.isEmpty() || value in picked

// A low score rounds up to 1, so it stays apart from a work without one.
private fun roundedScore(score: Float): Int =
    if (score > 0f) score.roundToInt().coerceIn(minimumValue = 1, maximumValue = MAX_SCORE) else LibraryScope.NOT_RATED

private fun firstReadYear(
    activity: LibraryActivity,
    zone: ZoneId,
): Int =
    activity.firstReadAt?.let { millis -> Instant.ofEpochMilli(millis).atZone(zone).year } ?: LibraryScope.NOT_STARTED

private const val MAX_SCORE = 10
