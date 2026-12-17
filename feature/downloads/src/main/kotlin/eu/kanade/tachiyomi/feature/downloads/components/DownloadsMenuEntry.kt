package eu.kanade.tachiyomi.feature.downloads.components

import eu.kanade.tachiyomi.feature.downloads.R
import eu.kanade.tachiyomi.feature.downloads.state.DownloadChapterOrder
import eu.kanade.tachiyomi.feature.downloads.state.DownloadsEvent
import eu.kanade.tachiyomi.feature.downloads.state.DownloadsUiState

/** The entries of the queue menu that apply to the current queue. */
internal enum class DownloadsMenuEntry(
    val label: Int,
    val event: DownloadsEvent,
) {
    REORDER_OLDEST(R.string.downloads_reorder_oldest, DownloadsEvent.Reorder(DownloadChapterOrder.OLDEST_FIRST)),
    REORDER_NEWEST(R.string.downloads_reorder_newest, DownloadsEvent.Reorder(DownloadChapterOrder.NEWEST_FIRST)),
    CLEAR_COMPLETED(R.string.downloads_clear_completed, DownloadsEvent.ClearCompleted),
    CANCEL_ALL(R.string.downloads_cancel_all, DownloadsEvent.CancelAll),
    ;

    companion object {
        fun forState(state: DownloadsUiState): List<DownloadsMenuEntry> =
            buildList {
                if (state.hasPending) {
                    add(REORDER_OLDEST)
                    add(REORDER_NEWEST)
                }

                if (state.hasCompleted) add(CLEAR_COMPLETED)

                if (state.hasCancelable) add(CANCEL_ALL)
            }
    }
}
