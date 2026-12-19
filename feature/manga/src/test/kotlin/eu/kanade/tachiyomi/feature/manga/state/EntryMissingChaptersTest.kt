package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkChapters
import eu.kanade.tachiyomi.core.domain.WorkKey
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class EntryMissingChaptersTest {
    private val work =
        Work(
            key = WorkKey(sourceId = 1L, path = "/w"),
            title = "Blue Period",
            kind = MediaKind.MANGA,
            isFavorite = true,
        )

    @Test
    fun `a gap in the numbers counts the whole chapters between two neighbors`() {
        val rows = rows(isShown = true, 5.0, 4.0, 1.0)

        assertEquals(listOf(0, 0, 2), rows.map { row -> row.missingBefore })
    }

    @Test
    fun `half chapters and side chapters leave no gap`() {
        val rows = rows(isShown = true, 3.0, 2.5, 2.0, -1.0, 1.0)

        assertEquals(listOf(0, 0, 0, 0, 0), rows.map { row -> row.missingBefore })
    }

    @Test
    fun `nothing is marked while the setting is off`() {
        val rows = rows(isShown = false, 5.0, 1.0)

        assertEquals(listOf(0, 0), rows.map { row -> row.missingBefore })
    }

    private fun rows(
        isShown: Boolean,
        vararg numbers: Double,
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

        val source = EntrySource(entry = WorkChapters(work = work, chapters = chapters), isMissingShown = isShown)

        return buildChapterList(source = source, downloads = emptyMap()).rows
    }
}
