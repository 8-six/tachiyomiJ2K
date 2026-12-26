package eu.kanade.tachiyomi.feature.webview.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.ErrorState
import eu.kanade.tachiyomi.feature.webview.R
import eu.kanade.tachiyomi.feature.webview.state.WebViewError

@Composable
internal fun WebViewErrorState(
    error: WebViewError,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val message =
        stringResource(
            when (error) {
                WebViewError.LOAD_FAILED -> R.string.webview_load_failed
                WebViewError.NO_WEBVIEW -> R.string.webview_missing
            },
        )

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        ErrorState(
            title = message,
            retryLabel = stringResource(R.string.webview_retry),
            onRetry = onRetry,
        )
    }
}
