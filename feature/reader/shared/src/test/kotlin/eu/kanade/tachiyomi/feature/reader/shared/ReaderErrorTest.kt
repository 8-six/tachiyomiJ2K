package eu.kanade.tachiyomi.feature.reader.shared

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.domain.session.SessionFailure
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ReaderErrorTest {
    @Test
    fun `missing chapters and incompatible positions report different errors`() {
        val missing = SessionFailure.ChapterNotFound(chapterPath = "/chapter")
        val mismatch =
            SessionFailure.PositionFormatMismatch(
                chapterPath = "/chapter",
                expected = MediaKind.MANGA,
                actual = MediaKind.NOVEL,
            )

        assertEquals(ReaderError.CHAPTER_MISSING, missing.toReaderError())
        assertEquals(ReaderError.SESSION_FAILED, mismatch.toReaderError())
    }

    @Test
    fun `chapter content failures map to distinct reader errors`() {
        val expected =
            mapOf(
                ChapterContentFailure.SOURCE_MISSING to ReaderError.SOURCE_MISSING,
                ChapterContentFailure.UNSUPPORTED_SOURCE to ReaderError.UNSUPPORTED_SOURCE,
                ChapterContentFailure.FILE_NOT_FOUND to ReaderError.CONTENT_FILE_MISSING,
                ChapterContentFailure.PAGE_MISSING to ReaderError.CONTENT_PAGE_MISSING,
                ChapterContentFailure.UNREADABLE to ReaderError.CONTENT_UNREADABLE,
                ChapterContentFailure.EMPTY to ReaderError.CONTENT_EMPTY,
                ChapterContentFailure.NETWORK to ReaderError.CONTENT_NETWORK,
                ChapterContentFailure.TOO_LARGE to ReaderError.CONTENT_TOO_LARGE,
            )

        for ((failure, error) in expected) {
            assertEquals(error, failure.toReaderError())
        }
    }
}
