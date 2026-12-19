package eu.kanade.tachiyomi.core.data

/** One slice of a library distribution: the grouping value (status, source id or kind) and its work count. */
data class StatisticsCount<T>(
    val value: T,
    val works: Long,
)
