package eu.kanade.tachiyomi.feature.webview.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.core.ui.components.TachiTopBar
import eu.kanade.tachiyomi.feature.webview.R
import eu.kanade.tachiyomi.feature.webview.state.WebViewEvent
import eu.kanade.tachiyomi.feature.webview.state.WebViewUiState

const val WEBVIEW_MENU_TAG = "webview_menu"

/** What the top bar does outside the state: WebView history, the browser and leaving. */
data class WebViewTopBarActions(
    val onClose: () -> Unit,
    val onGoBack: () -> Unit,
    val onGoForward: () -> Unit,
    val onOpenInBrowser: () -> Unit,
    val onCopyLink: () -> Unit,
    /** Opens the page in the extension that knows its address; null when none does, which hides the item. */
    val onOpenInApp: (() -> Unit)? = null,
)

/**
 * J2K's WebView toolbar: close, the page title over its URL, back and forward once the page has history, and an
 * overflow with refresh, open in browser, open in app, copy link and clear data.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WebViewTopBar(
    state: WebViewUiState,
    onEvent: (WebViewEvent) -> Unit,
    actions: WebViewTopBarActions,
    modifier: Modifier = Modifier,
) {
    TachiTopBar(
        modifier = modifier,
        title = {
            Column {
                Text(
                    text = state.title.ifBlank { stringResource(R.string.webview_title) },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleMedium,
                )

                if (state.url.isNotBlank()) {
                    Text(
                        text = state.url,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        navigationIcon = {
            TachiTooltip(label = stringResource(R.string.webview_close)) {
                TachiIconButton(onClick = actions.onClose) {
                    Icon(imageVector = Icons.Filled.Close, contentDescription = stringResource(R.string.webview_close))
                }
            }
        },
        actions = {
            // J2K hides both arrows until the page has history, and dims the one that cannot move.
            if (state.hasBackHistory || state.hasForwardHistory) {
                TachiTooltip(label = stringResource(R.string.webview_back)) {
                    TachiIconButton(onClick = actions.onGoBack, enabled = state.hasBackHistory) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.webview_back),
                        )
                    }
                }

                TachiTooltip(label = stringResource(R.string.webview_forward)) {
                    TachiIconButton(onClick = actions.onGoForward, enabled = state.hasForwardHistory) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = stringResource(R.string.webview_forward),
                        )
                    }
                }
            }

            WebViewOverflow(onEvent = onEvent, actions = actions)
        },
    )
}

@Composable
private fun WebViewOverflow(
    onEvent: (WebViewEvent) -> Unit,
    actions: WebViewTopBarActions,
) {
    var isOpen by rememberSaveable { mutableStateOf(false) }

    Box {
        TachiTooltip(label = stringResource(R.string.webview_more)) {
            TachiIconButton(onClick = { isOpen = true }, modifier = Modifier.testTag(WEBVIEW_MENU_TAG)) {
                Icon(imageVector = Icons.Filled.MoreVert, contentDescription = stringResource(R.string.webview_more))
            }
        }

        TachiDropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            MenuItem(R.string.webview_refresh) {
                isOpen = false
                onEvent(WebViewEvent.Refreshed)
            }

            MenuItem(R.string.webview_open_in_browser) {
                isOpen = false
                actions.onOpenInBrowser()
            }

            actions.onOpenInApp?.let { openInApp ->
                MenuItem(R.string.webview_open_in_app) {
                    isOpen = false
                    openInApp()
                }
            }

            MenuItem(R.string.webview_copy_link) {
                isOpen = false
                actions.onCopyLink()
            }

            MenuItem(R.string.webview_clear_data) {
                isOpen = false
                onEvent(WebViewEvent.ClearDataRequested)
            }
        }
    }
}

@Composable
private fun MenuItem(
    label: Int,
    onClick: () -> Unit,
) {
    TachiMenuItem(text = { Text(stringResource(label)) }, onClick = onClick)
}
