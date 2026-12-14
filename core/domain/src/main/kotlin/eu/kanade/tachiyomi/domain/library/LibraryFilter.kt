package eu.kanade.tachiyomi.domain.library

import eu.kanade.tachiyomi.core.domain.MediaKind

data class LibraryFilter(
    val mediaKind: MediaKind? = null,
    val unread: UnreadFilter = UnreadFilter.IGNORE,
    val downloaded: FilterState = FilterState.IGNORE,
    val completed: FilterState = FilterState.IGNORE,
    val tracked: FilterState = FilterState.IGNORE,
    val bookmarked: FilterState = FilterState.IGNORE,
    val seriesType: SeriesType? = null,
    val trackerId: Long? = null,
) {
    val isActive: Boolean
        get() {
            val hasTrackerFilter = trackerId != null && tracked != FilterState.IGNORE

            return mediaKind != null ||
                unread != UnreadFilter.IGNORE ||
                downloaded != FilterState.IGNORE ||
                completed != FilterState.IGNORE ||
                tracked != FilterState.IGNORE ||
                bookmarked != FilterState.IGNORE ||
                seriesType != null ||
                hasTrackerFilter
        }
}
