package eu.kanade.tachiyomi.feature.recents.state

import eu.kanade.tachiyomi.core.domain.WorkKey

sealed interface HistoryEvent {
    data class QueryChanged(
        val query: String,
    ) : HistoryEvent

    data class KindPicked(
        val filter: RecentsKindFilter,
    ) : HistoryEvent

    data class ExpandToggled(
        val key: String,
    ) : HistoryEvent

    data object LoadMore : HistoryEvent

    /** Back on screen: a day may have passed, so the day and week groups are rebuilt. */
    data object Resumed : HistoryEvent

    data class ChaptersRemoved(
        val work: WorkKey,
        val chapterPaths: List<String>,
    ) : HistoryEvent

    data class WorkRemoved(
        val work: WorkKey,
    ) : HistoryEvent

    /** Undo of a swipe: puts back the read dates the swipe removed. */
    data class ChaptersRestored(
        val work: WorkKey,
        val chapters: List<HistoryChapter>,
    ) : HistoryEvent
}
