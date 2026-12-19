package eu.kanade.tachiyomi.feature.browse.screens

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.browse.state.SourceDisplay
import eu.kanade.tachiyomi.feature.browse.state.SourceUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xhdpi")
class SourceScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun sourceGridLight() {
        show(SourceContentTest.LOADED)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun sourceCompactGridLight() {
        show(SourceContentTest.LOADED.copy(display = SourceDisplay(isCompactGrid = true)))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night")
    fun sourceListDark() {
        show(SourceContentTest.LOADED.copy(display = SourceDisplay(isList = true)), darkTheme = true)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night")
    fun sourceGridDark() {
        show(SourceContentTest.LOADED, darkTheme = true)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp-xhdpi", fontScale = 1.3f)
    fun sourceListFontScale13() {
        show(SourceContentTest.LOADED.copy(display = SourceDisplay(isList = true)))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w360dp-h640dp-xhdpi")
    fun sourceGridPortuguese() {
        show(SourceContentTest.LOADED)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun sourceEmpty() {
        show(SourceContentTest.EMPTY)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun sourceError() {
        show(SourceContentTest.ERROR)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun sourceWebViewErrorLight() {
        show(SourceContentTest.WEB_ERROR)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night")
    fun sourceWebViewErrorDark() {
        show(SourceContentTest.WEB_ERROR, darkTheme = true)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp-xhdpi", fontScale = 1.3f)
    fun sourceWebViewErrorFontScale13() {
        show(SourceContentTest.WEB_ERROR)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w360dp-h640dp-xhdpi")
    fun sourceWebViewErrorPortuguese() {
        show(SourceContentTest.WEB_ERROR)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun sourceHistory() {
        show(SourceContentTest.HISTORY)
        composeRule.onRoot().captureRoboImage()
    }

    // The sheet is a window of its own, so the whole screen is captured.
    @OptIn(ExperimentalRoborazziApi::class)
    @Test
    fun sourceFilterSheet() {
        show(SourceContentTest.LOADED.copy(draftFilters = SourceContentTest.FILTERS))
        captureScreenRoboImage()
    }

    @OptIn(ExperimentalRoborazziApi::class)
    @Test
    @Config(qualifiers = "+night")
    fun sourceFilterSheetDark() {
        show(SourceContentTest.LOADED.copy(draftFilters = SourceContentTest.FILTERS), darkTheme = true)
        captureScreenRoboImage()
    }

    private fun show(
        state: SourceUiState,
        darkTheme: Boolean = false,
    ) {
        composeRule.setContent {
            TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
                SourceContent(state = state, onEvent = {}, onBack = {}, onSettingsClick = {})
            }
        }
    }
}
