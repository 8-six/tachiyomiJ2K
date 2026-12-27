package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.domain.download.ChapterDownload
import eu.kanade.tachiyomi.domain.download.ChapterDownloadAction
import eu.kanade.tachiyomi.domain.download.ChapterDownloadStatus

/** The actions J2K's chapter menu offers for this state. */
internal val ChapterDownload.actions: List<ChapterDownloadAction>
    get() =
        when (status) {
            ChapterDownloadStatus.NOT_DOWNLOADED -> listOf(ChapterDownloadAction.DOWNLOAD)
            ChapterDownloadStatus.ERROR -> listOf(ChapterDownloadAction.RETRY, ChapterDownloadAction.CANCEL)
            ChapterDownloadStatus.QUEUED -> listOf(ChapterDownloadAction.START_NOW, ChapterDownloadAction.CANCEL)
            ChapterDownloadStatus.DOWNLOADING -> listOf(ChapterDownloadAction.CANCEL)
            ChapterDownloadStatus.DOWNLOADED -> listOf(ChapterDownloadAction.DELETE)
        }
