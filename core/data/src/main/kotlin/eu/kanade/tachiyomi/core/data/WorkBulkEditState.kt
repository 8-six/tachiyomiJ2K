package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.domain.library.SeriesType

/**
 * What the picked works share when J2K's bulk edit opens: a status or series type only when every work has the
 * same one, and the tags every work carries, shown now ([sharedTags]) and from the source ([sourceSharedTags]).
 */
data class WorkBulkEditState(
    val commonStatus: Int? = null,
    val commonSeriesType: SeriesType? = null,
    val sharedTags: List<WorkBulkTag> = emptyList(),
    val sourceSharedTags: List<WorkBulkTag> = emptyList(),
)
