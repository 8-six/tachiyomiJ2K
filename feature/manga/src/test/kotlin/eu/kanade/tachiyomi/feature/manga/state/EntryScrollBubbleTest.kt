package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkChapters
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.chapter.ChapterFlags
import eu.kanade.tachiyomi.domain.chapter.ChapterListSettings
import eu.kanade.tachiyomi.domain.chapter.ChapterSortOrder
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class EntryScrollBubbleTest {
    private val work =
        Work(
            key = WorkKey(sourceId = 1L, path = "/w"),
            title = "Blue Period",
            kind = MediaKind.MANGA,
            isFavorite = true,
        )

    @Test
    fun `a gap records the first and last chapter number it skips`() {
        val rows = rows(5.0, 4.0, 1.0, isShown = true)

        assertEquals(ChapterRange(start = 2, end = 3), rows[2].missingBeforeRange)
        assertEquals("2-3", rows[2].missingBeforeRange?.label())
        assertEquals(EntryScrollBubble.Missing("2-3"), rows[2].missingBeforeRange?.let(::missingBubble))
    }

    @Test
    fun `the leading gap ranges from 1 to the oldest chapter before it`() {
        val descending = rows(5.0, 3.0, isShown = true)
        val ascending = rows(3.0, 5.0, isShown = true, isDescending = false)

        assertEquals(ChapterRange(start = 1, end = 2), descending.last().missingAfterRange)
        assertEquals(ChapterRange(start = 1, end = 2), ascending.first().missingBeforeRange)
    }

    @Test
    fun `a single missing chapter has no range dash`() {
        assertEquals("4", ChapterRange(start = 4, end = 4).label())
    }

    @Test
    fun `two volumes win over seasons and chapters without a group keep their name`() {
        val chapters =
            listOf(
                row(path = "/1", title = "Vol. 1 Season 1", number = "1"),
                row(path = "/2", title = "Vol. 2 Season 2", number = "2"),
                row(path = "/3", title = "Side story", number = "3"),
            )
        val mode = scrollMode(chapters)

        assertEquals(EntryScrollMode.VOLUME, mode)
        assertEquals(EntryScrollBubble.Volume(1), chapterBubble(chapters[0], mode))
        assertEquals(EntryScrollBubble.Chapter(number = "3", title = "Side story"), chapterBubble(chapters[2], mode))
    }

    @Test
    fun `two season names switch the bubble to seasons`() {
        val chapters =
            listOf(
                row(path = "/1", title = "Season 1 Chapter 1", number = "1"),
                row(path = "/2", title = "Season 2 Chapter 2", number = "2"),
            )
        val mode = scrollMode(chapters)

        assertEquals(EntryScrollMode.SEASON, mode)
        assertEquals(EntryScrollBubble.Season(2), chapterBubble(chapters[1], mode))
    }

    @Test
    fun `more than twenty chapters switch the bubble to tens ranges`() {
        val chapters = (1..21).map { number -> row(path = "/$number", title = "Chapter $number", number = "$number") }
        val mode = scrollMode(chapters)

        assertEquals(EntryScrollMode.TENS_OF_CHAPTERS, mode)
        assertEquals(EntryScrollBubble.Tens("0-9"), chapterBubble(chapters[4], mode))
        val chapter42 = row(path = "/42", title = "Chapter 42", number = "42")

        assertEquals(EntryScrollBubble.Tens("40-49"), chapterBubble(chapter42, mode))
    }

    @Test
    fun `a chapter without a number shows its title and a missing gap is an extra bubble item`() {
        val chapters =
            listOf(
                row(path = "/3", title = "Chapter 3", number = "3"),
                row(path = "/2", title = "Extra", number = null).copy(missingBefore = 1),
            ).mapIndexed { index, row ->
                if (index == 1) row.copy(missingBeforeRange = ChapterRange(start = 2, end = 2)) else row
            }

        val mode = scrollMode(chapters)
        val bubbles = scrollBubbles(chapters = chapters, mode = mode, leadingItems = 1)

        assertEquals(
            listOf(
                EntryScrollBubble.Top,
                EntryScrollBubble.Chapter(number = "3", title = "Chapter 3"),
                EntryScrollBubble.Missing("2"),
                EntryScrollBubble.Chapter(number = null, title = "Extra"),
                EntryScrollBubble.Top,
            ),
            bubbles,
        )
    }

    @Test
    fun `the scroll fraction maps both ways across the list`() {
        assertEquals(0, scrollIndexForFraction(fraction = 0f, itemCount = 11))
        assertEquals(10, scrollIndexForFraction(fraction = 1f, itemCount = 11))
        assertEquals(5, scrollIndexForFraction(fraction = 0.5f, itemCount = 11))
        assertEquals(0.5f, scrollFraction(index = 5, offsetFraction = 0f, itemCount = 11))
        assertEquals(0.55f, scrollFraction(index = 5, offsetFraction = 0.5f, itemCount = 11))
    }

    private fun rows(
        vararg numbers: Double,
        isShown: Boolean,
        isDescending: Boolean = true,
    ): List<EntryChapterRow> {
        val chapters =
            numbers.mapIndexed { index, number ->
                Chapter(
                    path = "/$index",
                    title = "Chapter $number",
                    sourceOrder = index.toLong(),
                    position = ReadingPosition.Page(0),
                    isRead = false,
                    isBookmarked = false,
                    chapterNumber = number,
                )
            }

        val flags =
            ChapterFlags.withSort(
                flags = 0,
                sort = ChapterSortOrder.NUMBER,
                isDescending = isDescending,
                defaults = ChapterListSettings(),
            )
        val source =
            EntrySource(
                entry = WorkChapters(work = work, chapters = chapters),
                chapterFlags = flags,
                isMissingShown = isShown,
            )

        return buildChapterList(source = source, downloads = emptyMap()).rows
    }

    private fun row(
        path: String,
        title: String,
        number: String?,
    ): EntryChapterRow =
        EntryChapterRow(
            path = path,
            title = title,
            isRead = false,
            position = 0,
            number = number,
        )

    @Test
    fun `the last ten of a hundred chapters is not named past them`() {
        assertEquals("90-99", tensRange(95.0))
        assertEquals("0-9", tensRange(null))
    }
}
