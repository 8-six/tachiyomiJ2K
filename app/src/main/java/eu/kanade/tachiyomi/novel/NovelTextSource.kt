package eu.kanade.tachiyomi.novel

import eu.kanade.tachiyomi.source.model.SChapter

// 8SIX -->

/** The existing raw HTML contract for text consumers. The reader loads validated documents through its internal sources. */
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
