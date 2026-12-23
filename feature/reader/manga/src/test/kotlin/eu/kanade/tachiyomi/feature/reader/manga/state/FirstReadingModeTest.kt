package eu.kanade.tachiyomi.feature.reader.manga.state

import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class FirstReadingModeTest {
    private val untouched = chapter()

    @Test
    fun `a long strip series opens as a webtoon the first time`() {
        assertEquals(ReadingMode.WEBTOON.flagValue, open(genres = listOf("Action", "Manhwa")))
        assertEquals(ReadingMode.WEBTOON.flagValue, open(genres = listOf("Webtoons")))
        assertEquals(ReadingMode.WEBTOON.flagValue, open(sourceName = "Toonily"))
    }

    @Test
    fun `a western series turns left to right only under a right to left default`() {
        assertEquals(ReadingMode.LEFT_TO_RIGHT.flagValue, open(genres = listOf("Comic")))
        assertEquals(ReadingMode.LEFT_TO_RIGHT.flagValue, open(sourceName = "ReadComicOnline"))
        assertEquals(0, open(genres = listOf("Comic"), default = ReadingMode.VERTICAL))
        assertEquals(0, open(genres = listOf("Manga"), sourceName = "ReadComicOnline"))
    }

    @Test
    fun `a stored mode or a series already read is left alone`() {
        val genres = listOf("Manhwa")

        assertEquals(1, open(stored = 1, genres = genres))
        assertEquals(0, open(genres = genres, chapters = listOf(chapter(isRead = true))))
        assertEquals(0, open(genres = genres, chapters = listOf(chapter(page = 3))))
        // An import that never opened it is detected whatever was marked read.
        assertEquals(4, open(stored = -1, genres = genres, chapters = listOf(chapter(isRead = true))))
        assertEquals(0, open(stored = -1, genres = listOf("Drama")))
    }

    private fun open(
        stored: Int = 0,
        genres: List<String> = emptyList(),
        sourceName: String? = null,
        chapters: List<Chapter> = listOf(untouched),
        default: ReadingMode = ReadingMode.RIGHT_TO_LEFT,
    ): Int =
        openingViewerFlags(
            stored = stored,
            chapters = chapters,
            genres = genres,
            sourceName = sourceName,
            defaultMode = default.flagValue,
        )

    private fun chapter(
        isRead: Boolean = false,
        page: Long = 0,
    ): Chapter =
        Chapter(
            path = "/1",
            title = "1",
            sourceOrder = 0,
            position = ReadingPosition.Page(page),
            isRead = isRead,
            isBookmarked = false,
        )
}
