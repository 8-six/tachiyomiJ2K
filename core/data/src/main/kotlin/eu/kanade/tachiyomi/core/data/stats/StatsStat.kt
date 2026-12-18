package eu.kanade.tachiyomi.core.data.stats

/** J2K's detailed statistics, in its order. */
enum class StatsStat {
    SERIES_TYPE,
    STATUS,
    READ_DURATION,
    SCORE,
    LENGTH,
    LANGUAGE,
    SOURCE,
    TRACKER,
    CATEGORY,
    TAG,
    START_YEAR,
    ;

    /** J2K keeps the score, length and start year groups in their own order instead of sorting them. */
    val isSortable: Boolean
        get() = this !in setOf(SCORE, LENGTH, START_YEAR, READ_DURATION)
}
