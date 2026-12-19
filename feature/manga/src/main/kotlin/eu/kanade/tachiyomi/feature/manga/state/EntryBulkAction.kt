package eu.kanade.tachiyomi.feature.manga.state

/** What the selection bar offers for the picked chapters. */
enum class EntryBulkAction {
    MARK_READ,
    MARK_UNREAD,

    /** Offered for one picked chapter: the chapters before it in the list are marked read, as in its menu. */
    MARK_PREVIOUS_READ,
    BOOKMARK,
    REMOVE_BOOKMARK,
    DOWNLOAD,
    DELETE_DOWNLOAD,
}
