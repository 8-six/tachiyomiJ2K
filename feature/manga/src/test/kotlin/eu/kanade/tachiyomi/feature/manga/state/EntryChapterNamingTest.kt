package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkChapters
import eu.kanade.tachiyomi.core.domain.WorkKey
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class EntryChapterNamingTest {
    @Test
    fun `format 0 keeps the source names and 1 asks for number and title`() {
        assertEquals(setOf(ChapterNaming.SOURCE), naming(format = 0, "A", "B"))
        assertEquals(setOf(ChapterNaming.NUMBER_AND_TITLE), naming(format = 1, "A", ""))
    }

    @Test
    fun `format 2 falls back to the number when a title is missing`() {
        assertEquals(setOf(ChapterNaming.NUMBER_AND_TITLE), naming(format = 2, "A", "B"))
        assertEquals(setOf(ChapterNaming.NUMBER_ONLY), naming(format = 2, "A", ""))
    }

    @Test
    fun `a fully read work offers a reread only while auto reread is on`() {
        assertEquals(EntryReread.NONE, reread(autoReread = 0)?.reread ?: EntryReread.NONE)
        assertEquals(EntryReread.ASK, reread(autoReread = 1)?.reread)
        assertEquals(EntryReread.RESET, reread(autoReread = 2)?.reread)
        assertEquals("/2", reread(autoReread = 2)?.chapterPath)
    }

    @Test
    fun `a filter that hides the unread chapters does not offer a reread`() {
        val read =
            Chapter(
                path = "/1",
                title = "T",
                sourceOrder = 1L,
                position = ReadingPosition.Page(0),
                isRead = true,
                isBookmarked = false,
                chapterNumber = 1.0,
            )
        val unread = read.copy(path = "/2", sourceOrder = 2L, isRead = false, chapterNumber = 2.0)
        val work =
            Work(key = WorkKey(sourceId = 1L, path = "/w"), title = "W", kind = MediaKind.MANGA, isFavorite = true)
        val source = EntrySource(entry = WorkChapters(work = work, chapters = listOf(read, unread)), autoReread = 2)

        assertEquals("/2", buildChapterList(source = source, downloads = emptyMap()).readingTarget?.chapterPath)
    }

    private fun reread(autoReread: Int): EntryReadingTarget? {
        val work =
            Work(key = WorkKey(sourceId = 1L, path = "/w"), title = "W", kind = MediaKind.MANGA, isFavorite = true)
        val chapters =
            listOf(1, 2).map { index ->
                Chapter(
                    path = "/$index",
                    title = "T$index",
                    sourceOrder = index.toLong(),
                    position = ReadingPosition.Page(0),
                    isRead = true,
                    isBookmarked = false,
                    chapterNumber = index.toDouble(),
                )
            }

        val source = EntrySource(entry = WorkChapters(work = work, chapters = chapters), autoReread = autoReread)

        return buildChapterList(source = source, downloads = emptyMap()).readingTarget
    }

    private fun naming(
        format: Int,
        vararg titles: String,
    ): Set<ChapterNaming> {
        val work =
            Work(key = WorkKey(sourceId = 1L, path = "/w"), title = "W", kind = MediaKind.MANGA, isFavorite = true)
        val chapters =
            titles.mapIndexed { index, title ->
                Chapter(
                    path = "/$index",
                    title = title,
                    sourceOrder = index.toLong(),
                    position = ReadingPosition.Page(0),
                    isRead = false,
                    isBookmarked = false,
                    chapterNumber = index + 1.0,
                )
            }

        val source = EntrySource(entry = WorkChapters(work = work, chapters = chapters), nameFormat = format)

        return buildChapterList(source = source, downloads = emptyMap()).rows.map { row -> row.naming }.toSet()
    }
}
