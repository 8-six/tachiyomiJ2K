package eu.kanade.tachiyomi.feature.recents.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.preferences.ShowRecentsDls
import eu.kanade.tachiyomi.domain.download.ChapterDownload
import eu.kanade.tachiyomi.domain.download.ChapterDownloadStatus

/** The download buttons of one work's rows, keyed by chapter path. */
@Immutable
data class RecentsWorkDownloads(
    val mode: ShowRecentsDls = ShowRecentsDls.None,
    val chapters: Map<String, ChapterDownload> = emptyMap(),
)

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
