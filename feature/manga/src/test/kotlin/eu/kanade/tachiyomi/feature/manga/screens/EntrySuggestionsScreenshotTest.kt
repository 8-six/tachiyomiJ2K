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
@Config(qualifiers = "w360dp-h900dp-xhdpi")
class EntrySuggestionsScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun entrySuggestionsLight() {
        capture(loadedSuggestions())
    }

    @Test
    @Config(qualifiers = "+night")
    fun entrySuggestionsDark() {
        capture(loadedSuggestions(), darkTheme = true)
    }

    @Test
    @Config(qualifiers = "w360dp-h900dp-xhdpi", fontScale = 1.3f)
    fun entrySuggestionsFontScale() {
        capture(loadedSuggestions())
    }

    @Test
    @Config(qualifiers = "pt-rBR-w360dp-h900dp-xhdpi")
    fun entrySuggestionsFailedPtBr() {
        capture(EntrySuggestions(status = EntrySuggestions.Status.FAILED))
    }

    @Test
    @Config(qualifiers = "w360dp-h1400dp-xhdpi")
    fun entrySuggestionsWithRelations() {
        capture(loadedSuggestions())
    }

    @Test
    @Config(qualifiers = "pt-rBR-w360dp-h1400dp-xhdpi")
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
