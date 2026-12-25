package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.manga.state.EntryChapterDownload
import eu.kanade.tachiyomi.feature.manga.state.EntryChapterRow
import eu.kanade.tachiyomi.feature.manga.state.EntryDownloadStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class EntryChapterDownloadIconTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var status by mutableStateOf(EntryDownloadStatus.DOWNLOADING)

    @Test
    fun `a download that finishes shows a check for a moment, then the saved arrow`() {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                ChapterDownloadIcon(
                    chapter =
                        EntryChapterRow(
                            path = "/1",
                            title = "1",
                            isRead = false,
                            position = 0L,
                            download = EntryChapterDownload(status),
                        ),
                    onEvent = {},
                )
            }
        }

        composeRule.mainClock.autoAdvance = false

        composeRule.runOnUiThread { status = EntryDownloadStatus.DOWNLOADED }
        composeRule.mainClock.advanceTimeBy(FADED_IN)
        val finished = pixels()

        composeRule.mainClock.advanceTimeBy(LONG_AFTER)
        val saved = pixels()

        composeRule.mainClock.advanceTimeBy(LONG_AFTER)

        assertNotEquals(finished, saved)
        assertEquals(saved, pixels())
    }

    @Test
    fun `a chapter found on the disk was not just downloaded`() {
        val isFinished =
            isDownloadFinished(
                previous = EntryDownloadStatus.NOT_DOWNLOADED,
                status = EntryDownloadStatus.DOWNLOADED,
            )

        assertFalse(isFinished)
    }

    private fun pixels(): List<Int> {
        val map = composeRule.onRoot().captureToImage().toPixelMap()

        return (0 until map.width).flatMap { x -> (0 until map.height).map { y -> map[x, y].hashCode() } }
    }

    private companion object {
        const val FADED_IN = 500L
        const val LONG_AFTER = 2_000L
    }
}
