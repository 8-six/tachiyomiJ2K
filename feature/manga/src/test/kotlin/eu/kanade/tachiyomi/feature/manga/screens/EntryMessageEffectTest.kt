package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.domain.catalog.CatalogWebIssue
import eu.kanade.tachiyomi.feature.manga.state.EntryMessage
import eu.kanade.tachiyomi.feature.manga.state.EntryWorkEvent
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class EntryMessageEffectTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `a failed refresh of a web work opens its page in the webview`() {
        val events = mutableListOf<EntryWorkEvent>()

        composeRule.setContent { RefreshMessage(message = CLOUDFLARE, onWorkEvent = { events += it }) }
        composeRule.onNodeWithText(CLOUDFLARE_TEXT).assertExists()
        composeRule.onNodeWithText("WebView").performClick()
        composeRule.waitForIdle()

        assertEquals(listOf(EntryWorkEvent.RefreshWebViewOpened, EntryWorkEvent.MessageShown), events)
    }

    @Test
    fun `an untyped failure of a web work still offers the webview with the source's reason`() {
        composeRule.setContent {
            RefreshMessage(message = EntryMessage.RefreshFailed(reason = "Forbidden", hasWebView = true))
        }

        composeRule.onNodeWithText("Could not refresh this entry: Forbidden").assertExists()
        composeRule.onNodeWithText("WebView").assertExists()
    }

    @Test
    fun `a refresh without a connection says so instead of the address that failed`() {
        composeRule.setContent {
            RefreshMessage(
                message =
                    EntryMessage.RefreshFailed(
                        reason = "Failed to connect to example.org/203.0.113.7:443",
                        webIssue = CatalogWebIssue.NETWORK,
                    ),
            )
        }

        composeRule
            .onNodeWithText("Could not connect to the site. Check the internet connection and try again.")
            .assertExists()
    }

    @Test
    fun `a failed refresh of a local work offers no webview`() {
        composeRule.setContent { RefreshMessage(message = EntryMessage.RefreshFailed(reason = null)) }

        composeRule.onNodeWithText("Could not refresh this entry.").assertExists()
        composeRule.onNodeWithText("WebView").assertDoesNotExist()
    }

    companion object {
        private const val CLOUDFLARE_TEXT =
            "The site asks for a Cloudflare check. Open it in WebView to pass it, then the entry refreshes."

        val CLOUDFLARE =
            EntryMessage.RefreshFailed(reason = "Forbidden", webIssue = CatalogWebIssue.CLOUDFLARE, hasWebView = true)
    }
}

/** The details screen's snackbar alone, as it shows [message]. */
@Composable
internal fun RefreshMessage(
    message: EntryMessage,
    darkTheme: Boolean = false,
    onWorkEvent: (EntryWorkEvent) -> Unit = {},
) {
    val host = remember { SnackbarHostState() }

    TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
        Surface(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) { SnackbarHost(host) }
            EntryMessageEffect(message = message, host = host, onWorkEvent = onWorkEvent)
        }
    }
}
