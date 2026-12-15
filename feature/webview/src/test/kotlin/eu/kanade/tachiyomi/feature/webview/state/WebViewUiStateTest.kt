package eu.kanade.tachiyomi.feature.webview.state

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class WebViewUiStateTest {
    @Test
    fun `loading finishes with the page title`() {
        val state = WebViewUiState().reduce(WebViewEvent.Loaded(title = "Example Domain"))

        assertFalse(state.isLoading)
        assertEquals("Example Domain", state.title)
        assertNull(state.error)
    }

    @Test
    fun `a blank title keeps the initial title`() {
        val state =
            WebViewUiState(title = "Saved title")
                .reduce(WebViewEvent.Loaded(title = "  "))

        assertEquals("Saved title", state.title)
        assertFalse(state.isLoading)
    }

    @Test
    fun `a load failure shows an error and stops loading`() {
        val state = WebViewUiState().reduce(WebViewEvent.Failed)

        assertFalse(state.isLoading)
        assertEquals(WebViewError.LOAD_FAILED, state.error)
    }

    @Test
    fun `a later successful load clears a previous error`() {
        val failed = WebViewUiState().reduce(WebViewEvent.Failed)
        val recovered = failed.reduce(WebViewEvent.Loaded(title = "Recovered"))

        assertTrue(failed.error != null)
        assertNull(recovered.error)
        assertEquals("Recovered", recovered.title)
    }
}
