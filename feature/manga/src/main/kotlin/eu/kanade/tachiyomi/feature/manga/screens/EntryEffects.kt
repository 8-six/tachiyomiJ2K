package eu.kanade.tachiyomi.feature.manga.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.EntryLink
import eu.kanade.tachiyomi.feature.manga.state.EntryMessage
import eu.kanade.tachiyomi.feature.manga.state.EntryWorkEvent

@Composable
internal fun EntryMessageEffect(
    message: EntryMessage?,
    host: SnackbarHostState,
    onWorkEvent: (EntryWorkEvent) -> Unit,
) {
    val text = message?.let { shown -> messageText(shown) }
    val undo = stringResource(R.string.entry_undo)
    val report by rememberUpdatedState(onWorkEvent)

    LaunchedEffect(message) {
        if (message != null && text != null) {
            val isRemoval = message == EntryMessage.RemovedFromLibrary
            val result =
                host.showSnackbar(
                    message = text,
                    actionLabel = undo.takeIf { isRemoval },
                    duration = SnackbarDuration.Short,
                )

            if (result == SnackbarResult.ActionPerformed && isRemoval) report(EntryWorkEvent.RemovalUndone)
            report(EntryWorkEvent.MessageShown)
        }
    }
}

@Composable
@ReadOnlyComposable
private fun messageText(message: EntryMessage): String =
    when (message) {
        is EntryMessage.RefreshFailed -> {
            message.reason?.let { reason -> stringResource(R.string.entry_refresh_failed_reason, reason) }
                ?: stringResource(R.string.entry_refresh_failed)
        }

        EntryMessage.SourceUnavailable -> {
            stringResource(R.string.entry_source_unavailable)
        }

        EntryMessage.LinkUnavailable -> {
            stringResource(R.string.entry_link_unavailable)
        }

        EntryMessage.RemovedFromLibrary -> {
            stringResource(R.string.entry_removed_from_library)
        }
    }

// Share goes through the system sheet; the work's page opens in the app's WebView when the app passes one, other
// links in the browser the user picked as default.
@Composable
internal fun EntryLinkEffect(
    link: EntryLink?,
    onWorkEvent: (EntryWorkEvent) -> Unit,
    onOpenWebView: ((url: String) -> Unit)? = null,
) {
    val context = LocalContext.current
    val report by rememberUpdatedState(onWorkEvent)
    val openWebView by rememberUpdatedState(onOpenWebView)

    DisposableEffect(link) {
        val webView = openWebView.takeIf { link?.isWebView == true }

        if (link != null && webView != null) {
            webView(link.url)
            report(EntryWorkEvent.LinkHandled)
        } else if (link != null) {
            val intent =
                if (link.isShare) {
                    Intent.createChooser(
                        Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, link.url),
                        null,
                    )
                } else {
                    Intent(Intent.ACTION_VIEW, link.url.toUri())
                }

            try {
                context.startActivity(intent)
            } catch (_: ActivityNotFoundException) {
                // No app can take the link; nothing else to offer.
            }

            report(EntryWorkEvent.LinkHandled)
        }

        onDispose {}
    }
}
