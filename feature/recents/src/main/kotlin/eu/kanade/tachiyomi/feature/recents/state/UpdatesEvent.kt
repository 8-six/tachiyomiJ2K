package eu.kanade.tachiyomi.feature.recents.state

import eu.kanade.tachiyomi.core.domain.WorkKey

sealed interface UpdatesEvent {
    data class QueryChanged(
        val query: String,
    ) : UpdatesEvent

    data class KindFilterChanged(
        val filter: RecentsKindFilter,
    ) : UpdatesEvent

    data class ExpandToggled(
        val key: String,
    ) : UpdatesEvent

    data object LoadMore : UpdatesEvent

    /** Back on screen: a day may have passed, so "today" and "yesterday" are worked out again. */
    data object Resumed : UpdatesEvent

    /** J2K's swipe on an update marks its chapter read, or unread when it already was. */
    data class ReadChanged(
        val work: WorkKey,
        val chapterPath: String,
        val isRead: Boolean,
    ) : UpdatesEvent

    data class DownloadRequested(
        val request: RecentsDownloadRequest,
    ) : UpdatesEvent

    /** J2K's pull to refresh on the Updates view: a manual update of the whole library. */
    data object LibraryUpdateRequested : UpdatesEvent

    data object LibraryUpdateCancelled : UpdatesEvent

    data object LibraryUpdateNoticeShown : UpdatesEvent
}
