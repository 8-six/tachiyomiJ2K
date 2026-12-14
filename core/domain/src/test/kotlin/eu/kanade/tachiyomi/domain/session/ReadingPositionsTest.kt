package eu.kanade.tachiyomi.domain.session

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource

class ReadingPositionsTest {
    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `saved position resumes at the saved page or offset`(kind: MediaKind) {
        val chapter = sessionChapter(path = "/c", kind = kind, positionIndex = 5L)

        val result = resumePosition(chapter = chapter, kind = kind, contentLength = 10)

        assertEquals(ResumePositionResult.Ready(position = positionFor(kind = kind, index = 5L)), result)
    }

    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `a read chapter resumes at the start`(kind: MediaKind) {
        val chapter = sessionChapter(path = "/c", kind = kind, positionIndex = 5L, isRead = true)

        val result = resumePosition(chapter = chapter, kind = kind, contentLength = 10)

        assertEquals(ResumePositionResult.Ready(position = zeroPosition(kind = kind)), result)
    }

    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `negative saved index is clamped to the start`(kind: MediaKind) {
        val chapter = sessionChapter(path = "/c", kind = kind, positionIndex = -3L)

        val result = resumePosition(chapter = chapter, kind = kind)

        assertEquals(ResumePositionResult.Ready(position = zeroPosition(kind = kind)), result)
    }

    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `saved position is clamped to the content length`(kind: MediaKind) {
        val length =
            when (kind) {
                MediaKind.MANGA -> 4
                MediaKind.NOVEL -> 20
            }

        val savedIndex =
            when (kind) {
                MediaKind.MANGA -> 10L
                MediaKind.NOVEL -> 100L
            }

        val expectedIndex =
            when (kind) {
                MediaKind.MANGA -> 3L
                MediaKind.NOVEL -> 20L
            }

        val chapter = sessionChapter(path = "/c", kind = kind, positionIndex = savedIndex)

        val result = resumePosition(chapter = chapter, kind = kind, contentLength = length)

        assertEquals(ResumePositionResult.Ready(position = positionFor(kind = kind, index = expectedIndex)), result)
    }

    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `zero content length clamps to zero`(kind: MediaKind) {
        val chapter = sessionChapter(path = "/c", kind = kind, positionIndex = 5L)

        val result = resumePosition(chapter = chapter, kind = kind, contentLength = 0)

        assertEquals(ResumePositionResult.Ready(position = zeroPosition(kind = kind)), result)
    }

    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `unknown content length keeps the saved index`(kind: MediaKind) {
        val chapter = sessionChapter(path = "/c", kind = kind, positionIndex = 7L)

        val result = resumePosition(chapter = chapter, kind = kind, contentLength = null)

        assertEquals(ResumePositionResult.Ready(position = positionFor(kind = kind, index = 7L)), result)
    }

    @ParameterizedTest
    @EnumSource(MediaKind::class)
    fun `position from the other format fails as a value`(kind: MediaKind) {
        val actual = oppositeKind(kind = kind)
        val chapter = sessionChapter(path = "/c", kind = actual, positionIndex = 3L)

        val result = resumePosition(chapter = chapter, kind = kind, contentLength = 10)

        assertEquals(
            ResumePositionResult.Failed(
                SessionFailure.PositionFormatMismatch(
                    chapterPath = "/c",
                    expected = kind,
                    actual = actual,
                ),
            ),
            result,
        )
    }

    @Test
    fun `novel offset is a UTF-16 code unit offset`() {
        val text = "A\uD83D\uDE00B"
        val afterSurrogatePair = sessionChapter(path = "/n", kind = MediaKind.NOVEL, positionIndex = 3L)
        val pastEnd = sessionChapter(path = "/n", kind = MediaKind.NOVEL, positionIndex = 99L)

        assertEquals(4, text.length)
        assertEquals(
            ResumePositionResult.Ready(position = positionFor(kind = MediaKind.NOVEL, index = 3L)),
            resumePosition(chapter = afterSurrogatePair, kind = MediaKind.NOVEL, contentLength = text.length),
        )
        assertEquals(
            ResumePositionResult.Ready(position = positionFor(kind = MediaKind.NOVEL, index = 4L)),
            resumePosition(chapter = pastEnd, kind = MediaKind.NOVEL, contentLength = text.length),
        )
    }

    @Test
    fun `negative content length is rejected`() {
        val chapter = sessionChapter(path = "/c", kind = MediaKind.MANGA)

        val error =
            assertThrows(IllegalArgumentException::class.java) {
                resumePosition(chapter = chapter, kind = MediaKind.MANGA, contentLength = -1)
            }

        assertTrue(error.message.orEmpty().contains("-1"))
    }

    @Test
    fun `zero position matches its format`() {
        assertInstanceOf(
            ReadingPosition.Page::class.java,
            zeroPosition(kind = MediaKind.MANGA),
        )
        assertInstanceOf(
            ReadingPosition.Text::class.java,
            zeroPosition(kind = MediaKind.NOVEL),
        )
        assertEquals(MediaKind.MANGA, mediaKindOf(position = zeroPosition(kind = MediaKind.MANGA)))
        assertEquals(MediaKind.NOVEL, mediaKindOf(position = zeroPosition(kind = MediaKind.NOVEL)))
    }
}
