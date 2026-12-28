package eu.kanade.tachiyomi.feature.recents.state

sealed interface UpcomingEvent {
    data class KindPicked(
        val filter: RecentsKindFilter,
    ) : UpcomingEvent

    /** Back on screen: a day may have passed, so the dates are worked out again. */
    data object Resumed : UpcomingEvent
}
