package eu.kanade.tachiyomi.feature.recents.state

import eu.kanade.tachiyomi.core.domain.WorkKey

sealed interface RecentsEvent {
    data class QueryChanged(
        val query: String,
    ) : RecentsEvent

    data class KindPicked(
        val filter: RecentsKindFilter,
    ) : RecentsEvent

    data class ShownToggled(
        val shown: RecentsShown,
    ) : RecentsEvent

    data object ReadToggled : RecentsEvent

    /** Opens or closes the chapters of an item, or the releases of tomorrow. */
    data class ItemToggled(
        val key: String,
    ) : RecentsEvent

    data object LoadMore : RecentsEvent

    /** Back on screen: a day may have passed. */
    data object Resumed : RecentsEvent

    data class ReadChanged(
        val work: WorkKey,
        val chapterPaths: List<String>,
        val isRead: Boolean,
    ) : RecentsEvent

    data class DownloadsRequested(
        val requests: List<RecentsDownloadRequest>,
    ) : RecentsEvent

    data object SwipeTipDismissed : RecentsEvent

    data object LibraryUpdateRequested : RecentsEvent

    /** Stops the update that [LibraryUpdateRequested] just started. */
    data object LibraryUpdateCancelled : RecentsEvent

    data object LibraryUpdateNoticeShown : RecentsEvent
}
