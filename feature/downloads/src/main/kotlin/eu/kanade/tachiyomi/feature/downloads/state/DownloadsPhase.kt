package eu.kanade.tachiyomi.feature.downloads.state

/** What the queue's page shows as a whole; it changes from one to another with a transition. */
enum class DownloadsPhase {
    LOADING,
    FAILED,
    EMPTY,
    QUEUE,
}
