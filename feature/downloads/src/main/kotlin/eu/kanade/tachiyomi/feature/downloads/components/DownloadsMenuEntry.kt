package eu.kanade.tachiyomi.feature.downloads.components

import eu.kanade.tachiyomi.feature.downloads.R
import eu.kanade.tachiyomi.feature.downloads.state.DownloadChapterOrder
import eu.kanade.tachiyomi.feature.downloads.state.DownloadsEvent
import eu.kanade.tachiyomi.feature.downloads.state.DownloadsUiState

/**
 * The entries of the queue menu that apply to the current queue. An entry without [event] is a heading above the
 * sort choices it names, as J2K's nested reorder submenu does.
 */
internal enum class DownloadsMenuEntry(
    val label: Int,
    val event: DownloadsEvent? = null,
) {
    REORDER_OLDEST(R.string.downloads_reorder_oldest, DownloadsEvent.Reorder(DownloadChapterOrder.OLDEST_FIRST)),
    REORDER_NEWEST(R.string.downloads_reorder_newest, DownloadsEvent.Reorder(DownloadChapterOrder.NEWEST_FIRST)),
    UPLOAD_DATE_HEADING(R.string.downloads_sort_by_upload_date),
    UPLOAD_DATE_NEWEST(
        R.string.downloads_sort_newest,
        DownloadsEvent.Reorder(DownloadChapterOrder.UPLOAD_DATE_NEWEST),
    ),
    UPLOAD_DATE_OLDEST(
        R.string.downloads_sort_oldest,
        DownloadsEvent.Reorder(DownloadChapterOrder.UPLOAD_DATE_OLDEST),
    ),
    CHAPTER_NUMBER_HEADING(R.string.downloads_sort_by_chapter_number),
    CHAPTER_NUMBER_ASCENDING(
        R.string.downloads_sort_ascending,
        DownloadsEvent.Reorder(DownloadChapterOrder.CHAPTER_NUMBER_ASCENDING),
    ),
    CHAPTER_NUMBER_DESCENDING(
        R.string.downloads_sort_descending,
        DownloadsEvent.Reorder(DownloadChapterOrder.CHAPTER_NUMBER_DESCENDING),
    ),
    RETRY_ALL(R.string.downloads_retry_all, DownloadsEvent.RetryAll),
    CLEAR_COMPLETED(R.string.downloads_clear_completed, DownloadsEvent.ClearCompleted),
    CANCEL_ALL(R.string.downloads_cancel_all, DownloadsEvent.CancelAll),
    ;

    companion object {
        fun forState(state: DownloadsUiState): List<DownloadsMenuEntry> =
            buildList {
                if (state.hasPending) {
                    add(REORDER_OLDEST)
                    add(REORDER_NEWEST)
                    add(UPLOAD_DATE_HEADING)
                    add(UPLOAD_DATE_NEWEST)
                    add(UPLOAD_DATE_OLDEST)
                    add(CHAPTER_NUMBER_HEADING)
                    add(CHAPTER_NUMBER_ASCENDING)
                    add(CHAPTER_NUMBER_DESCENDING)
                }

                if (state.hasFailed) add(RETRY_ALL)

                if (state.hasCompleted) add(CLEAR_COMPLETED)

                if (state.hasCancelable) add(CANCEL_ALL)
            }
    }
}
