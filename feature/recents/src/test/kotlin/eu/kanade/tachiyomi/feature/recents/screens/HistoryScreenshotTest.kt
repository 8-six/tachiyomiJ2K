package eu.kanade.tachiyomi.feature.recents.screens

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.feature.recents.state.HistoryUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class HistoryScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val opened = HISTORY_STATE.copy(toggledKeys = setOf(FRIEREN_READ.key))

    @Test
    fun historyLight() {
        show(HISTORY_STATE)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun historyOpenLight() {
        show(opened)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night")
    fun historyOpenDark() {
        show(opened, darkTheme = true)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi")
    fun historyPortuguese() {
        show(opened)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(fontScale = 1.3f)
    fun historyFontScale13() {
        show(opened)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun historyEmpty() {
        show(HistoryUiState(today = TODAY, isLoading = false))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun historyError() {
        show(HistoryUiState(today = TODAY, isLoading = false, hasError = true))
        composeRule.onRoot().captureRoboImage()
    }

    private fun show(
        state: HistoryUiState,
        darkTheme: Boolean = false,
    ) = composeRule.setRecentsContent(darkTheme) {
        HistoryContent(state = state, onEvent = {}, links = RecentsLinks(), onBack = {})
    }
}
