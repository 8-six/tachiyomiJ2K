package eu.kanade.tachiyomi.core.ui.state

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class WebViewReturnRetryTest {
    private val retry = WebViewReturnRetry()
    private var loads = 0

    private fun load() {
        loads++
    }

    @Test
    fun `a screen shown again without the WebView does not retry`() {
        if (retry.onReturned()) load()

        assertEquals(0, loads)
    }

    @Test
    fun `coming back from the WebView retries the failed load once`() {
        retry.onOpened()

        if (retry.onReturned()) load()
        // The retry failed again: the screen shows the error and is shown again later without a new visit.
        if (retry.onReturned()) load()

        assertEquals(1, loads)
    }

    @Test
    fun `each visit to the WebView allows one more retry`() {
        retry.onOpened()

        if (retry.onReturned()) load()
        retry.onOpened()

        if (retry.onReturned()) load()

        assertEquals(2, loads)
    }
}
