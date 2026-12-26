package eu.kanade.tachiyomi.feature.browse.screens

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeDensity
import eu.kanade.tachiyomi.feature.browse.components.GlobalSearchPick
import eu.kanade.tachiyomi.feature.browse.state.GlobalSearchUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class GlobalSearchScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun globalSearchResultsLight() {
        show(GlobalSearchContentTest.RESULTS)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun globalSearchResultsDark() {
        show(GlobalSearchContentTest.RESULTS, darkTheme = true)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun globalSearchPartial() {
        show(GlobalSearchContentTest.PARTIAL)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun globalSearchError() {
        show(GlobalSearchContentTest.ERROR)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun globalSearchWebErrorLight() {
        show(GlobalSearchContentTest.WEB_ERROR)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun globalSearchWebErrorDark() {
        show(GlobalSearchContentTest.WEB_ERROR, darkTheme = true)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 1.3f)
    fun globalSearchWebErrorFontScale13() {
        show(GlobalSearchContentTest.WEB_ERROR)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun globalSearchWebErrorPortuguese() {
        show(GlobalSearchContentTest.WEB_ERROR)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun globalSearchEmpty() {
        show(GlobalSearchContentTest.EMPTY)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun globalSearchHistory() {
        show(GlobalSearchContentTest.HISTORY)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 1.3f)
    fun globalSearchFontScale13() {
        show(GlobalSearchContentTest.ERROR)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun globalSearchPortuguese() {
        show(GlobalSearchContentTest.PARTIAL)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun globalSearchPicking() {
        show(GlobalSearchContentTest.RESULTS, pick = GlobalSearchContentTest.PICK)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun globalSearchPickingCompact() {
        show(GlobalSearchContentTest.RESULTS, pick = GlobalSearchContentTest.PICK, density = ThemeDensity.COMPACT)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun globalSearchPickingSpacious() {
        show(GlobalSearchContentTest.RESULTS, pick = GlobalSearchContentTest.PICK, density = ThemeDensity.SPACIOUS)
        composeRule.onRoot().captureRoboImage()
    }

    private fun show(
        state: GlobalSearchUiState,
        darkTheme: Boolean = false,
        pick: GlobalSearchPick? = null,
        density: ThemeDensity = ThemeDensity.COMFORTABLE,
    ) {
        composeRule.setContent {
            TachiTheme(darkTheme = darkTheme, dynamicColor = false, density = density) {
                GlobalSearchContent(
                    state = state,
                    onEvent = {},
                    onBack = {},
                    onSourceClick = { _, _ -> },
                    pick = pick,
                )
            }
        }
    }
}
