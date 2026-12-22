package eu.kanade.tachiyomi.ui.reader.novel

import eu.kanade.tachiyomi.data.database.models.Chapter
import eu.kanade.tachiyomi.novel.document.NovelChapterDocument
import eu.kanade.tachiyomi.novel.document.NovelLocation

// 8SIX -->

/**
 * Reading progress of a novel chapter. The position is a character offset in `last_page_read`; `pages_left`
 * holds the percent left (1..100) so lists can show "n% read" without the chapter text.
 */
object NovelProgress {
    internal data class Snapshot(
        val storedOffset: Int,
        val percentLeft: Int,
        val read: Boolean,
        val location: NovelLocation? = null,
    ) {
        companion object {
            fun of(chapter: Chapter) = Snapshot(chapter.last_page_read, chapter.pages_left, chapter.read)
        }
    }

    internal fun snapshot(
        previous: Snapshot,
        document: NovelChapterDocument,
        offset: Int,
        finished: Boolean,
    ): Snapshot {
        if (previous.read) return previous
        val location = document.location(if (finished) document.length else offset)
        if (!finished && location.offset == 0 && previous.storedOffset == 0 && previous.location == null) return previous
        return Snapshot(
            document.offsets.toLegacy(location.offset),
            percentLeft(location.offset, document.length),
            finished,
            location,
        )
    }

    internal fun completes(
        visibleEnd: Boolean,
        short: Boolean,
        advanced: Boolean,
        leaving: Boolean,
        sought: Boolean,
    ): Boolean = visibleEnd && !sought && if (short) leaving else advanced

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
