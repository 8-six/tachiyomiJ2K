package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.ErrorState
import eu.kanade.tachiyomi.core.ui.components.TachiButton
import eu.kanade.tachiyomi.core.ui.components.TachiOutlinedButton
import eu.kanade.tachiyomi.domain.catalog.CatalogLoad
import eu.kanade.tachiyomi.domain.catalog.CatalogWebIssue
import eu.kanade.tachiyomi.feature.browse.R
import eu.kanade.tachiyomi.core.ui.R as UiR

const val SOURCE_ERROR_WEBVIEW_TAG = "source_error_webview"

/**
 * A first page that failed. A web source always offers its site in the WebView, as J2K's empty view does. When the
 * site asks for a check or a login, nothing else can load the list, so that button comes first.
 */
@Composable
internal fun SourceLoadError(
    failed: CatalogLoad.Failed,
    onRetry: () -> Unit,
    onOpenWebView: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val issue = failed.webIssue
    val isSolvedOnSite = issue == CatalogWebIssue.CLOUDFLARE || issue == CatalogWebIssue.LOGIN
    val retry = stringResource(UiR.string.ui_retry)
    val webView = stringResource(UiR.string.ui_open_in_webview)
    val webViewTag = Modifier.testTag(SOURCE_ERROR_WEBVIEW_TAG)

    ErrorState(
        title = stringResource(R.string.source_load_failed),
        message = issue?.let { stringResource(it.message) } ?: failed.message.ifBlank { null },
        onRetry = onRetry.takeIf { !isSolvedOnSite || onOpenWebView == null },
        modifier = modifier,
        secondaryAction =
            onOpenWebView?.let { openWebView ->
                {
                    if (isSolvedOnSite) {
                        TachiButton(
                            text = webView,
                            onClick = openWebView,
                            modifier = webViewTag.heightIn(min = TachiTokens.TouchTarget),
                        )
                        OtherButton(text = retry, onClick = onRetry)
                    } else {
                        OtherButton(text = webView, onClick = openWebView, modifier = webViewTag)
                    }
                }
            },
    )
}

@Composable
private fun OtherButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiOutlinedButton(onClick = onClick, modifier = modifier.heightIn(min = TachiTokens.TouchTarget)) {
        Text(text = text)
    }
}

/** Why the site did not answer, shared by a source's failed page and a failed global search row. */
internal val CatalogWebIssue.message: Int
    get() =
        when (this) {
            CatalogWebIssue.CLOUDFLARE -> R.string.source_error_cloudflare
            CatalogWebIssue.LOGIN -> R.string.source_error_login
            CatalogWebIssue.NETWORK -> R.string.source_error_network
        }
