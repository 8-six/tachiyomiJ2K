package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkChapters
import eu.kanade.tachiyomi.core.domain.WorkKey
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.util.Locale
import java.util.TimeZone

class EntryChapterDatesTest {
    private val work =
        Work(
            key = WorkKey(sourceId = 1L, path = "/w"),
            title = "Blue Period",
            kind = MediaKind.MANGA,
            isFavorite = true,
        )

    @Test
    fun `the date follows the pattern of the date format preference`() {
        val default = Locale.getDefault()
        val zone = TimeZone.getDefault()

        try {
            Locale.setDefault(Locale.US)
            TimeZone.setDefault(TimeZone.getTimeZone("UTC"))

            assertEquals("2026-12-18", rows(pattern = "yyyy-MM-dd", dateUpload = DAY).single().uploadDate)
        } finally {
            Locale.setDefault(default)
            TimeZone.setDefault(zone)
        }
    }

    @Test
    fun `a chapter without an upload date has no date`() {
        assertNull(rows(pattern = "yyyy-MM-dd", dateUpload = 0L).single().uploadDate)
    }

    @Test
    fun `a pattern that cannot be read falls back to the system date`() {
        assertEquals(rows(pattern = "", dateUpload = DAY), rows(pattern = "bad {", dateUpload = DAY))
    }

    private fun rows(
        pattern: String,
        dateUpload: Long,
    ): List<EntryChapterRow> {
        val chapter =
            Chapter(
                path = "/1",
                title = "Chapter 1",
                sourceOrder = 0L,
                position = ReadingPosition.Page(0),
                isRead = false,
                isBookmarked = false,
                chapterNumber = 1.0,
                dateUpload = dateUpload,
            )
        val source = EntrySource(entry = WorkChapters(work = work, chapters = listOf(chapter)), dateFormat = pattern)

        return buildChapterList(source = source, downloads = emptyMap()).rows
    }

    private companion object {
        // 2026-12-18T12:00:00Z
        const val DAY = 1_797_595_200_000L
    }
}
