package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.feature.manga.state.EntrySuggestions
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h900dp-450dpi", fontScale = 0.85f)
class EntrySuggestionsScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun entrySuggestionsLight() {
        capture(loadedSuggestions())
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun entrySuggestionsDark() {
        capture(loadedSuggestions(), darkTheme = true)
    }

    @Test
    @Config(qualifiers = "w452dp-h900dp-450dpi", fontScale = 1.3f)
    fun entrySuggestionsFontScale() {
        capture(loadedSuggestions())
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h900dp-450dpi", fontScale = 0.85f)
    fun entrySuggestionsFailedPtBr() {
        capture(EntrySuggestions(status = EntrySuggestions.Status.FAILED))
    }

    @Test
    @Config(qualifiers = "w452dp-h1400dp-450dpi", fontScale = 0.85f)
    fun entrySuggestionsWithRelations() {
        capture(loadedSuggestions())
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h1400dp-450dpi", fontScale = 0.85f)
    fun entrySuggestionsWithRelationsPtBr() {
        capture(loadedSuggestions())
    }

    @Test
    fun entrySuggestionsLoading() {
        capture(EntrySuggestions(status = EntrySuggestions.Status.LOADING))
    }

    private fun capture(
        suggestions: EntrySuggestions,
        darkTheme: Boolean = false,
    ) {
        composeRule.setContent {
            EntryWithCover(state = suggestionsEntryState(), darkTheme = darkTheme, suggestions = suggestions)
        }

        composeRule.onRoot().captureRoboImage()
    }
}
