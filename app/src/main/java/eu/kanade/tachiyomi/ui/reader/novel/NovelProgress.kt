package eu.kanade.tachiyomi.ui.reader.novel

import eu.kanade.tachiyomi.data.database.models.Chapter

// 8SIX -->

/**
 * Reading progress of a novel chapter. The position is a character offset in `last_page_read`; `pages_left`
 * holds the percent left (1..100) so lists can show "n% read" without the chapter text.
 */
object NovelProgress {
    fun percentLeft(
        offset: Int,
        length: Int,
    ): Int {
        if (length <= 0) return 100
        val read = (offset.coerceIn(0, length).toLong() * 100 / length).toInt()
        return (100 - read).coerceIn(1, 100)
    }

    /** Percent read of a started, unread chapter, or null when it has no progress. */
    fun percentRead(chapter: Chapter): Int? {
        if (chapter.read || chapter.last_page_read <= 0) return null
        return if (chapter.pages_left in 1..100) 100 - chapter.pages_left else 0
    }
}
// 8SIX <--
