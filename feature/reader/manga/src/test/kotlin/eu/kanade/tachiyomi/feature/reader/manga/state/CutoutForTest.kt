package eu.kanade.tachiyomi.feature.reader.manga.state

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class CutoutForTest {
    private val settings =
        MangaReaderSettings(
            cutoutBehavior = CutoutBehavior.PAD,
            landscapeCutoutBehavior = CutoutBehavior.IGNORE,
        )

    @Test
    fun `portrait uses the pager cutout behavior`() {
        assertEquals(CutoutBehavior.PAD, settings.cutoutFor(isLandscape = false))
    }

    @Test
    fun `landscape uses its own cutout behavior`() {
        assertEquals(CutoutBehavior.IGNORE, settings.cutoutFor(isLandscape = true))
    }
}
