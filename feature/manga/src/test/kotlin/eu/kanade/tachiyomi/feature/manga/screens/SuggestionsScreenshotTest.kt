package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.feature.manga.state.SuggestionsRow
import eu.kanade.tachiyomi.feature.manga.state.SuggestionsUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h900dp-450dpi", fontScale = 0.85f)
class SuggestionsScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun suggestionsLight() {
        capture(suggestionsState())
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun suggestionsDark() {
        capture(suggestionsState(trackerStatus = SuggestionsRow.Status.FAILED), darkTheme = true)
    }

    @Test
    @Config(qualifiers = "w452dp-h900dp-450dpi", fontScale = 1.3f)
    fun suggestionsFontScale() {
        capture(suggestionsState())
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h900dp-450dpi", fontScale = 0.85f)
    fun suggestionsPtBr() {
        capture(suggestionsState(trackerStatus = SuggestionsRow.Status.FAILED))
    }

    @Test
    fun suggestionsGrid() {
        capture(suggestionsState().copy(openedRowId = SuggestionsRow.SOURCE_ROW_ID))
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h900dp-450dpi", fontScale = 0.85f)
    fun suggestionsEmptyPtBr() {
        capture(SuggestionsUiState(title = "Blue Period", isLoadingRows = false))
    }

    private fun capture(
        state: SuggestionsUiState,
        darkTheme: Boolean = false,
    ) {
        composeRule.setContent {
            WithPaintedCovers(darkTheme = darkTheme) {
                SuggestionsContent(state = state, onEvent = {}, onBack = {})
            }
        }

        composeRule.onRoot().captureRoboImage()
    }
}
