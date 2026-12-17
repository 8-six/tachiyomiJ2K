package eu.kanade.tachiyomi.core.track.sync

import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class ChapterTrackSyncTest {
    @Test
    fun `only the unbroken run from the oldest chapter follows the tracker`() {
        val chapters = chapters(1.0, 2.0, 3.0, 1.0, 2.0)

        val plan = ChapterTrackSync.plan(chapters, remoteLastRead = 10f)

        assertEquals(listOf("/c1", "/c2", "/c3"), plan.chaptersToMarkRead)
    }

    @Test
    fun `chapters past the tracker, already read or without a number stay as they are`() {
        val chapters = chapters(1.0, -1.0, 2.0, 3.0, readCount = 1)

        val plan = ChapterTrackSync.plan(chapters, remoteLastRead = 2f)

        assertEquals(listOf("/c3"), plan.chaptersToMarkRead)
        assertEquals(1f, plan.localLastRead)
    }

    @Test
    fun `the local progress is the last read chapter before the first unread one`() {
        assertEquals(
            2f,
            ChapterTrackSync.plan(chapters(1.0, 2.0, 3.0, readCount = 2), remoteLastRead = 0f).localLastRead,
        )
        assertEquals(0f, ChapterTrackSync.plan(chapters(1.0, 2.0), remoteLastRead = 0f).localLastRead)
    }

    @Test
    fun `the newest picked chapter is the highest number among them`() {
        val chapters = chapters(1.0, 2.5, -1.0)

        assertEquals(2.5f, ChapterTrackSync.newest(chapters, listOf("/c1", "/c2")))
        assertNull(ChapterTrackSync.newest(chapters, listOf("/c3", "/missing")))
    }

    // Sources list the newest chapter first, so the first number gets the highest source order.
    private fun chapters(
        vararg numbers: Double,
        readCount: Int = 0,
    ): List<Chapter> =
        numbers.mapIndexed { index, number ->
            Chapter(
                path = "/c${index + 1}",
                title = "Chapter $number",
                sourceOrder = (numbers.size - index).toLong(),
                position = ReadingPosition.Page(0),
                isRead = index < readCount,
                isBookmarked = false,
                chapterNumber = number,
            )
        }
}
