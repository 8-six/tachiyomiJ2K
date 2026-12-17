package eu.kanade.tachiyomi.feature.recents.state

import eu.kanade.tachiyomi.core.domain.WorkKey

data class RecentsDownloadChapter(
    val work: WorkKey,
    val chapterPath: String,
)
