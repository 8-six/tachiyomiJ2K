package eu.kanade.tachiyomi.feature.recents.state

sealed interface RecentsEvent {
    /** The tab the screen sits in: J2K's grouped Recents or its ungrouped "All". */
    data class ModeSet(
        val isGrouped: Boolean,
    ) : RecentsEvent

    data class QueryChanged(
        val query: String,
    ) : RecentsEvent

    data class KindFilterChanged(
        val filter: RecentsKindFilter,
    ) : RecentsEvent

    data object LoadMore : RecentsEvent

    /** Back on screen: times are counted again from now. */
    data object Resumed : RecentsEvent

    /** A change a reading row asks for: removing or restoring its history. */
    data class HistoryChanged(
        val event: HistoryEvent,
    ) : RecentsEvent

    /** A change a new chapter or addition row asks for: marking its chapter read or unread. */
    data class UpdatesChanged(
        val event: UpdatesEvent,
    ) : RecentsEvent

    /** J2K's pull to refresh on the Recents and All views: a manual update of the whole library. */
    data object LibraryUpdateRequested : RecentsEvent

    data object LibraryUpdateCancelled : RecentsEvent

    data object LibraryUpdateNoticeShown : RecentsEvent
}
