package eu.kanade.tachiyomi.feature.recents.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.preferences.ShowRecentsDls
import eu.kanade.tachiyomi.domain.download.ChapterDownload
import eu.kanade.tachiyomi.domain.download.ChapterDownloadAction
import eu.kanade.tachiyomi.domain.download.ChapterDownloadStatus

/** The download buttons of one work's rows, keyed by chapter path. */
@Immutable
data class RecentsWorkDownloads(
    val mode: ShowRecentsDls = ShowRecentsDls.None,
    val chapters: Map<String, ChapterDownload> = emptyMap(),
)

/** The button of a row that stands for all of [chapters], or null for none. */
internal fun RecentsWorkDownloads.button(chapters: List<RecentsItemChapter>): ChapterDownload? {
    val shown = chapters.mapNotNull { chapter -> button(chapterPath = chapter.path, isRead = chapter.isRead) }
    val statuses = shown.map { download -> download.status }

    return when {
        shown.isEmpty() -> null
        ChapterDownloadStatus.DOWNLOADING in statuses -> downloading(shown)
        ChapterDownloadStatus.QUEUED in statuses -> ChapterDownload(ChapterDownloadStatus.QUEUED)
        ChapterDownloadStatus.ERROR in statuses -> ChapterDownload(ChapterDownloadStatus.ERROR)
        ChapterDownloadStatus.NOT_DOWNLOADED in statuses -> ChapterDownload(ChapterDownloadStatus.NOT_DOWNLOADED)
        else -> ChapterDownload(ChapterDownloadStatus.DOWNLOADED)
    }
}

/** The button a chapter row shows under J2K's "Show download button" rule, or null for none. */
fun RecentsWorkDownloads.button(
    chapterPath: String,
    isRead: Boolean,
): ChapterDownload? {
    val download = chapters[chapterPath] ?: return null
    val isInQueueOrOnDisk = download.status != ChapterDownloadStatus.NOT_DOWNLOADED
    val isShown =
        when (mode) {
            ShowRecentsDls.None -> false
            ShowRecentsDls.OnlyUnread -> !isRead
            ShowRecentsDls.OnlyDownloaded -> isInQueueOrOnDisk
            ShowRecentsDls.UnreadOrDownloaded -> !isRead || isInQueueOrOnDisk
            ShowRecentsDls.All -> true
        }

    return download.takeIf { isShown }
}

/** What [action] on a row of [chapters] asks of each one it can change, in reading order. */
internal fun RecentsWorkDownloads.requests(
    work: WorkKey,
    chapters: List<RecentsItemChapter>,
    action: ChapterDownloadAction,
): List<RecentsDownloadRequest> {
    val inReadingOrder = chapters.asReversed()
    val requests =
        inReadingOrder.mapNotNull { chapter ->
            accepted(chapterPath = chapter.path, action = action)?.let { accepted ->
                RecentsDownloadRequest(
                    chapter = RecentsDownloadChapter(work = work, chapterPath = chapter.path),
                    action = accepted,
                )
            }
        }

    // Each one goes to the front of the queue, so the first to read goes last.
    return if (action == ChapterDownloadAction.START_NOW) requests.asReversed() else requests
}

/** Whether a swipe can download one of [chapters]. */
internal fun RecentsWorkDownloads.canDownload(chapters: List<RecentsItemChapter>): Boolean =
    chapters.any { chapter -> accepted(chapterPath = chapter.path, action = ChapterDownloadAction.DOWNLOAD) != null }

private fun RecentsWorkDownloads.accepted(
    chapterPath: String,
    action: ChapterDownloadAction,
): ChapterDownloadAction? = chapters[chapterPath]?.run { status.accepting(action) }

private fun ChapterDownloadStatus.accepting(action: ChapterDownloadAction): ChapterDownloadAction? =
    when (action) {
        ChapterDownloadAction.DOWNLOAD, ChapterDownloadAction.RETRY -> {
            when (this) {
                ChapterDownloadStatus.NOT_DOWNLOADED -> ChapterDownloadAction.DOWNLOAD

                ChapterDownloadStatus.ERROR -> ChapterDownloadAction.RETRY

                ChapterDownloadStatus.QUEUED,
                ChapterDownloadStatus.DOWNLOADING,
                ChapterDownloadStatus.DOWNLOADED,
                -> null
            }
        }

        ChapterDownloadAction.START_NOW -> {
            action.takeIf { this == ChapterDownloadStatus.QUEUED }
        }

        ChapterDownloadAction.CANCEL -> {
            action.takeIf { this == ChapterDownloadStatus.QUEUED || this == ChapterDownloadStatus.DOWNLOADING }
        }

        ChapterDownloadAction.DELETE -> {
            action.takeIf { this == ChapterDownloadStatus.DOWNLOADED }
        }
    }

// The share of all that was asked for, where a chapter still waiting counts as none of it.
private fun downloading(downloads: List<ChapterDownload>): ChapterDownload {
    val asked = downloads.filter { download -> download.status != ChapterDownloadStatus.NOT_DOWNLOADED }
    val done =
        asked.sumOf { download ->
            when (download.status) {
                ChapterDownloadStatus.DOWNLOADED -> 1.0

                ChapterDownloadStatus.DOWNLOADING -> download.progress.toDouble()

                ChapterDownloadStatus.NOT_DOWNLOADED,
                ChapterDownloadStatus.QUEUED,
                ChapterDownloadStatus.ERROR,
                -> 0.0
            }
        }

    return ChapterDownload(ChapterDownloadStatus.DOWNLOADING, (done / asked.size).toFloat())
}
