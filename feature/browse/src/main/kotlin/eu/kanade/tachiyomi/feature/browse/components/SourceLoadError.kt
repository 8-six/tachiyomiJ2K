package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.ErrorState
import eu.kanade.tachiyomi.core.ui.components.TachiOutlinedButton
import eu.kanade.tachiyomi.domain.catalog.CatalogLoad
import eu.kanade.tachiyomi.domain.catalog.CatalogWebIssue
import eu.kanade.tachiyomi.feature.browse.R

const val SOURCE_ERROR_WEBVIEW_TAG = "source_error_webview"

/**
 * A first page that failed. Like J2K's empty view, a web source always offers its site in the WebView next to
 * retry; a Cloudflare check or a login also says so, since the list cannot load until the user passes it there.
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
            onOpenWebView?.let { openWebView ->
                {
                    TachiOutlinedButton(
                        onClick = openWebView,
                        modifier = Modifier.heightIn(min = TachiTokens.TouchTarget).testTag(SOURCE_ERROR_WEBVIEW_TAG),
                    ) {
                        Text(text = stringResource(R.string.source_open_in_webview))
                    }
                }
            },
    )
}

/** Why the site did not answer, shared by a source's failed page and a failed global search row. */
internal val CatalogWebIssue.message: Int
    get() =
        when (this) {
            CatalogWebIssue.CLOUDFLARE -> R.string.source_error_cloudflare
            CatalogWebIssue.LOGIN -> R.string.source_error_login
            CatalogWebIssue.NETWORK -> R.string.source_error_network
        }
