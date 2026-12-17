package eu.kanade.tachiyomi.feature.manga.state

enum class EntryDownloadAction {
    DOWNLOAD,

    /** J2K's "Start downloading now": the queued chapter moves to the front of the queue. */
    START_NOW,
    CANCEL,
    DELETE,
    RETRY,
}
