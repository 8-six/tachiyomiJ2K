package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.feature.manga.state.EntryChapterRow
import eu.kanade.tachiyomi.feature.manga.state.EntryReadingTarget
import eu.kanade.tachiyomi.feature.manga.state.EntryUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class EntryHeaderScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val chapters =
        listOf(
            EntryChapterRow(path = "/3", title = "Chapter 3", isRead = false, position = 0),
            EntryChapterRow(path = "/2", title = "Chapter 2", isRead = false, position = 4),
            EntryChapterRow(path = "/1", title = "Chapter 1", isRead = true, position = 0),
        )
    private val loaded =
        headerState().copy(
            chapters = chapters,
            readingTarget = EntryReadingTarget(chapterPath = "/2", number = "2", isResume = true),
        )

    @Test
    fun entryHeaderLight() {
        capture(loaded)
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun entryHeaderDark() {
        capture(loaded, darkTheme = true)
    }

    @Test
    @Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 1.3f)
    fun entryHeaderFontScale() {
        capture(loaded)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun entryHeaderPtBr() {
        capture(loaded.copy(isFavorite = false))
    }

    @Test
    @Config(qualifiers = "w452dp-h900dp-450dpi", fontScale = 0.85f)
    fun entryHeaderLongDescriptionExpanded() {
        capture(loaded.copy(header = sampleHeader(description = LONG_DESCRIPTION), isDescriptionExpanded = true))
    }

    @Test
    fun entryHeaderLongDescriptionFolded() {
        capture(loaded.copy(header = sampleHeader(description = LONG_DESCRIPTION)))
    }

    @Test
    fun entryHeaderNoCover() {
        capture(
            EntryUiState(
                isLoading = false,
                title = "A local folder with a long title that wraps over several lines",
                header = sampleHeader(description = "").copy(cover = null, sourceName = null, isLocal = true),
            ),
        )
    }

    @Test
    fun entryHeaderCoverTheme() {
        capture(loaded.copy(header = sampleHeader().copy(isCoverThemed = true), coverAccent = ACCENT))
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun entryHeaderCoverThemeDark() {
        capture(loaded.copy(header = sampleHeader().copy(isCoverThemed = true), coverAccent = ACCENT), darkTheme = true)
    }

    @Test
    fun entryHeaderTracked() {
        capture(loaded, tracking = EntryTracking(linkedCount = 2))
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun entryHeaderNotTrackedDark() {
        capture(loaded, darkTheme = true, tracking = EntryTracking())
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 1.3f)
    fun entryHeaderTrackedPtBrFontScale() {
        capture(loaded, tracking = EntryTracking(linkedCount = 1))
    }

    @Test
    @Config(qualifiers = "pt-rBR-w360dp-h800dp-420dpi", fontScale = 1.3f)
    fun entryHeaderTrackedNarrowPtBrFontScale() {
        capture(loaded, tracking = EntryTracking(linkedCount = 1))
    }

    private fun capture(
        state: EntryUiState,
        darkTheme: Boolean = false,
        tracking: EntryTracking? = null,
    ) {
        composeRule.setContent {
            EntryWithCover(state = state, actions = EntryActions(tracking = tracking), darkTheme = darkTheme)
        }

        composeRule.onRoot().captureRoboImage()
    }

    private companion object {
        const val ACCENT = 0xFF2E7D32.toInt()
        const val LONG_DESCRIPTION =
            "Yatora is a popular high school student who gets good grades but feels empty inside. One day a " +
                "painting in the art room catches his eye, and he finds a world he never knew.\n\nHe decides to " +
                "aim for the hardest art university in Japan, with only two years to learn what others spent " +
                "their lives on. Friends, rivals and teachers push him along the way."
    }
}
