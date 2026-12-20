package eu.kanade.tachiyomi.feature.browse.screens

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.browse.state.SourceSettingsUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class SourceSettingsScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun sourceSettingsLight() {
        show(SourceSettingsContentTest.LOADED)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun sourceSettingsDark() {
        show(SourceSettingsContentTest.LOADED, darkTheme = true)
        composeRule.onRoot().captureRoboImage()
    }

    // The dialog is a window of its own, so the whole screen is captured.
    @OptIn(ExperimentalRoborazziApi::class)
    @Test
    @Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 1.3f)
    fun sourceSettingsListDialogFontScale13() {
        show(SourceSettingsContentTest.LOADED.copy(openDialog = SourceSettingsContentTest.LANGUAGES.key))
        captureScreenRoboImage()
    }

    private fun show(
        state: SourceSettingsUiState,
        darkTheme: Boolean = false,
    ) {
        composeRule.setContent {
            TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
                SourceSettingsContent(state = state, title = "MangaDex", onEvent = {}, onBack = {})
            }
        }
    }
}
