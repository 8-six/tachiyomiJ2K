package eu.kanade.tachiyomi.domain.session

import eu.kanade.tachiyomi.core.domain.MediaKind
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource

class ReadingSessionTest {
    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `opening a session reads from the highest source order down with path as the tie breaker`(kind: MediaKind) {
        // The source lists the newest chapter first with source order 0.
        val third = sessionChapter(path = "/c", kind = kind, sourceOrder = 0L)
        val second = sessionChapter(path = "/b", kind = kind, sourceOrder = 1L)
        val first = sessionChapter(path = "/a", kind = kind, sourceOrder = 1L)

        val result =
            openReadingSession(
                kind = kind,
                chapters = listOf(third, second, first),
                currentChapterPath = "/b",
                isReadSkipped = false,
            )

        val expected =
            ReadingSession(
                kind = kind,
                orderedChapters = listOf(first, second, third),
                currentChapterPath = "/b",
                isReadSkipped = false,
            )

        assertEquals(ReadingSessionResult.Ready(session = expected), result)
    }

    @Test
    fun `opening fails when the selected chapter is missing`() {
        val chapters = listOf(sessionChapter(path = "/a", kind = MediaKind.MANGA))

        val result =
            openReadingSession(
                kind = MediaKind.MANGA,
                chapters = chapters,
                currentChapterPath = "/missing",
            )

        assertEquals(
            ReadingSessionResult.Failed(SessionFailure.ChapterNotFound(chapterPath = "/missing")),
            result,
        )
    }

    @Test
    fun `opening an empty chapter list fails when the selected chapter is missing`() {
        val result =
            openReadingSession(
                kind = MediaKind.NOVEL,
                chapters = emptyList(),
                currentChapterPath = "/a",
            )

        assertEquals(
            ReadingSessionResult.Failed(SessionFailure.ChapterNotFound(chapterPath = "/a")),
            result,
        )
    }

    @Test
    fun `opening fails on duplicate chapter paths`() {
        val first = sessionChapter(path = "/a", kind = MediaKind.MANGA)
        val duplicate = sessionChapter(path = "/a", kind = MediaKind.MANGA, sourceOrder = 1L)

        val result =
            openReadingSession(
                kind = MediaKind.MANGA,
                chapters = listOf(first, duplicate),
                currentChapterPath = "/a",
            )

        assertEquals(
            ReadingSessionResult.Failed(SessionFailure.DuplicateChapter(chapterPath = "/a")),
            result,
        )
    }

    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `opening fails when a chapter uses the other format position`(kind: MediaKind) {
        val otherKind = oppositeKind(kind = kind)
        val valid = sessionChapter(path = "/a", kind = kind)
        val invalid = sessionChapter(path = "/b", kind = otherKind)

        val result =
            openReadingSession(
                kind = kind,
                chapters = listOf(valid, invalid),
                currentChapterPath = "/a",
            )

        assertEquals(
            ReadingSessionResult.Failed(
                SessionFailure.PositionFormatMismatch(
                    chapterPath = "/b",
                    expected = kind,
                    actual = otherKind,
                ),
            ),
            result,
        )
    }

    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `previous and next follow ordered boundaries`(kind: MediaKind) {
        val first = sessionChapter(path = "/a", kind = kind, sourceOrder = 3L)
        val second = sessionChapter(path = "/b", kind = kind, sourceOrder = 2L)
        val third = sessionChapter(path = "/c", kind = kind, sourceOrder = 1L)
        val session =
            opened(
                openReadingSession(
                    kind = kind,
                    chapters = listOf(third, first, second),
                    currentChapterPath = "/b",
                ),
            )

        val firstSession = opened(result = session.movedTo(chapterPath = "/a"))
        val lastSession = opened(result = session.movedTo(chapterPath = "/c"))

        assertEquals(first, session.previousChapter)
        assertEquals(third, session.nextChapter)
        assertNull(firstSession.previousChapter)
        assertNull(lastSession.nextChapter)
    }

    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `moving next and previous updates the current chapter`(kind: MediaKind) {
        val first = sessionChapter(path = "/a", kind = kind, sourceOrder = 2L)
        val second = sessionChapter(path = "/b", kind = kind, sourceOrder = 1L)
        val session =
            opened(
                openReadingSession(
                    kind = kind,
                    chapters = listOf(first, second),
                    currentChapterPath = "/a",
                ),
            )

        val next = opened(result = session.movedToNext())
        val back = opened(result = next.movedToPrevious())

        assertEquals("/b", next.currentChapterPath)
        assertEquals("/a", back.currentChapterPath)
        assertEquals(
            ReadingSessionResult.Failed(SessionFailure.NoNextChapter(chapterPath = "/b")),
            next.movedToNext(),
        )
        assertEquals(
            ReadingSessionResult.Failed(SessionFailure.NoPreviousChapter(chapterPath = "/a")),
            session.movedToPrevious(),
        )
    }

