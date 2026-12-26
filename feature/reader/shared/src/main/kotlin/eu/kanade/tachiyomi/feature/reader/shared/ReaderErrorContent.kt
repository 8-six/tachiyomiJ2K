package eu.kanade.tachiyomi.feature.reader.shared

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.ErrorState
import eu.kanade.tachiyomi.core.ui.components.TachiOutlinedButton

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
    Box(
        modifier = modifier.fillMaxSize().widthIn(max = 480.dp),
        contentAlignment = Alignment.Center,
    ) {
        ErrorState(
            title = readerErrorMessage(error = error),
            message = detail,
            messageMaxLines = DETAIL_LINES,
            retryLabel = stringResource(R.string.reader_retry),
            onRetry = onRetry,
            retryModifier = Modifier.heightIn(min = TachiTokens.TouchTarget).testTag(READER_ERROR_RETRY_TAG),
            secondaryAction =
                onOpenInWebView?.takeIf { error.isWebViewFixable }?.let { openInWebView ->
                    {
                        TachiOutlinedButton(
                            onClick = openInWebView,
                            modifier =
                                Modifier
                                    .heightIn(min = TachiTokens.TouchTarget)
                                    .testTag(READER_ERROR_WEBVIEW_TAG),
                        ) {
                            Text(text = stringResource(R.string.reader_open_in_webview))
                        }
                    }
                },
        )
    }
}
