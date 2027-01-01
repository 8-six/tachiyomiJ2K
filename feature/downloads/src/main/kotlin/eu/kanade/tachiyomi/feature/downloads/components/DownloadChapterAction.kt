package eu.kanade.tachiyomi.feature.downloads.components

import eu.kanade.tachiyomi.feature.downloads.R
import eu.kanade.tachiyomi.feature.downloads.state.DownloadItemKey
import eu.kanade.tachiyomi.feature.downloads.state.DownloadSectionKind
import eu.kanade.tachiyomi.feature.downloads.state.DownloadsEvent
import eu.kanade.tachiyomi.core.ui.R as UiR

/** The menu entries of a chapter row, as J2K's download item menu; each section offers what applies to it. */
internal enum class DownloadChapterAction(
    val item: DownloadMenuItem,
) {
    MOVE_TO_TOP(DownloadMenuItem(label = R.string.downloads_move_to_top, icon = R.drawable.ic_arrow_upward_24dp)),
    MOVE_TO_BOTTOM(
        DownloadMenuItem(label = R.string.downloads_move_to_bottom, icon = R.drawable.ic_arrow_downward_24dp),
    ),
    MOVE_SERIES_TO_TOP(
        DownloadMenuItem(
            label = R.string.downloads_move_series_to_top,
            icon = R.drawable.ic_chevron_double_up_24dp,
            isGroupStart = true,
        ),
    ),
    MOVE_SERIES_TO_BOTTOM(
        DownloadMenuItem(
            label = R.string.downloads_move_series_to_bottom,
            icon = R.drawable.ic_chevron_double_down_24dp,
        ),
    ),
    RETRY(DownloadMenuItem(label = UiR.string.ui_retry, icon = R.drawable.ic_refresh_24dp)),
    RETRY_SERIES(DownloadMenuItem(label = R.string.downloads_retry_series, icon = R.drawable.ic_sync_24dp)),
    CANCEL(
        DownloadMenuItem(
            label = UiR.string.ui_download_cancel,
            icon = R.drawable.ic_close_24dp,
            isGroupStart = true,
            isDestructive = true,
        ),
    ),
    CANCEL_SERIES(
        DownloadMenuItem(
            label = R.string.downloads_cancel_series,
            icon = R.drawable.ic_download_off_24dp,
            isDestructive = true,
        ),
    ),
    DELETE(
        DownloadMenuItem(
            label = UiR.string.ui_download_delete,
            icon = R.drawable.ic_delete_24dp,
            isDestructive = true,
        ),
    ),
    ;

    fun event(key: DownloadItemKey): DownloadsEvent =
        when (this) {
            MOVE_TO_TOP -> DownloadsEvent.MoveToTop(key)
            MOVE_TO_BOTTOM -> DownloadsEvent.MoveToBottom(key)
            MOVE_SERIES_TO_TOP -> DownloadsEvent.WorkMovedToTop(key.group)
            MOVE_SERIES_TO_BOTTOM -> DownloadsEvent.WorkMovedToBottom(key.group)
            RETRY -> DownloadsEvent.Retry(key)
            RETRY_SERIES -> DownloadsEvent.WorkRetried(key.group)
            CANCEL -> DownloadsEvent.Cancel(key)
            CANCEL_SERIES -> DownloadsEvent.WorkCanceled(key.group)
            DELETE -> DownloadsEvent.Delete(key)
        }

    companion object {
        fun forSection(kind: DownloadSectionKind): List<DownloadChapterAction> =
            when (kind) {
                DownloadSectionKind.DOWNLOADING, DownloadSectionKind.QUEUED -> {
                    listOf(
                        MOVE_TO_TOP,
                        MOVE_TO_BOTTOM,
                        MOVE_SERIES_TO_TOP,
                        MOVE_SERIES_TO_BOTTOM,
                        CANCEL,
                        CANCEL_SERIES,
                    )
                }

                DownloadSectionKind.ERROR -> {
                    listOf(RETRY, RETRY_SERIES, CANCEL, CANCEL_SERIES)
                }

                DownloadSectionKind.COMPLETED -> {
                    listOf(DELETE)
                }
            }
    }
}
