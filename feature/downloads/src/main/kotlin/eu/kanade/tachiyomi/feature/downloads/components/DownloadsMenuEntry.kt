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
    val item: DownloadMenuItem,
    val event: DownloadsEvent? = null,
) {
    REORDER_OLDEST(
        item =
            DownloadMenuItem(
                label = R.string.downloads_reorder_oldest,
                icon = R.drawable.ic_arrow_upward_24dp,
            ),
        event = DownloadsEvent.Reorder(DownloadChapterOrder.OLDEST_FIRST),
    ),
    REORDER_NEWEST(
        item =
            DownloadMenuItem(
                label = R.string.downloads_reorder_newest,
                icon = R.drawable.ic_arrow_downward_24dp,
            ),
        event = DownloadsEvent.Reorder(DownloadChapterOrder.NEWEST_FIRST),
    ),
    UPLOAD_DATE_HEADING(
        item =
            DownloadMenuItem(
                label = R.string.downloads_sort_by_upload_date,
                isGroupStart = true,
            ),
    ),
    UPLOAD_DATE_NEWEST(
        item =
            DownloadMenuItem(
                label = R.string.downloads_sort_newest,
                icon = R.drawable.ic_arrow_downward_24dp,
            ),
        event = DownloadsEvent.Reorder(DownloadChapterOrder.UPLOAD_DATE_NEWEST),
    ),
    UPLOAD_DATE_OLDEST(
        item =
            DownloadMenuItem(
                label = R.string.downloads_sort_oldest,
                icon = R.drawable.ic_arrow_upward_24dp,
            ),
        event = DownloadsEvent.Reorder(DownloadChapterOrder.UPLOAD_DATE_OLDEST),
    ),
    CHAPTER_NUMBER_HEADING(
        item =
            DownloadMenuItem(
                label = R.string.downloads_sort_by_chapter_number,
                isGroupStart = true,
            ),
    ),
    CHAPTER_NUMBER_ASCENDING(
        item =
            DownloadMenuItem(
                label = R.string.downloads_sort_ascending,
                icon = R.drawable.ic_arrow_upward_24dp,
            ),
        event = DownloadsEvent.Reorder(DownloadChapterOrder.CHAPTER_NUMBER_ASCENDING),
    ),
    CHAPTER_NUMBER_DESCENDING(
        item =
            DownloadMenuItem(
                label = R.string.downloads_sort_descending,
                icon = R.drawable.ic_arrow_downward_24dp,
            ),
        event = DownloadsEvent.Reorder(DownloadChapterOrder.CHAPTER_NUMBER_DESCENDING),
    ),
    RETRY_ALL(
        item =
            DownloadMenuItem(
                label = R.string.downloads_retry_all,
                icon = R.drawable.ic_refresh_24dp,
                isGroupStart = true,
            ),
        event = DownloadsEvent.RetryAll,
    ),
    CLEAR_COMPLETED(
        item =
            DownloadMenuItem(
                label = R.string.downloads_clear_completed,
                icon = R.drawable.ic_done_all_24dp,
            ),
        event = DownloadsEvent.ClearCompleted,
    ),
    CANCEL_ALL(
        item =
            DownloadMenuItem(
                label = R.string.downloads_cancel_all,
                icon = R.drawable.ic_close_24dp,
                isGroupStart = true,
                isDestructive = true,
            ),
        event = DownloadsEvent.CancelAll,
    ),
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
