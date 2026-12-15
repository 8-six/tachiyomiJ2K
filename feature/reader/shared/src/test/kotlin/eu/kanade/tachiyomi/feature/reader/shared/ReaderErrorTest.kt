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
}
