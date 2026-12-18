package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.ErrorState
import eu.kanade.tachiyomi.domain.catalog.CatalogLoad
import eu.kanade.tachiyomi.domain.catalog.CatalogWebIssue
import eu.kanade.tachiyomi.feature.browse.R

const val SOURCE_ERROR_WEBVIEW_TAG = "source_error_webview"

/**
 * A first page that failed. A Cloudflare check or a login says so and offers the source's site in the WebView, as
 * J2K's reader does, since the list cannot load until the user passes it there.
 */
@Composable
internal fun SourceLoadError(
    failed: CatalogLoad.Failed,
    onRetry: () -> Unit,
    onOpenWebView: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val issue = failed.webIssue

    ErrorState(
        title = stringResource(R.string.source_load_failed),
        message = issue?.let { stringResource(it.message) } ?: failed.message.ifBlank { null },
        retryLabel = stringResource(R.string.source_retry),
        onRetry = onRetry,
        modifier = modifier,
        secondaryAction =
            if (issue != null && onOpenWebView != null) {
                {
                    OutlinedButton(
                        onClick = onOpenWebView,
                        modifier = Modifier.heightIn(min = TachiTokens.TouchTarget).testTag(SOURCE_ERROR_WEBVIEW_TAG),
                    ) {
                        Text(text = stringResource(R.string.source_open_in_webview))
                    }
                }
            } else {
                null
            },
    )
}

private val CatalogWebIssue.message: Int
    get() =
        when (this) {
            CatalogWebIssue.CLOUDFLARE -> R.string.source_error_cloudflare
            CatalogWebIssue.LOGIN -> R.string.source_error_login
        }
