package eu.kanade.tachiyomi.feature.reader.shared

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiOutlinedButton
import eu.kanade.tachiyomi.core.ui.components.TachiTonalButton

const val READER_ERROR_RETRY_TAG = "reader_error_retry"
const val READER_ERROR_WEBVIEW_TAG = "reader_error_webview"

private const val DETAIL_LINES = 6

/**
 * The full-screen error of a reader: what failed, with the source's own [detail], and a Retry button that loads the
 * chapter again. An error the chapter's page may solve also offers [onOpenInWebView], when the caller can open it.
 */
@Suppress("LongParameterList") // The error, what the source said and the two ways out.
@Composable
fun ReaderErrorContent(
    error: ReaderError,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenInWebView: (() -> Unit)? = null,
    detail: String? = null,
) {
    Column(
        modifier = modifier.fillMaxSize().widthIn(max = 480.dp).padding(scaled(24.dp)),
        verticalArrangement = Arrangement.spacedBy(space = scaled(16.dp), alignment = Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = readerErrorMessage(error = error),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )

        if (detail != null) {
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = DETAIL_LINES,
                overflow = TextOverflow.Ellipsis,
            )
        }

        TachiTonalButton(
            onClick = onRetry,
            modifier = Modifier.heightIn(min = 48.dp).testTag(READER_ERROR_RETRY_TAG),
        ) {
            Text(text = stringResource(R.string.reader_retry))
        }

        if (error.isWebViewFixable && onOpenInWebView != null) {
            TachiOutlinedButton(
                onClick = onOpenInWebView,
                modifier = Modifier.heightIn(min = 48.dp).testTag(READER_ERROR_WEBVIEW_TAG),
            ) {
                Text(text = stringResource(R.string.reader_open_in_webview))
            }
        }
    }
}
