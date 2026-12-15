package eu.kanade.tachiyomi.feature.webview.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.webview.state.WebViewError
import eu.kanade.tachiyomi.feature.webview.state.WebViewUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xhdpi")
class WebViewScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun closeButtonCallsBack() {
        var backs = 0

        show(WebViewUiState(title = "Example Domain", isLoading = false), onBack = { backs += 1 })
        composeRule.onNodeWithText("Close").performClick()

        assertEquals(1, backs)
    }

    @Test
    fun loadingShowsProgress() {
        show(WebViewUiState(isLoading = true))

        composeRule.onNodeWithText("Web page").assertIsDisplayed()
    }

    @Test
    fun failureShowsMessage() {
        show(WebViewUiState(isLoading = false, error = WebViewError.LOAD_FAILED))

        composeRule
            .onNodeWithText("Could not open this page. Check the connection and try again.", substring = true)
            .assertIsDisplayed()
    }

    @Test
    fun loadedPageScreenshot() {
        show(WebViewUiState(title = "Example Domain", isLoading = false))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night")
    fun failedPageDarkScreenshot() {
        show(WebViewUiState(isLoading = false, error = WebViewError.LOAD_FAILED))
        composeRule.onRoot().captureRoboImage()
    }

    private fun show(
        state: WebViewUiState,
        onBack: () -> Unit = {},
    ) {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                WebViewContent(
                    state = state,
                    url = "https://example.com/",
                    onEvent = {},
                    onBack = onBack,
                )
            }
        }
    }
}
