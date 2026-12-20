package eu.kanade.tachiyomi.feature.downloads.state

/**
 * J2K's "Reorder" choices; both keep the order of works and sort the chapters inside each work. The source-order
 * choices use [DownloadItem.sourceOrder]; the upload-date and chapter-number choices use the chapter metadata.
 */
enum class DownloadChapterOrder {
    OLDEST_FIRST,
    NEWEST_FIRST,
    UPLOAD_DATE_OLDEST,
    UPLOAD_DATE_NEWEST,
    CHAPTER_NUMBER_ASCENDING,
    CHAPTER_NUMBER_DESCENDING,
}
