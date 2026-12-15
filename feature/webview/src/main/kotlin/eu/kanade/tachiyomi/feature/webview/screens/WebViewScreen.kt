package eu.kanade.tachiyomi.feature.webview.screens

import android.annotation.SuppressLint
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.webview.R
import eu.kanade.tachiyomi.feature.webview.state.WebViewError
import eu.kanade.tachiyomi.feature.webview.state.WebViewEvent
import eu.kanade.tachiyomi.feature.webview.state.WebViewUiState
import eu.kanade.tachiyomi.feature.webview.state.WebViewViewModel

const val WEBVIEW_TAG = "webview"

@Composable
fun WebViewScreen(
    viewModel: WebViewViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    WebViewContent(
        state = state,
        url = viewModel.url,
        onEvent = viewModel::onEvent,
        onBack = onBack,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WebViewContent(
    state: WebViewUiState,
    url: String,
    onEvent: (WebViewEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = state.title.ifBlank { stringResource(R.string.webview_title) },
                        maxLines = 1,
                    )
                },
                navigationIcon = {
                    TextButton(onClick = onBack) {
                        Text(stringResource(R.string.webview_close))
                    }
                },
            )
        },
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            if (state.error == WebViewError.LOAD_FAILED) {
                Text(
                    text = stringResource(R.string.webview_load_failed),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.align(Alignment.Center).padding(24.dp),
                )
            } else {
                WebViewHost(
                    url = url,
                    onTitleChange = { title -> onEvent(WebViewEvent.Loaded(title)) },
                    onFail = { onEvent(WebViewEvent.Failed) },
                )
            }

            if (state.isLoading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled") // Source login and Cloudflare challenges need JavaScript.
@Composable
private fun WebViewHost(
    url: String,
    onTitleChange: (String?) -> Unit,
    onFail: () -> Unit,
) {
    if (LocalInspectionMode.current) return

    val currentOnTitleChange by rememberUpdatedState(onTitleChange)
    val currentOnFail by rememberUpdatedState(onFail)

    AndroidView(
        factory = { context ->
            WebView(context).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                webViewClient =
                    object : WebViewClient() {
                        private var hasFailed = false

                        override fun onReceivedError(
                            view: WebView,
                            request: WebResourceRequest,
                            error: WebResourceError,
                        ) {
                            super.onReceivedError(view, request, error)

                            if (request.isForMainFrame) {
                                hasFailed = true
                                currentOnFail()
                            }
                        }

                        override fun onPageFinished(
                            view: WebView,
                            url: String,
                        ) {
                            super.onPageFinished(view, url)

                            // WebView finishes the error page too; reporting its title would clear the error.
                            if (!hasFailed) currentOnTitleChange(view.title)
                        }
                    }

                loadUrl(url)
            }
        },
        modifier = Modifier.fillMaxSize().testTag(WEBVIEW_TAG),
    )
}

@Preview
@Composable
private fun WebViewContentPreview() {
    TachiTheme(dynamicColor = false) {
        WebViewContent(
            state = WebViewUiState(title = "Example Domain", isLoading = false),
            url = "https://example.com/",
            onEvent = {},
            onBack = {},
        )
    }
}
