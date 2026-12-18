package eu.kanade.tachiyomi.debug

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.webview.screens.WebViewScreen
import eu.kanade.tachiyomi.feature.webview.state.AndroidWebSiteData
import eu.kanade.tachiyomi.feature.webview.state.WebViewRequest
import eu.kanade.tachiyomi.feature.webview.state.WebViewViewModel

/** Opens the manual WebView screen for a URL from the intent. Debug builds only. */
class DebugWebViewActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val url = intent.getStringExtra(EXTRA_URL) ?: DEFAULT_URL
        val title = intent.getStringExtra(EXTRA_TITLE).orEmpty()
        val viewModel = WebViewViewModel(WebViewRequest(url = url, title = title), AndroidWebSiteData())

        setContent {
            TachiTheme {
                WebViewScreen(viewModel = viewModel, onBack = ::finish)
            }
        }
    }

    private companion object {
        const val EXTRA_URL = "url"
        const val EXTRA_TITLE = "title"
        const val DEFAULT_URL = "https://example.com/"
    }
}
