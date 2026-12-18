package eu.kanade.tachiyomi.feature.reader.manga.state

/** What a page action tells the reader once it ends, as J2K's toasts do. */
enum class PageActionMessage {
    SAVED,
    SAVE_FAILED,
    SHARE_FAILED,
    COVER_UPDATED,
    COVER_NOT_IN_LIBRARY,
    COVER_TOO_LARGE,
    COVER_FAILED,
}
