package eu.kanade.tachiyomi.feature.recents.state

data class RecentsDownloadRequest(
    val chapter: RecentsDownloadChapter,
    val action: RecentsDownloadAction,
)
