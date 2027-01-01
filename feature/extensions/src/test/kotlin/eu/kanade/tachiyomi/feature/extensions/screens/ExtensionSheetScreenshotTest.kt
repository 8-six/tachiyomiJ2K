package eu.kanade.tachiyomi.feature.extensions.screens

import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

// The sheet is a window of its own, so the whole screen is captured.
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class ExtensionSheetScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun sheetLight() {
        show(SHEET_STATE)
    }

    @Test
    @Config(qualifiers = "+pt-rBR-night", fontScale = 0.85f)
    fun sheetPortugueseDark() {
        show(SHEET_STATE, darkTheme = true)
    }

    @Test
    fun sheetLanguages() {
        show(SHEET_STATE.copy(openId = NORTE.id))
    }

    @Test
    fun sheetObsolete() {
        show(SHEET_STATE.copy(openId = EXPIRED.id))
    }

    @Test
    @Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 1.3f)
    fun sheetUntrustedLargeFont() {
        show(SHEET_STATE.copy(openId = ROGUE.id))
    }

    private fun show(
        state: ExtensionsUiState,
        darkTheme: Boolean = false,
    ) {
        composeRule.setContent {
            TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
                ExtensionsContent(state = state, repos = ONE_REPO_STATE, onEvent = {}, onRepoEvent = {})
            }
        }

        composeRule.waitForIdle()
        captureScreenRoboImage()
    }
}
