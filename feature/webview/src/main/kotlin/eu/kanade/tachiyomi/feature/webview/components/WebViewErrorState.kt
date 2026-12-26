package eu.kanade.tachiyomi.feature.webview.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiTonalButton
import eu.kanade.tachiyomi.feature.webview.R
import eu.kanade.tachiyomi.feature.webview.state.WebViewError

@Composable
internal fun WebViewErrorState(
    error: WebViewError,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().padding(scaled(24.dp)),
        verticalArrangement = Arrangement.spacedBy(scaled(16.dp), Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text =
                stringResource(
                    when (error) {
                        WebViewError.LOAD_FAILED -> R.string.webview_load_failed
                        WebViewError.NO_WEBVIEW -> R.string.webview_missing
                    },
                ),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        TachiTonalButton(onClick = onRetry) { Text(stringResource(R.string.webview_retry)) }
    }
}
