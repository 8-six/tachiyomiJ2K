package eu.kanade.tachiyomi.feature.webview.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.height
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.webview.components.WEBVIEW_MENU_TAG
import eu.kanade.tachiyomi.feature.webview.components.WEBVIEW_TOP_BAR_TAG
import eu.kanade.tachiyomi.feature.webview.components.WebViewTopBarActions
import eu.kanade.tachiyomi.feature.webview.state.WebViewError
import eu.kanade.tachiyomi.feature.webview.state.WebViewEvent
import eu.kanade.tachiyomi.feature.webview.state.WebViewUiState
import eu.kanade.tachiyomi.feature.webview.state.reduce
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class WebViewScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val loaded =
        WebViewUiState(
            title = "Example Domain",
            url = "https://example.com/manga/one-piece",
            isLoading = false,
            hasBackHistory = true,
        )

    @Test
    fun closeButtonCallsClose() {
        var closes = 0

        show(loaded, actions = actions(onClose = { closes += 1 }))
        composeRule.onNodeWithContentDescription("Close").performClick()

        assertEquals(1, closes)
    }

    @Test
    fun barShowsTitleUrlAndHistoryButtons() {
        var backs = 0

        show(loaded, actions = actions(onGoBack = { backs += 1 }))
        composeRule.onNodeWithText("Example Domain").assertIsDisplayed()
        composeRule.onNodeWithText("https://example.com/manga/one-piece").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.onNodeWithContentDescription("Forward").assertIsDisplayed()

        assertEquals(1, backs)
    }

    @Test
    fun loadingShowsProgress() {
        show(WebViewUiState(isLoading = true, progress = 40))

        composeRule.onNodeWithText("Web page").assertIsDisplayed()
        composeRule.onNodeWithTag(WEBVIEW_PROGRESS_TAG).assertIsDisplayed()
    }

    @Test
    fun failureOffersRetry() {
        val events = mutableListOf<WebViewEvent>()

        show(WebViewUiState(isLoading = false, error = WebViewError.LOAD_FAILED), onEvent = events::add)
        composeRule.onNodeWithText("Retry").performClick()

        assertEquals(listOf<WebViewEvent>(WebViewEvent.Retried), events)
    }

    @Test
    fun aMissingWebViewIsNotBlamedOnTheConnection() {
        show(WebViewUiState().reduce(WebViewEvent.WebViewMissing))

        composeRule.onNodeWithText("no working WebView", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Retry").assertIsDisplayed()
    }

    @Test
    fun overflowRunsItsActions() {
        val events = mutableListOf<WebViewEvent>()
        var copies = 0
        var opens = 0

        show(
            loaded,
            onEvent = events::add,
            actions = actions(onCopyLink = { copies += 1 }, onOpenInBrowser = { opens += 1 }),
        )
        listOf("Refresh", "Open in browser", "Copy link", "Clear data").forEach { label ->
            composeRule.onNodeWithTag(WEBVIEW_MENU_TAG).performClick()
            composeRule.onNodeWithText(label).performClick()
        }

        assertEquals(listOf(WebViewEvent.Refreshed, WebViewEvent.ClearDataRequested), events)
        assertEquals(1, copies)
        assertEquals(1, opens)
    }

    @Test
    fun overflowOffersOpenInAppOnlyWhenAnExtensionCanOpenThePage() {
        var opens = 0

        show(loaded, actions = actions(onOpenInApp = { opens += 1 }))
        composeRule.onNodeWithTag(WEBVIEW_MENU_TAG).performClick()
        composeRule.onNodeWithText("Open in app").performClick()

        assertEquals(1, opens)
    }

    @Test
    fun overflowHidesOpenInAppForOtherPages() {
        show(loaded)
        composeRule.onNodeWithTag(WEBVIEW_MENU_TAG).performClick()

        composeRule.onNodeWithText("Open in app").assertDoesNotExist()
    }

    @Test
    fun clearDataAsksBeforeClearing() {
        val events = mutableListOf<WebViewEvent>()

        show(loaded.copy(isClearDataConfirmOpen = true), onEvent = events::add)
        composeRule
            .onNodeWithText("Removes the cookies and stored data of example.com", substring = true)
            .assertIsDisplayed()
        composeRule.onNodeWithText("Clear").performClick()

        assertEquals(listOf<WebViewEvent>(WebViewEvent.ClearDataConfirmed), events)
    }

    @Test
    fun loadedPageScreenshot() {
        show(loaded.copy(isLoading = true, progress = 60))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun failedPageDarkScreenshot() {
        show(loaded.copy(error = WebViewError.LOAD_FAILED), isDark = true)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(fontScale = 2f)
    fun largeFontsKeepTheTitleAndUrlInsideTheBar() {
        show(loaded)

        val bar = composeRule.onNodeWithTag(WEBVIEW_TOP_BAR_TAG).getUnclippedBoundsInRoot()
        val title = composeRule.onNodeWithText(loaded.title).getUnclippedBoundsInRoot()
        val url = composeRule.onNodeWithText(loaded.url).getUnclippedBoundsInRoot()

        assertTrue(bar.height.value > 56f)
        assertTrue(title.top.value >= bar.top.value - 0.5f)
        assertTrue(url.bottom.value <= bar.bottom.value + 0.5f)
    }

    @Test
    @Config(fontScale = 1.3f)
    fun loadedPageLargeFontScreenshot() {
        show(loaded)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun clearDataPortugueseScreenshot() {
        show(loaded.copy(isClearDataConfirmOpen = true))
        composeRule.onRoot().captureRoboImage()
    }

    private fun actions(
        onClose: () -> Unit = {},
        onGoBack: () -> Unit = {},
        onOpenInBrowser: () -> Unit = {},
        onCopyLink: () -> Unit = {},
        onOpenInApp: (() -> Unit)? = null,
    ) = WebViewTopBarActions(
        onClose = onClose,
        onGoBack = onGoBack,
        onGoForward = {},
        onOpenInBrowser = onOpenInBrowser,
        onCopyLink = onCopyLink,
        onOpenInApp = onOpenInApp,
    )

    private fun show(
        state: WebViewUiState,
        onEvent: (WebViewEvent) -> Unit = {},
        actions: WebViewTopBarActions = actions(),
        isDark: Boolean = false,
    ) {
        composeRule.setContent {
            TachiTheme(darkTheme = isDark, dynamicColor = false) {
                WebViewContent(state = state, onEvent = onEvent, actions = actions)
            }
        }
    }
}
