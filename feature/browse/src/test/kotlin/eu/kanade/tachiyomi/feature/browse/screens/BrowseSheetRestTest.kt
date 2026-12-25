package eu.kanade.tachiyomi.feature.browse.screens

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.ui.components.LocalBottomBarHidden
import eu.kanade.tachiyomi.core.ui.components.LocalBottomBarPadding
import eu.kanade.tachiyomi.feature.browse.components.BrowseSheetAction
import eu.kanade.tachiyomi.feature.browse.components.BrowseSheetPage
import eu.kanade.tachiyomi.feature.browse.components.browseSheetTabTag
import eu.kanade.tachiyomi.feature.browse.state.BrowseUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The Browse sheet once it was opened and closed again. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h720dp-xhdpi")
class BrowseSheetRestTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private var closed = 0
    private var fontScale = 1f
    private var barHidden by mutableFloatStateOf(0f)
    private var request by mutableStateOf<BrowseSheetAction?>(null)

    @Test
    fun `the closed sheet draws nothing of its page at the bottom edge`() {
        show()
        open()

        assertTrue("the open sheet shows its page", isPageDrawn())

        close()

        assertFalse("the closed sheet hides its page", isPageDrawn())
    }

    @Test
    fun `the sheet tells once that it closed`() {
        show()
        assertEquals(0, closed)

        open()
        assertEquals(0, closed)

        close()
        assertEquals(1, closed)
    }

    @Test
    fun `a request turns the sheet each time`() {
        show()

        ask()
        assertTrue("the first request opens it", isPageDrawn())

        ask()
        assertFalse("the second request closes it", isPageDrawn())
        assertEquals(1, closed)
    }

    @Test
    fun `the page of the open sheet takes the room of the hidden bar`() {
        show()
        open()
        val shown = pageBottom()

        barHidden = 1f
        composeRule.waitForIdle()

        assertTrue("$shown then ${pageBottom()}", pageBottom() > shown)
    }

    @Test
    fun `an open sheet is drawn after the screen is made anew`() {
        val restoration = StateRestorationTester(composeRule)

        restoration.setContent { Screen() }
        open()

        restoration.emulateSavedInstanceStateRestore()

        assertTrue(isPageDrawn())
    }

    @Test
    fun `the resting sheet shows the whole tabs with a large font`() {
        fontScale = LARGE_FONT
        show()

        val screen =
            composeRule
                .onRoot()
                .fetchSemanticsNode()
                .boundsInRoot
                .bottom
        val bar = with(composeRule.density) { 80.dp.toPx() }
        val tab =
            composeRule
                .onNodeWithTag(browseSheetTabTag(BrowseSheetPage.EXTENSIONS))
                .fetchSemanticsNode()
                .let { node -> node.positionInRoot.y + node.size.height }

        assertTrue("the tab ends at $tab, the bar starts at ${screen - bar}", tab <= screen - bar + 1f)
    }

    private fun ask() {
        request = BrowseSheetAction.TOGGLE
        composeRule.waitForIdle()
    }

    private fun pageBottom(): Float =
        composeRule
            .onNodeWithTag(PAGE_TAG)
            .fetchSemanticsNode()
            .boundsInRoot
            .bottom

    private fun isPageDrawn(): Boolean {
        val pixels = composeRule.onRoot().captureToImage().toPixelMap()

        return (0 until pixels.height).any { y -> pixels[pixels.width / 2, y] == Color.Red }
    }

    private fun open() {
        composeRule.onNodeWithTag(browseSheetTabTag(BrowseSheetPage.EXTENSIONS)).performClick()
        composeRule.waitForIdle()
    }

    private fun close() {
        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
    }

    private fun show() {
        composeRule.setContent { Screen() }
        composeRule.waitForIdle()
    }

    // What stands behind the app's bar here stands behind the system's once the app's has slid away.
    @Composable
    private fun Screen() {
        TachiTheme(dynamicColor = false) {
            CompositionLocalProvider(
                LocalBottomBarPadding provides 80.dp,
                LocalBottomBarHidden provides { barHidden },
                LocalDensity provides Density(density = LocalDensity.current.density, fontScale = fontScale),
            ) {
                BrowseContent(
                    state = BrowseUiState(isLoading = false),
                    onEvent = {},
                    onSourceClick = { _, _ -> },
                    onFilterClick = {},
                    sheetPage = {
                        Box(modifier = Modifier.fillMaxSize().testTag(PAGE_TAG).background(Color.Red))
                    },
                    sheetRequest = request,
                    onSheetRequestHandle = { request = null },
                    onSheetClose = { closed++ },
                )
            }
        }
    }

    private companion object {
        const val PAGE_TAG = "page"
        const val LARGE_FONT = 1.5f
    }
}
