package eu.kanade.tachiyomi.feature.recents.screens

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.feature.recents.state.UpcomingUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class UpcomingScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun upcomingLight() {
        show(UPCOMING_STATE)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night")
    fun upcomingDark() {
        show(UPCOMING_STATE, darkTheme = true)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi")
    fun upcomingPortuguese() {
        show(UPCOMING_STATE)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(fontScale = 1.3f)
    fun upcomingFontScale13() {
        show(UPCOMING_STATE)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun upcomingEmpty() {
        show(UpcomingUiState(isLoading = false))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun upcomingError() {
        show(UpcomingUiState(isLoading = false, hasError = true))
        composeRule.onRoot().captureRoboImage()
    }

    private fun show(
        state: UpcomingUiState,
        darkTheme: Boolean = false,
    ) = composeRule.setRecentsContent(darkTheme) {
        UpcomingContent(state = state, onEvent = {}, onWorkClick = {}, onBack = {})
    }
}
