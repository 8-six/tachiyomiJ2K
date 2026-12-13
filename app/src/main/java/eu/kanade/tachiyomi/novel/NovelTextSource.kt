package eu.kanade.tachiyomi.novel

import eu.kanade.tachiyomi.source.model.SChapter

// 8SIX -->

/** A source whose chapters are text: the novel reader asks it for each chapter's HTML. */
interface NovelTextSource {
    suspend fun getChapterText(chapter: SChapter): String
}

/** Ids of the installed novel sources, so new entries from them are created as novels. */
object NovelSourceRegistry {
    @Volatile
    var sourceIds: Set<Long> = emptySet()

    fun isNovelSource(sourceId: Long) = sourceId in sourceIds
}
// 8SIX <--
