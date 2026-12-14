package eu.kanade.tachiyomi.extension.novel

import eu.kanade.tachiyomi.source.model.SChapter

/** A source whose chapters are HTML text. [eu.kanade.tachiyomi.source.Source.getPageList] has no way to return it. */
interface NovelTextSource {
    suspend fun getChapterText(chapter: SChapter): String
}