    @Test
    fun `moving to an unknown chapter fails with chapter not found`() {
        val session =
            opened(
                openReadingSession(
                    kind = MediaKind.NOVEL,
                    chapters = listOf(sessionChapter(path = "/a", kind = MediaKind.NOVEL)),
                    currentChapterPath = "/a",
                ),
            )

        assertEquals(
            ReadingSessionResult.Failed(SessionFailure.ChapterNotFound(chapterPath = "/missing")),
            session.movedTo(chapterPath = "/missing"),
        )
        assertEquals("/a", opened(result = session.movedTo(chapterPath = "/a")).currentChapterPath)
    }

    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `skipping read chapters jumps over read entries`(kind: MediaKind) {
        val first = sessionChapter(path = "/1", kind = kind, sourceOrder = 5L)
        val second = sessionChapter(path = "/2", kind = kind, sourceOrder = 4L, isRead = true)
        val third = sessionChapter(path = "/3", kind = kind, sourceOrder = 3L)
        val fourth = sessionChapter(path = "/4", kind = kind, sourceOrder = 2L, isRead = true)
        val fifth = sessionChapter(path = "/5", kind = kind, sourceOrder = 1L)
        val session =
            opened(
                openReadingSession(
                    kind = kind,
                    chapters = listOf(first, second, third, fourth, fifth),
                    currentChapterPath = "/1",
                    isReadSkipped = true,
                ),
            )

        assertEquals(listOf(first, third, fifth), session.visibleChapters)
        assertEquals(third, session.nextChapter)
        assertEquals(null, session.previousChapter)
        val moved = opened(result = session.movedToNext())

        assertEquals("/3", moved.currentChapterPath)
        assertEquals(fifth, moved.nextChapter)
    }

    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `read skipping keeps the current read chapter visible`(kind: MediaKind) {
        val current = sessionChapter(path = "/1", kind = kind, sourceOrder = 3L, isRead = true)
        val hidden = sessionChapter(path = "/2", kind = kind, sourceOrder = 2L, isRead = true)
        val next = sessionChapter(path = "/3", kind = kind, sourceOrder = 1L)
        val session =
            opened(
                openReadingSession(
                    kind = kind,
                    chapters = listOf(current, hidden, next),
                    currentChapterPath = "/1",
                    isReadSkipped = true,
                ),
            )

        assertEquals(listOf(current, next), session.visibleChapters)
        assertEquals(next, session.nextChapter)
    }

    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `toggling read skipping restores read chapters`(kind: MediaKind) {
        val first = sessionChapter(path = "/1", kind = kind, sourceOrder = 3L)
        val second = sessionChapter(path = "/2", kind = kind, sourceOrder = 2L, isRead = true)
        val third = sessionChapter(path = "/3", kind = kind, sourceOrder = 1L)
        val skipping =
            opened(
                openReadingSession(
                    kind = kind,
                    chapters = listOf(first, second, third),
                    currentChapterPath = "/1",
                    isReadSkipped = true,
                ),
            )

        val showing = skipping.withReadSkipped(isReadSkipped = false)

        assertEquals(third, skipping.nextChapter)
        assertEquals(second, showing.nextChapter)
    }

    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `returning to a chapter retains the saved position`(kind: MediaKind) {
        val first = sessionChapter(path = "/1", kind = kind, sourceOrder = 2L)
        val second = sessionChapter(path = "/2", kind = kind, sourceOrder = 1L)
        val session =
            opened(openReadingSession(kind = kind, chapters = listOf(first, second), currentChapterPath = first.path))
        val progress = progressSnapshot(chapterPath = first.path, kind = kind, index = 5L)
        val next = opened(session.withSavedProgress(progress).movedToNext())
        val returned = opened(next.movedToPrevious())

        assertEquals(progress.position, returned.currentChapter.position)
        assertEquals(false, returned.currentChapter.isRead)
    }

    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `skipping duplicates jumps over another release of the current chapter number`(kind: MediaKind) {
        val current = sessionChapter(path = "/a", kind = kind, sourceOrder = 3L).copy(chapterNumber = 5.0)
        val duplicate = sessionChapter(path = "/b", kind = kind, sourceOrder = 2L).copy(chapterNumber = 5.0)
        val next = sessionChapter(path = "/c", kind = kind, sourceOrder = 1L).copy(chapterNumber = 6.0)
        val session =
            opened(
                openReadingSession(
                    kind = kind,
                    chapters = listOf(current, duplicate, next),
                    currentChapterPath = "/a",
                    isDuplicateSkipped = true,
                ),
            )

        assertEquals(listOf(current, next), session.visibleChapters)
        assertEquals(next, session.nextChapter)
    }

    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `duplicates stay when the setting is off or the chapter has no number`(kind: MediaKind) {
        val current = sessionChapter(path = "/a", kind = kind, sourceOrder = 2L).copy(chapterNumber = -1.0)
        val other = sessionChapter(path = "/b", kind = kind, sourceOrder = 1L).copy(chapterNumber = -1.0)
        val chapters = listOf(current, other)
        val skipping =
            opened(
                openReadingSession(
                    kind = kind,
                    chapters = chapters,
                    currentChapterPath = "/a",
                    isDuplicateSkipped = true,
                ),
            )
        val off = opened(openReadingSession(kind = kind, chapters = chapters, currentChapterPath = "/a"))

        assertEquals(listOf(current, other), skipping.visibleChapters)
        assertEquals(listOf(current, other), off.visibleChapters)
    }

    private fun opened(result: ReadingSessionResult): ReadingSession = (result as ReadingSessionResult.Ready).session
}
