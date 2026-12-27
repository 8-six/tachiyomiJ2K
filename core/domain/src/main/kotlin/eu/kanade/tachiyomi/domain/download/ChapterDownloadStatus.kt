package eu.kanade.tachiyomi.domain.download

enum class ChapterDownloadStatus {
    NOT_DOWNLOADED,
    QUEUED,
    DOWNLOADING,
    DOWNLOADED,
    ERROR,
}
