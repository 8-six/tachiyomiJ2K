package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.domain.library.SeriesType

/**
 * J2K's "Edit N series" over the picked works. A null [status] or [seriesType] keeps each work's own, a reset
 * goes back to the source, and tags are added or removed by name in any case, after [areTagsReset].
 */
data class WorkBulkEdit(
    val status: Int? = null,
    val isStatusReset: Boolean = false,
    val seriesType: SeriesType? = null,
    val isSeriesTypeReset: Boolean = false,
    val areTagsReset: Boolean = false,
    val addedTags: List<String> = emptyList(),
    val removedTags: List<String> = emptyList(),
) {
    val isEmpty: Boolean
        get() =
            status == null &&
                !isStatusReset &&
                seriesType == null &&
                !isSeriesTypeReset &&
                !areTagsReset &&
                addedTags.none(String::isNotBlank) &&
                removedTags.none(String::isNotBlank)
}
