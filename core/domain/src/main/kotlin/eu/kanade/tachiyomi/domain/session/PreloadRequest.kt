package eu.kanade.tachiyomi.domain.session

import eu.kanade.tachiyomi.core.domain.Chapter

data class PreloadRequest(
    val nextChapter: Chapter?,
    val currentPositionIndex: Long,
    val currentContentLength: Int?,
    val nextChapterState: ChapterLoadState,
    val isNextChapterDownloaded: Boolean,
    val isOnline: Boolean,
    val isTransitionVisible: Boolean = false,
)
