package eu.kanade.tachiyomi.feature.recents.state

/** What the page around the Recents lists asks of the mode it shows. */
sealed interface RecentsPageEvent {
    data class QueryChanged(
        val query: String,
    ) : RecentsPageEvent

    data class KindFilterChanged(
        val filter: RecentsKindFilter,
    ) : RecentsPageEvent

    /** Back on screen: a day may have passed. */
    data object Resumed : RecentsPageEvent

    data object LibraryUpdateRequested : RecentsPageEvent

    data object LibraryUpdateCancelled : RecentsPageEvent

    data object LibraryUpdateNoticeShown : RecentsPageEvent
}
