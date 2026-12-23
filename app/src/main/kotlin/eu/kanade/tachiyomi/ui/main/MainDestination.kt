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
    SETTINGS,
    ;

    val isRecents: Boolean
        get() =
            when (this) {
                RECENTS_GROUPED, RECENTS_ALL, HISTORY, UPDATES, UPCOMING -> true
                LIBRARY, NOVELS, BROWSE, SETTINGS -> false
            }
}
