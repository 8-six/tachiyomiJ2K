package eu.kanade.tachiyomi.ui.main

enum class MainDestination {
    LIBRARY,
    NOVELS,
    RECENTS_GROUPED,
    RECENTS_ALL,
    HISTORY,
    UPDATES,
    UPCOMING,
    BROWSE,
    EXTENSIONS,
    SETTINGS,
    ;

    val isRecents: Boolean
        get() =
            when (this) {
                RECENTS_GROUPED, RECENTS_ALL, HISTORY, UPDATES, UPCOMING -> true
                LIBRARY, NOVELS, BROWSE, EXTENSIONS, SETTINGS -> false
            }

    /** The value J2K stores in `recents_view_type`; null for a destination J2K does not have there. */
    val recentsViewType: Int?
        get() =
            when (this) {
                RECENTS_GROUPED -> 0
                RECENTS_ALL -> 1
                HISTORY -> 2
                UPDATES -> 3
                LIBRARY, NOVELS, UPCOMING, BROWSE, EXTENSIONS, SETTINGS -> null
            }

    companion object {
        /** The Recents view of a stored `recents_view_type`; an unknown one is Grouped, as in J2K. */
        fun ofRecentsViewType(value: Int): MainDestination =
            entries.firstOrNull { destination -> destination.recentsViewType == value } ?: RECENTS_GROUPED
    }
}
