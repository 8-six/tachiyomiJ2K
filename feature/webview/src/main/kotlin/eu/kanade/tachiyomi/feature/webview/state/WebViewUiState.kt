package eu.kanade.tachiyomi.feature.webview.state

import androidx.compose.runtime.Immutable

@Immutable
data class WebViewUiState(
    val title: String = "",
    val isLoading: Boolean = true,
    val error: WebViewError? = null,
)

fun WebViewUiState.reduce(event: WebViewEvent): WebViewUiState =
    when (event) {
        is WebViewEvent.Loaded -> {
            copy(
                title = event.title?.takeIf { it.isNotBlank() } ?: title,
                isLoading = false,
                error = null,
            )
        }

        WebViewEvent.Failed -> {
            copy(isLoading = false, error = WebViewError.LOAD_FAILED)
        }
    }
