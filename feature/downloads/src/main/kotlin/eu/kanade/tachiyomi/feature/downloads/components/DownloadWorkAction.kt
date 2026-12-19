package eu.kanade.tachiyomi.feature.downloads.components

import androidx.annotation.StringRes
import eu.kanade.tachiyomi.feature.downloads.R
import eu.kanade.tachiyomi.feature.downloads.state.DownloadGroupKey
import eu.kanade.tachiyomi.feature.downloads.state.DownloadSectionKind
import eu.kanade.tachiyomi.feature.downloads.state.DownloadsEvent

/** The menu entries of a work header inside a section. */
internal enum class DownloadWorkAction(
    @param:StringRes val label: Int,
) {
    MOVE_TO_TOP(R.string.downloads_move_series_to_top),
    MOVE_TO_BOTTOM(R.string.downloads_move_series_to_bottom),
    RETRY(R.string.downloads_retry_series),
    CANCEL(R.string.downloads_cancel_series),
    ;

    fun event(group: DownloadGroupKey): DownloadsEvent =
        when (this) {
            MOVE_TO_TOP -> DownloadsEvent.WorkMovedToTop(group)
            MOVE_TO_BOTTOM -> DownloadsEvent.WorkMovedToBottom(group)
            RETRY -> DownloadsEvent.WorkRetried(group)
            CANCEL -> DownloadsEvent.WorkCanceled(group)
        }

    companion object {
        fun forSection(kind: DownloadSectionKind): List<DownloadWorkAction> =
            when (kind) {
                DownloadSectionKind.DOWNLOADING, DownloadSectionKind.QUEUED -> {
                    listOf(
                        MOVE_TO_TOP,
                        MOVE_TO_BOTTOM,
                        CANCEL,
                    )
                }

                DownloadSectionKind.ERROR -> {
                    listOf(RETRY, CANCEL)
                }

                DownloadSectionKind.COMPLETED -> {
                    emptyList()
                }
            }
    }
}
