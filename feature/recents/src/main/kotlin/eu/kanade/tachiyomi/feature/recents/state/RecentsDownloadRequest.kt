package eu.kanade.tachiyomi.feature.recents.state

import eu.kanade.tachiyomi.domain.download.ChapterDownloadAction

data class RecentsDownloadRequest(
    val chapter: RecentsDownloadChapter,
    val action: ChapterDownloadAction,
)
