package eu.kanade.tachiyomi.feature.downloads.state

/** J2K's "Reorder" choices; both keep the order of works and sort the chapters inside each work. */
enum class DownloadChapterOrder {
    OLDEST_FIRST,
    NEWEST_FIRST,
}
