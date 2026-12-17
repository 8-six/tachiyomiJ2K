package eu.kanade.tachiyomi.feature.recents.state

import androidx.compose.runtime.Immutable

/** Where a chapter stands in the download queue; [progress] runs from 0 to 1 while it downloads. */
@Immutable
data class RecentsChapterDownload(
    val status: RecentsDownloadStatus,
    val progress: Float = 0f,
) {
    /** What a tap does at once, as J2K's `downloadOrRemoveMenu`; null means the tap opens [menuActions]. */
    val tapAction: RecentsDownloadAction?
        get() =
            when (status) {
                RecentsDownloadStatus.NOT_DOWNLOADED -> RecentsDownloadAction.DOWNLOAD

                RecentsDownloadStatus.ERROR -> RecentsDownloadAction.RETRY

                RecentsDownloadStatus.QUEUED,
                RecentsDownloadStatus.DOWNLOADING,
                RecentsDownloadStatus.DOWNLOADED,
                -> null
            }

    val menuActions: List<RecentsDownloadAction>
        get() =
            when (status) {
                RecentsDownloadStatus.QUEUED -> listOf(RecentsDownloadAction.START_NOW, RecentsDownloadAction.CANCEL)
                RecentsDownloadStatus.DOWNLOADING -> listOf(RecentsDownloadAction.CANCEL)
                RecentsDownloadStatus.DOWNLOADED -> listOf(RecentsDownloadAction.DELETE)
                RecentsDownloadStatus.NOT_DOWNLOADED, RecentsDownloadStatus.ERROR -> emptyList()
            }
}
