package eu.kanade.tachiyomi.feature.manga.state

/** What the selection bar offers for the picked chapters. */
enum class EntryBulkAction {
    MARK_READ,
    MARK_UNREAD,
    BOOKMARK,
    REMOVE_BOOKMARK,
    DOWNLOAD,
    DELETE_DOWNLOAD,
    CANCEL_DOWNLOAD,
    HIDE,
    UNHIDE,
}
