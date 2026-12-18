package eu.kanade.tachiyomi.feature.webview.state

import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

@OptIn(ExperimentalCoroutinesApi::class)
class WebViewViewModelTest {
    @RegisterExtension
    @JvmField
    val main = MainDispatcherExtension(UnconfinedTestDispatcher())

    @Test
    fun `starts on the request's url and title`() {
        val viewModel = WebViewViewModel(WebViewRequest(url = "https://example.com/", title = "Source"))

        assertEquals("https://example.com/", viewModel.state.value.url)
        assertEquals("Source", viewModel.state.value.title)
    }

    @Test
    fun `confirming clears the current page's site and reloads it`() =
        runTest(main.testDispatcher) {
            val cleared = mutableListOf<String>()
            val viewModel =
                WebViewViewModel(
                    request = WebViewRequest(url = "https://example.com/"),
                    siteData = { url -> cleared.add(url) },
                )

            viewModel.onEvent(WebViewEvent.PageStarted("https://example.com/login"))
            viewModel.onEvent(WebViewEvent.ClearDataRequested)
            viewModel.onEvent(WebViewEvent.ClearDataConfirmed)

            assertEquals(listOf("https://example.com/login"), cleared)
            assertEquals(WebViewMessage.DATA_CLEARED, viewModel.state.value.message)
            assertEquals(1, viewModel.state.value.reloadKey)
        }

    @Test
    fun `dismissing clears nothing`() {
        val cleared = mutableListOf<String>()
        val viewModel =
            WebViewViewModel(
                request = WebViewRequest(url = "https://example.com/"),
                siteData = { url -> cleared.add(url) },
            )

        viewModel.onEvent(WebViewEvent.ClearDataRequested)
        viewModel.onEvent(WebViewEvent.ClearDataDismissed)

        assertEquals(emptyList<String>(), cleared)
        assertNull(viewModel.state.value.message)
    }
}
