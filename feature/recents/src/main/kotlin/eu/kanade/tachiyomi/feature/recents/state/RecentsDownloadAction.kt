package eu.kanade.tachiyomi.feature.recents.state

enum class RecentsDownloadAction {
    DOWNLOAD,

    /** J2K's "Start downloading now": the queued chapter moves to the front of the queue. */
    START_NOW,
    CANCEL,
    DELETE,
    RETRY,
}
