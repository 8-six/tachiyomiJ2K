package eu.kanade.tachiyomi.feature.webview.components

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import eu.kanade.tachiyomi.feature.webview.state.WebViewEvent
import eu.kanade.tachiyomi.feature.webview.state.WebViewRequest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class WebViewHostTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val holder = WebViewHolder()
    private val events = mutableListOf<WebViewEvent>()

    @Test
    fun `a renderer that Android ends shows the error, and a retry opens the page again`() {
        show()

        val first = checkNotNull(holder.view)
        val isHandled = composeRule.runOnIdle { shadowOf(first).webViewClient.onRenderProcessGone(first, null) }

        composeRule.waitForIdle()

        assertTrue("The app ends with the renderer", isHandled)
        assertEquals(WebViewEvent.Failed, events.last())
        assertNull(holder.view)

        composeRule.runOnIdle { holder.reload() }
        composeRule.waitForIdle()

        assertEquals(URL, shadowOf(checkNotNull(holder.view)).lastLoadedUrl)
    }

    @Test
    @Config(shadows = [MissingWebView::class])
    fun `a phone without a WebView says so, also after a retry`() {
        show()
        assertEquals(listOf<WebViewEvent>(WebViewEvent.WebViewMissing), events)

        composeRule.runOnIdle { holder.reload() }
        composeRule.waitForIdle()

        assertEquals(listOf<WebViewEvent>(WebViewEvent.WebViewMissing, WebViewEvent.WebViewMissing), events)
    }

    @Test
    fun `the WebView is made once its page has come in`() {
        val owner = TestLifecycleOwner(Lifecycle.State.STARTED)

        composeRule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides owner) {
                WebViewHost(request = WebViewRequest(url = URL), holder = holder, onEvent = events::add)
            }
        }

        composeRule.waitForIdle()

        assertNull(holder.view)

        composeRule.runOnIdle { owner.currentState = Lifecycle.State.RESUMED }
        composeRule.waitForIdle()

        assertEquals(URL, shadowOf(checkNotNull(holder.view)).lastLoadedUrl)
    }

    private fun show() {
        composeRule.setContent {
            WebViewHost(request = WebViewRequest(url = URL), holder = holder, onEvent = events::add)
        }

        composeRule.waitForIdle()
    }

    private companion object {
        const val URL = "https://example.com/"
    }
}
