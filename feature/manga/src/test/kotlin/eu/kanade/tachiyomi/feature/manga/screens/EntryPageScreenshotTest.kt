package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollToIndex
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.feature.manga.state.EntryHeader
import eu.kanade.tachiyomi.feature.manga.state.EntryUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The whole page with a long list, as a phone shows it. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w412dp-h915dp-420dpi")
class EntryPageScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun entryPageManga() {
        capture(fullPage())
    }

    @Test
    @Config(qualifiers = "+night")
    fun entryPageNovelDark() {
        capture(fullPage(MediaKind.NOVEL), darkTheme = true)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w360dp-h800dp-420dpi", fontScale = 1.3f)
    fun entryPagePtBrFontScale() {
        capture(fullPage())
    }

    @Test
    fun entryPageScrolled() {
        show(fullPage())
        composeRule.onNodeWithTag(ENTRY_CHAPTERS_TAG).performScrollToIndex(SCROLLED_INDEX)
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun entryPageOpening() {
        capture(
            EntryUiState(
                title = fullPage().title,
                isFavorite = true,
                header = EntryHeader(cover = sampleHeader().cover),
            ),
        )
    }

    private fun capture(
        state: EntryUiState,
        darkTheme: Boolean = false,
    ) {
        show(state, darkTheme)
        composeRule.onRoot().captureRoboImage()
    }

    private fun show(
        state: EntryUiState,
        darkTheme: Boolean = false,
    ) {
        composeRule.setContent {
            EntryWithCover(
                state = state,
                actions = EntryActions(tracking = EntryTracking(linkedCount = 1)),
                darkTheme = darkTheme,
            )
        }

        composeRule.mainClock.advanceTimeBy(SETTLE_MILLIS)
    }

    private companion object {
        const val SETTLE_MILLIS = 1_000L
        const val SCROLLED_INDEX = 14
    }
}
