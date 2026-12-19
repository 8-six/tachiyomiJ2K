package eu.kanade.tachiyomi.feature.downloads.state

/** The sections of the queue screen, in screen order. */
enum class DownloadSectionKind {
    DOWNLOADING,
    QUEUED,
    ERROR,
    COMPLETED,
}
