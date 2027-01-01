package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.domain.download.ChapterDownload
import eu.kanade.tachiyomi.domain.download.ChapterDownloadStatus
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
class ChapterDownloadButtonTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var status by mutableStateOf(ChapterDownloadStatus.DOWNLOADING)
    private var progress by mutableFloatStateOf(0f)

    @Test
    fun `a download that finishes shows a check for a moment, then the saved arrow`() {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                ChapterDownloadButton(download = ChapterDownload(status), onAction = {})
            }
        }

        composeRule.mainClock.autoAdvance = false

        composeRule.runOnUiThread { status = ChapterDownloadStatus.DOWNLOADED }
        composeRule.mainClock.advanceTimeBy(FADED_IN)
        val finished = pixels()

        composeRule.mainClock.advanceTimeBy(LONG_AFTER)
        val saved = pixels()

        composeRule.mainClock.advanceTimeBy(LONG_AFTER)

        assertNotEquals(finished, saved)
        assertEquals(saved, pixels())
    }

    @Test
    fun `the ring keeps moving between two pages`() {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                ChapterDownloadButton(download = ChapterDownload(status, progress), onAction = {})
            }
        }

        composeRule.mainClock.autoAdvance = false

        PAGES.forEach { page ->
            composeRule.mainClock.advanceTimeBy(PAGE)
            composeRule.runOnUiThread { progress = page }
        }

        val looks =
            List(MOMENTS) {
                composeRule.mainClock.advanceTimeBy(PAGE / MOMENTS / 2)
                pixels()
            }

        assertEquals(looks.size, looks.distinct().size)
    }

    @Test
    fun `a chapter found on the disk was not just downloaded`() {
        val isFinished =
            isDownloadFinished(
                previous = ChapterDownloadStatus.NOT_DOWNLOADED,
                status = ChapterDownloadStatus.DOWNLOADED,
            )

        assertFalse(isFinished)
    }

    private fun pixels(): List<Int> {
        val map = composeRule.onRoot().captureToImage().toPixelMap()

        return (0 until map.width).flatMap { x -> (0 until map.height).map { y -> map[x, y].hashCode() } }
    }

    private companion object {
        val PAGES = listOf(0.1f, 0.2f, 0.3f)

        const val PAGE = 1_600L
        const val MOMENTS = 5
        const val FADED_IN = 500L
        const val LONG_AFTER = 2_000L
    }
}
