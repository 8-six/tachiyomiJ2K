package eu.kanade.tachiyomi.feature.downloads.components

import androidx.annotation.StringRes
import eu.kanade.tachiyomi.feature.downloads.R
import eu.kanade.tachiyomi.feature.downloads.state.DownloadItemKey
import eu.kanade.tachiyomi.feature.downloads.state.DownloadSectionKind
import eu.kanade.tachiyomi.feature.downloads.state.DownloadsEvent
import eu.kanade.tachiyomi.core.ui.R as UiR

/** The menu entries of a chapter row, as J2K's download item menu; each section offers what applies to it. */
internal enum class DownloadChapterAction(
    @param:StringRes val label: Int,
) {
    MOVE_TO_TOP(R.string.downloads_move_to_top),
    MOVE_TO_BOTTOM(R.string.downloads_move_to_bottom),
    MOVE_SERIES_TO_TOP(R.string.downloads_move_series_to_top),
    MOVE_SERIES_TO_BOTTOM(R.string.downloads_move_series_to_bottom),
    RETRY(UiR.string.ui_retry),
    RETRY_SERIES(R.string.downloads_retry_series),
    CANCEL(UiR.string.ui_download_cancel),
    CANCEL_SERIES(R.string.downloads_cancel_series),
    DELETE(UiR.string.ui_download_delete),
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
