package eu.kanade.tachiyomi.feature.webview.state

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class WebViewUiStateTest {
    @Test
    fun `loading finishes with the page title and url`() {
        val state =
            WebViewUiState()
                .reduce(WebViewEvent.PageStarted("https://example.com/a"))
                .reduce(WebViewEvent.Loaded(title = "Example Domain", url = "https://example.com/b"))

        assertFalse(state.isLoading)
        assertEquals("Example Domain", state.title)
        assertEquals("https://example.com/b", state.url)
        assertEquals(MAX_PROGRESS, state.progress)
        assertNull(state.error)
    }

    @Test
    fun `a blank title keeps the initial title`() {
        val state = WebViewUiState(title = "Saved title").reduce(WebViewEvent.Loaded(title = "  "))

        assertEquals("Saved title", state.title)
        assertFalse(state.isLoading)
    }

    @Test
    fun `progress stays between 0 and 100`() {
        assertEquals(100, WebViewUiState().reduce(WebViewEvent.ProgressChanged(140)).progress)
        assertEquals(0, WebViewUiState().reduce(WebViewEvent.ProgressChanged(-3)).progress)
    }

    @Test
    fun `history updates back and forward`() {
        val state =
            WebViewUiState().reduce(
                WebViewEvent
                    .HistoryChanged(url = "https://example.com/2", hasBackHistory = true, hasForwardHistory = false),
            )

        assertTrue(state.hasBackHistory)
        assertFalse(state.hasForwardHistory)
        assertEquals("https://example.com/2", state.url)
    }

    @Test
    fun `a load failure shows an error and stops loading`() {
        val state = WebViewUiState().reduce(WebViewEvent.Failed)

        assertEquals(WebViewError.LOAD_FAILED, state.error)
        assertFalse(state.isLoading)
    }

    @Test
    fun `the error page finishing does not clear the error, a retry does and asks for a reload`() {
        val failed = WebViewUiState().reduce(WebViewEvent.Failed)
        val retried = failed.reduce(WebViewEvent.Retried)

        assertEquals(WebViewError.LOAD_FAILED, failed.error)
        assertNull(retried.error)
        assertTrue(retried.isLoading)
        assertEquals(1, retried.reloadKey)
        assertEquals(2, retried.reduce(WebViewEvent.Refreshed).reloadKey)
    }

    @Test
    fun `clear data asks first and closes on either answer`() {
        val asking = WebViewUiState().reduce(WebViewEvent.ClearDataRequested)

        assertTrue(asking.isClearDataConfirmOpen)
        assertFalse(asking.reduce(WebViewEvent.ClearDataDismissed).isClearDataConfirmOpen)
        assertFalse(asking.reduce(WebViewEvent.ClearDataConfirmed).isClearDataConfirmOpen)
    }

    @Test
    fun `a copied link shows a message once`() {
        val copied = WebViewUiState().reduce(WebViewEvent.LinkCopied)

        assertEquals(WebViewMessage.LINK_COPIED, copied.message)
        assertNull(copied.reduce(WebViewEvent.MessageShown).message)
    }

    @Test
    fun `the request splits the user agent from the page headers`() {
        val request =
            WebViewRequest(
                url = "https://example.com/",
                headers = mapOf("user-agent" to "Agent/1", "Referer" to "https://example.com/"),
            )

        assertEquals("Agent/1", request.userAgent)
        assertEquals(mapOf("Referer" to "https://example.com/"), request.pageHeaders)
    }
}
