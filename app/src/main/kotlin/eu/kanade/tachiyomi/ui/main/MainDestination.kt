package eu.kanade.tachiyomi.ui.main

enum class MainDestination {
    LIBRARY,
    NOVELS,
    RECENTS_GROUPED,
    RECENTS_ALL,
    HISTORY,
    UPDATES,
    BROWSE,
    SETTINGS,
    ;

    val isRecents: Boolean
        get() = this == RECENTS_GROUPED || this == RECENTS_ALL || this == HISTORY || this == UPDATES
}
