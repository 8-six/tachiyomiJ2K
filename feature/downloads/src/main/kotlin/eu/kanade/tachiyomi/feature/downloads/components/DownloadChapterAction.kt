package eu.kanade.tachiyomi.feature.downloads.components

import androidx.annotation.StringRes
import eu.kanade.tachiyomi.feature.downloads.R
import eu.kanade.tachiyomi.feature.downloads.state.DownloadItemKey
import eu.kanade.tachiyomi.feature.downloads.state.DownloadSectionKind
import eu.kanade.tachiyomi.feature.downloads.state.DownloadsEvent

/** The menu entries of a chapter row, as J2K's download item menu; each section offers what applies to it. */
internal enum class DownloadChapterAction(
    @param:StringRes val label: Int,
) {
    MOVE_TO_TOP(R.string.downloads_move_to_top),
    MOVE_TO_BOTTOM(R.string.downloads_move_to_bottom),
    RETRY(R.string.downloads_retry),
    CANCEL(R.string.downloads_cancel),
    DELETE(R.string.downloads_delete),
    ;

    fun event(key: DownloadItemKey): DownloadsEvent =
        when (this) {
            MOVE_TO_TOP -> DownloadsEvent.MoveToTop(key)
            MOVE_TO_BOTTOM -> DownloadsEvent.MoveToBottom(key)
            RETRY -> DownloadsEvent.Retry(key)
            CANCEL -> DownloadsEvent.Cancel(key)
            DELETE -> DownloadsEvent.Delete(key)
        }

    companion object {
        fun forSection(kind: DownloadSectionKind): List<DownloadChapterAction> =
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
                    listOf(DELETE)
                }
            }
    }
}
