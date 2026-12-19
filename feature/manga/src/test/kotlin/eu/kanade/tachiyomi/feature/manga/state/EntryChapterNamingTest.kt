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
