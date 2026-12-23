package eu.kanade.tachiyomi.feature.browse.state

import eu.kanade.tachiyomi.domain.browse.BrowseSource
import eu.kanade.tachiyomi.domain.browse.SourceContentType

sealed interface BrowseEvent {
    data class QueryChanged(
        val query: String,
    ) : BrowseEvent

    data class ContentTypeSelected(
        val contentType: SourceContentType,
    ) : BrowseEvent

    data object GroupingToggled : BrowseEvent

    data class PinToggled(
        val sourceId: Long,
    ) : BrowseEvent

    data class SourceHidden(
        val sourceId: Long,
    ) : BrowseEvent

    /** Undo of a swipe: shows the source again. */
    data class SourceUnhidden(
        val sourceId: Long,
    ) : BrowseEvent

    /** The source is about to open; it becomes the last used one unless incognito is on. */
    data class SourceOpened(
        val source: BrowseSource,
    ) : BrowseEvent

    data class Category(
        val event: SourceCategoryEvent,
    ) : BrowseEvent

    data object Retried : BrowseEvent
}
