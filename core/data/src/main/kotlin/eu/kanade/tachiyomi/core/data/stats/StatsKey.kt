package eu.kanade.tachiyomi.core.data.stats

import eu.kanade.tachiyomi.domain.library.SeriesType

/** What one group of the detailed statistics stands for. A null value is J2K's "not rated", "unknown" and so on. */
sealed interface StatsKey {
    data class Series(
        val type: SeriesType,
    ) : StatsKey

    /** A publishing status code, as sources report it. */
    data class Status(
        val code: Int,
    ) : StatsKey

    /** A mean score on 10 points, rounded; null is not rated. */
    data class Score(
        val value: Int?,
    ) : StatsKey

    /** A chapter count range; a null [last] has no upper end. */
    data class Length(
        val first: Int,
        val last: Int?,
    ) : StatsKey

    /** The source's language tag; null when the source is unknown. */
    data class Language(
        val tag: String?,
    ) : StatsKey

    data class Source(
        val id: Long,
    ) : StatsKey

    /** A tracker id; null is not tracked. */
    data class Tracker(
        val syncId: Int?,
    ) : StatsKey

    /** A null [name] is the default category. */
    data class Category(
        val id: Long,
        val name: String?,
    ) : StatsKey

    data class Tag(
        val name: String,
    ) : StatsKey

    /** The year the work was first read; null is not started. */
    data class StartYear(
        val year: Int?,
    ) : StatsKey
}
