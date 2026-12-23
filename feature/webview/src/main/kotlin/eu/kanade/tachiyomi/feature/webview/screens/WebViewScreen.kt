package eu.kanade.tachiyomi.feature.webview.screens

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.webview.R
import eu.kanade.tachiyomi.feature.webview.components.WEB_SESSION_CAPTURE_SCRIPT
import eu.kanade.tachiyomi.feature.webview.components.WebViewClearDataDialog
import eu.kanade.tachiyomi.feature.webview.components.WebViewErrorState
import eu.kanade.tachiyomi.feature.webview.components.WebViewHolder
import eu.kanade.tachiyomi.feature.webview.components.WebViewHost
import eu.kanade.tachiyomi.feature.webview.components.WebViewTopBar
import eu.kanade.tachiyomi.feature.webview.components.WebViewTopBarActions
import eu.kanade.tachiyomi.feature.webview.state.MAX_PROGRESS
import eu.kanade.tachiyomi.feature.webview.state.WebViewError
import eu.kanade.tachiyomi.feature.webview.state.WebViewEvent
import eu.kanade.tachiyomi.feature.webview.state.WebViewMessage
import eu.kanade.tachiyomi.feature.webview.state.WebViewUiState
import eu.kanade.tachiyomi.feature.webview.state.WebViewViewModel

const val WEBVIEW_PROGRESS_TAG = "webview_progress"

/**
 * The WebView screen for manual browsing, source log-in and Cloudflare checks. [onSessionCapture], when set, gets the
 * page's web storage as JSON before the screen closes, for a plugin's log-in; cookies stay in the shared store.
 * [appLinkFor] returns how to open a page's address in an installed extension, or null when none can.
 */
@Composable
fun WebViewScreen(
    viewModel: WebViewViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onSessionCapture: ((url: String, json: String) -> Unit)? = null,
    appLinkFor: (url: String) -> (() -> Unit)? = { null },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val holder = remember { WebViewHolder() }
    val context = LocalContext.current
    val close by rememberUpdatedState(onBack)
    val capture by rememberUpdatedState(onSessionCapture)

    // J2K offers "Open in app" once the user has browsed to a page an extension can open.
    val openInApp = remember(state.url, state.hasBackHistory) { appLinkFor(state.url).takeIf { state.hasBackHistory } }

    BackHandler(enabled = state.hasBackHistory) { holder.goBack() }

    SideEffect(state.reloadKey) {
        if (state.reloadKey > 0) holder.reload()
    }

    WebViewContent(
        state = state,
        onEvent = viewModel::onEvent,
        actions =
            WebViewTopBarActions(
                onClose = {
                    val onCapture = capture

                    if (onCapture == null) {
                        close()
                    } else {
                        holder.evaluate(WEB_SESSION_CAPTURE_SCRIPT) { url, json ->
                            if (url != null && json != null) onCapture(url, json)
                            close()
                        }
                    }
                },
                onGoBack = holder::goBack,
                onGoForward = holder::goForward,
                onOpenInBrowser = { openInBrowser(context = context, url = state.url) },
                onCopyLink = {
                    copyLink(context = context, url = state.url)
                    viewModel.onEvent(WebViewEvent.LinkCopied)
                },
                onOpenInApp = openInApp,
            ),
        modifier = modifier,
    ) {
        WebViewHost(
            request = viewModel.request,
            holder = holder,
            onEvent = viewModel::onEvent,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

/** The chrome around the page; [page] is the WebView, left out in screenshots. */
@Composable
fun WebViewContent(
    state: WebViewUiState,
    onEvent: (WebViewEvent) -> Unit,
    actions: WebViewTopBarActions,
    modifier: Modifier = Modifier,
    page: @Composable () -> Unit = {},
) {
    val snackbars = remember { SnackbarHostState() }

    WebViewMessageEffect(message = state.message, host = snackbars, onEvent = onEvent)

    Scaffold(
        modifier = modifier,
        topBar = { WebViewTopBar(state = state, onEvent = onEvent, actions = actions) },
        snackbarHost = { SnackbarHost(snackbars) },
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            page()

            // The error covers the page instead of replacing it, so Retry reloads the same WebView and its history.
            if (state.error == WebViewError.LOAD_FAILED) {
                WebViewErrorState(
                    onRetry = { onEvent(WebViewEvent.Retried) },
                    modifier = Modifier.fillMaxSize(),
                )
            }

            if (state.isLoading) {
                LinearProgressIndicator(
                    progress = { state.progress.toFloat() / MAX_PROGRESS },
                    modifier = Modifier.fillMaxWidth().testTag(WEBVIEW_PROGRESS_TAG),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }

    if (state.isClearDataConfirmOpen) {
        WebViewClearDataDialog(
            host =
                state.url
                    .toUri()
                    .host
                    .orEmpty(),
            onConfirm = { onEvent(WebViewEvent.ClearDataConfirmed) },
            onDismiss = { onEvent(WebViewEvent.ClearDataDismissed) },
        )
    }
}

@Composable
private fun WebViewMessageEffect(
    message: WebViewMessage?,
    host: SnackbarHostState,
    onEvent: (WebViewEvent) -> Unit,
) {
    val text =
        when (message) {
            WebViewMessage.LINK_COPIED -> stringResource(R.string.webview_link_copied)
            WebViewMessage.DATA_CLEARED -> stringResource(R.string.webview_data_cleared)
            null -> null
        }

    val report by rememberUpdatedState(onEvent)

    LaunchedEffect(message) {
        if (text != null) {
            host.showSnackbar(text)
            report(WebViewEvent.MessageShown)
        }
    }
}

// J2K's "Open in browser" leaves the app for the user's default browser.
private fun openInBrowser(
    context: Context,
    url: String,
) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) {
        // No browser installed; nothing else to offer.
    }
}

private fun copyLink(
    context: Context,
    url: String,
) {
    context.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText(url, url))
}

@Preview
@Composable
private fun WebViewContentPreview() {
    TachiTheme(dynamicColor = false) {
        WebViewContent(
            state = WebViewUiState(title = "Example Domain", url = "https://example.com/", isLoading = false),
            onEvent = {},
            actions = previewActions,
        )
    }
}

private val previewActions =
    WebViewTopBarActions(onClose = {}, onGoBack = {}, onGoForward = {}, onOpenInBrowser = {}, onCopyLink = {})
