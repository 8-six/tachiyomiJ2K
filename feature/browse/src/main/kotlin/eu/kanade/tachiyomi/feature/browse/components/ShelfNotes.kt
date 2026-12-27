package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.feature.browse.R

/** The tag of the button that asks a failed source again. */
fun shelfRetryTag(sourceId: Long): String = "shelf_retry_$sourceId"

/** The tag of the button that opens a failed source's site in the WebView. */
fun shelfWebViewTag(sourceId: Long): String = "shelf_webview_$sourceId"

/** Why a source has no covers to show, in their place. */
@Composable
internal fun ShelfMessage(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = TachiTokens.CardMargin, vertical = scaled(8.dp)),
    )
}

/**
 * A source that failed, in the place of its covers. J2K offers a web source's site next to retry; a Cloudflare check or
 * a login says why the site needs it.
 */
@Composable
internal fun ShelfFailure(
    sourceId: Long,
    text: String,
    onRetry: () -> Unit,
    onOpenWebView: (() -> Unit)?,
) {
    val place = Modifier.fillMaxWidth().padding(start = TachiTokens.CardMargin, end = scaled(8.dp))
    val retry: @Composable () -> Unit = {
        TachiTextButton(
            onClick = onRetry,
            modifier = Modifier.heightIn(min = TachiTokens.TouchTarget).testTag(shelfRetryTag(sourceId)),
        ) {
            Text(text = stringResource(R.string.source_retry))
        }
    }

    if (onOpenWebView == null) {
        Row(modifier = place, verticalAlignment = Alignment.CenterVertically) {
            FailureText(text = text, modifier = Modifier.weight(1f))
            retry()
        }
    } else {
        Column(modifier = place) {
            FailureText(text = text)
            Row(modifier = Modifier.align(Alignment.End)) {
                TachiTextButton(
                    onClick = onOpenWebView,
                    modifier = Modifier.heightIn(min = TachiTokens.TouchTarget).testTag(shelfWebViewTag(sourceId)),
                ) {
                    Text(text = stringResource(R.string.source_open_in_webview))
                }

                retry()
            }
        }
    }
}

@Composable
private fun FailureText(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.error,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}
