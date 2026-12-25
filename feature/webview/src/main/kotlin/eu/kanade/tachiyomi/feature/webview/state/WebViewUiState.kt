package eu.kanade.tachiyomi.feature.webview.state

import androidx.compose.runtime.Immutable

/**
 * The WebView chrome: J2K's title, page URL, progress bar and back/forward items. [reloadKey] grows when the page
 * should load again (retry or data cleared); the host reloads on each new value.
 */
@Immutable
data class WebViewUiState(
    val title: String = "",
    val url: String = "",
    val progress: Int = 0,
    val isLoading: Boolean = true,
    val hasBackHistory: Boolean = false,
    val hasForwardHistory: Boolean = false,
    val error: WebViewError? = null,
    val isClearDataConfirmOpen: Boolean = false,
    val message: WebViewMessage? = null,
    val reloadKey: Int = 0,
)

fun WebViewUiState.reduce(event: WebViewEvent): WebViewUiState =
    when (event) {
        is WebViewEvent.PageStarted -> {
            copy(url = event.url, isLoading = true, progress = 0, error = null)
        }

        is WebViewEvent.ProgressChanged -> {
            copy(progress = event.progress.coerceIn(minimumValue = 0, maximumValue = MAX_PROGRESS))
        }

        is WebViewEvent.Loaded -> {
            copy(
                title = event.title?.takeIf { it.isNotBlank() } ?: title,
                url = event.url ?: url,
                isLoading = false,
                progress = MAX_PROGRESS,
            )
        }

        is WebViewEvent.HistoryChanged -> {
            copy(url = event.url, hasBackHistory = event.hasBackHistory, hasForwardHistory = event.hasForwardHistory)
        }

        WebViewEvent.Failed -> {
            copy(isLoading = false, error = WebViewError.LOAD_FAILED)
        }

        WebViewEvent.WebViewMissing -> {
            copy(isLoading = false, error = WebViewError.NO_WEBVIEW)
        }

        WebViewEvent.Retried, WebViewEvent.Refreshed -> {
            copy(isLoading = true, progress = 0, error = null, reloadKey = reloadKey + 1)
        }

        WebViewEvent.ClearDataRequested -> {
            copy(isClearDataConfirmOpen = true)
        }

        WebViewEvent.ClearDataDismissed, WebViewEvent.ClearDataConfirmed -> {
            copy(isClearDataConfirmOpen = false)
        }

        WebViewEvent.LinkCopied -> {
            copy(message = WebViewMessage.LINK_COPIED)
        }

        WebViewEvent.MessageShown -> {
            copy(message = null)
        }
    }

/** After the site's data is gone the page loads again, so the user sees it signed out. */
internal fun WebViewUiState.dataCleared(): WebViewUiState =
    copy(message = WebViewMessage.DATA_CLEARED, isLoading = true, error = null, reloadKey = reloadKey + 1)

const val MAX_PROGRESS = 100
