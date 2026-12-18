package eu.kanade.tachiyomi.core.data.merge

import eu.kanade.tachiyomi.domain.library.update.ChapterSyncResult
import eu.kanade.tachiyomi.domain.library.update.SourceChapter

/** A chapter list as written (a merged work's combined one) and what writing it changed. */
data class MergedRefresh(
    val chapters: List<SourceChapter>,
    val result: ChapterSyncResult,
)
