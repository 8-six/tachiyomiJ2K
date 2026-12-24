package eu.kanade.tachiyomi.feature.reader.shared

import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class MissingChaptersTest {
    private fun chapter(
        title: String,
        number: Double?,
    ): Chapter =
        Chapter(
            path = "/$title",
            title = title,
            sourceOrder = 0L,
            position = ReadingPosition.Page(0L),
            isRead = false,
            isBookmarked = false,
            chapterNumber = number,
        )

    @Test
    fun `whole chapter numbers between the two chapters are missing`() {
        assertEquals(
            2,
            missingChapterCount(
                higher = chapter(title = "Chapter 6", number = 6.0),
                lower = chapter(title = "Chapter 3", number = 3.0),
            ),
        )
        assertEquals(
            0,
            missingChapterCount(
                higher = chapter(title = "Chapter 4", number = 4.0),
                lower = chapter(title = "Chapter 3", number = 3.0),
            ),
        )
        assertEquals(
            0,
            missingChapterCount(
                higher = chapter(title = "Chapter 3.5", number = 3.5),
                lower = chapter(title = "Chapter 3", number = 3.0),
            ),
        )
        assertEquals(
            1,
            missingChapterCount(
                higher = chapter(title = "Chapter 5.5", number = 5.5),
                lower = chapter(title = "Chapter 3.2", number = 3.2),
            ),
        )
    }

    @Test
    fun `unrecognized numbers count nothing`() {
        assertEquals(
            0,
            missingChapterCount(
                higher = chapter(title = "Chapter 9", number = -1.0),
                lower = chapter(title = "Chapter 3", number = 3.0),
            ),
        )
        assertEquals(
            0,
            missingChapterCount(
                higher = chapter(title = "Extra", number = 9.0),
                lower = chapter(title = "Chapter 3", number = 3.0),
            ),
        )
        assertEquals(
            0,
            missingChapterCount(
                higher = chapter(title = "Chapter 9", number = null),
                lower = chapter(title = "Chapter 3", number = 3.0),
            ),
        )
    }

    @Test
    fun `merged chapters cover the numbers they name`() {
        assertEquals(
            0,
            missingChapterCount(
                higher = chapter(title = "#009 Fight", number = 9.0),
                lower = chapter(title = "#005-#008 Recap", number = 5.0),
            ),
        )
        assertEquals(
            2,
            missingChapterCount(
                higher = chapter(title = "#005 Next", number = 5.0),
                lower = chapter(title = "#001,#003 Start", number = 1.0),
            ),
        )
    }

    @Test
    fun `a date after the chapter number does not fill the memory`() {
        assertEquals(
            0,
            missingChapterCount(
                higher = chapter(title = "#13 - 20241225", number = 13.0),
                lower = chapter(title = "#12 - 20241218", number = 12.0),
            ),
        )
    }
}
