package eu.kanade.tachiyomi.feature.recents.state

import java.time.LocalDate

sealed interface UpcomingEvent {
    data class QueryChanged(
        val query: String,
    ) : UpcomingEvent

    data class KindFilterChanged(
        val filter: RecentsKindFilter,
    ) : UpcomingEvent

    data object PreviousMonthClicked : UpcomingEvent

    data object NextMonthClicked : UpcomingEvent

    /** Shows that day only; a second click on it shows the whole month again. */
    data class DayClicked(
        val date: LocalDate,
    ) : UpcomingEvent

    data object WholeMonthClicked : UpcomingEvent

    /** Back on screen: a day may have passed, so the dates are worked out again. */
    data object Resumed : UpcomingEvent

    data object LibraryUpdateRequested : UpcomingEvent

    data object LibraryUpdateCancelled : UpcomingEvent

    data object LibraryUpdateNoticeShown : UpcomingEvent
}
