package eu.kanade.tachiyomi.data.shortcut

import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.domain.chapter.ChapterSortOrder
import eu.kanade.tachiyomi.domain.chapter.ScanlatorSettings
import eu.kanade.tachiyomi.domain.library.SmartMergeMode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class ShortcutChapterTest {
    private fun chapter(
        path: String,
        sourceOrder: Long,
        number: Double? = null,
        isRead: Boolean = false,
        scanlator: String? = null,
    ) = Chapter(
        path = path,
        title = path,
        sourceOrder = sourceOrder,
        position = ReadingPosition.Page(0),
        isRead = isRead,
        isBookmarked = false,
        scanlator = scanlator,
        chapterNumber = number,
    )

    private fun pick(
        chapters: List<Chapter>,
        sort: ChapterSortOrder = ChapterSortOrder.SOURCE,
        scanlators: ScanlatorSettings = ScanlatorSettings(),
        isSmartMergeGlobal: Boolean = false,
    ): Chapter? =
        shortcutChapter(
            chapters = chapters,
            sort = sort,
            scanlators = scanlators,
            isSmartMergeGlobal = isSmartMergeGlobal,
        )

    @Test
    fun `the first unread chapter in reading order opens, which sources list last`() {
        // Sources list the newest chapter first, so chapter 1 has the highest source order.
        val chapters =
            listOf(
                chapter(path = "/c3", sourceOrder = 0),
                chapter(path = "/c2", sourceOrder = 1),
                chapter(path = "/c1", sourceOrder = 2, isRead = true),
            )

        assertEquals("/c2", pick(chapters)?.path)
    }

    @Test
    fun `the work's sort decides the reading order`() {
        val chapters =
            listOf(
                chapter(path = "/late", sourceOrder = 0, number = 1.0),
                chapter(path = "/early", sourceOrder = 1, number = 2.0),
            )

        assertEquals("/early", pick(chapters, sort = ChapterSortOrder.SOURCE)?.path)
        assertEquals("/late", pick(chapters, sort = ChapterSortOrder.NUMBER)?.path)
    }

    @Test
    fun `hidden scanlators and blacklisted chapters are skipped`() {
        val chapters =
            listOf(
                chapter(path = "/c3", sourceOrder = 0, scanlator = "Kept"),
                chapter(path = "/c2", sourceOrder = 1, scanlator = "Hidden"),
                chapter(path = "/c1", sourceOrder = 2).copy(isBlacklisted = true),
            )

        assertEquals("/c3", pick(chapters, scanlators = ScanlatorSettings(hidden = setOf("Hidden")))?.path)
    }

    @Test
    fun `smart merge keeps one chapter per number before the pick`() {
        val chapters =
            listOf(
                chapter(path = "/b1", sourceOrder = 0, number = 1.0, scanlator = "B"),
                chapter(path = "/a1", sourceOrder = 1, number = 1.0, scanlator = "A"),
            )
        val priorA = ScanlatorSettings(priority = listOf("A", "B"), mergeMode = SmartMergeMode.ENABLED)

        assertEquals("/a1", pick(chapters, sort = ChapterSortOrder.NUMBER, scanlators = priorA)?.path)
    }

    @Test
    fun `a work with every chapter read has no chapter to open`() {
        val chapters = listOf(chapter(path = "/c1", sourceOrder = 0, isRead = true))

        assertNull(pick(chapters))
        assertNull(pick(emptyList()))
    }
}
