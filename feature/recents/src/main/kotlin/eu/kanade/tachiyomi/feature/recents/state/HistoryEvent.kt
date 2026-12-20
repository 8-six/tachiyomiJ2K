package eu.kanade.tachiyomi.feature.recents.state

import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.preferences.GroupType

sealed interface HistoryEvent {
    data class QueryChanged(
        val query: String,
    ) : HistoryEvent

    data class KindFilterChanged(
        val filter: RecentsKindFilter,
    ) : HistoryEvent

    data class GroupingChanged(
        val grouping: GroupType,
    ) : HistoryEvent

    data class ExpandToggled(
        val key: String,
    ) : HistoryEvent

    data object LoadMore : HistoryEvent

    /** Back on screen: a day may have passed, so the day and week groups are rebuilt. */
    data object Resumed : HistoryEvent

    data class ChapterHistoryRemoved(
        val work: WorkKey,
        val chapterPath: String,
    ) : HistoryEvent

    data class WorkHistoryRemoved(
        val work: WorkKey,
    ) : HistoryEvent

    /** Undo of a swipe: puts back the read date the swipe removed. */
    data class ChapterHistoryRestored(
        val work: WorkKey,
        val chapter: HistoryChapter,
    ) : HistoryEvent

    data class DownloadRequested(
        val request: RecentsDownloadRequest,
    ) : HistoryEvent

    /** J2K's pull to refresh on History: a manual update of the whole library. */
    data object LibraryUpdateRequested : HistoryEvent

    data object LibraryUpdateCancelled : HistoryEvent

    data object LibraryUpdateNoticeShown : HistoryEvent
}
