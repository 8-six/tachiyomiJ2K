package eu.kanade.tachiyomi.feature.webview.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiMenuAction
import eu.kanade.tachiyomi.core.ui.components.TachiMenuDivider
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.core.ui.components.TachiTopBar
import eu.kanade.tachiyomi.feature.webview.R
import eu.kanade.tachiyomi.feature.webview.state.WebViewEvent
import eu.kanade.tachiyomi.feature.webview.state.WebViewUiState
import eu.kanade.tachiyomi.core.ui.R as UiR

const val WEBVIEW_MENU_TAG = "webview_menu"
const val WEBVIEW_TOP_BAR_TAG = "webview_top_bar"

private val TopBarMinHeight = 56.dp
private val TitleVerticalPadding = 4.dp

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
    val density = LocalDensity.current
    val typography = MaterialTheme.typography
    val titleHeight = with(density) { typography.titleMedium.lineHeight.toDp() }
    val urlHeight = with(density) { typography.bodySmall.lineHeight.toDp() }
    val textHeight = titleHeight + if (state.url.isNotBlank()) urlHeight else 0.dp
    // Two lines do not fit the 56 dp toolbar at large font scales.
    val barHeight = maxOf(a = TopBarMinHeight, b = textHeight + scaled(TitleVerticalPadding))

    TachiTopBar(
        modifier = modifier.testTag(WEBVIEW_TOP_BAR_TAG),
        expandedHeight = barHeight,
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
            TachiTooltip(label = stringResource(UiR.string.ui_close)) {
                TachiIconButton(onClick = actions.onClose) {
                    Icon(imageVector = Icons.Filled.Close, contentDescription = stringResource(UiR.string.ui_close))
                }
            }
        },
        actions = {
            // J2K hides both arrows until the page has history, and dims the one that cannot move.
            if (state.hasBackHistory || state.hasForwardHistory) {
                TachiTooltip(label = stringResource(UiR.string.ui_back)) {
                    TachiIconButton(onClick = actions.onGoBack, enabled = state.hasBackHistory) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(UiR.string.ui_back),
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
        TachiTooltip(label = stringResource(UiR.string.ui_more_options)) {
            TachiIconButton(onClick = { isOpen = true }, modifier = Modifier.testTag(WEBVIEW_MENU_TAG)) {
                Icon(
                    imageVector = Icons.Filled.MoreVert,
                    contentDescription = stringResource(UiR.string.ui_more_options),
                )
            }
        }

        TachiDropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            val pick = { action: () -> Unit ->
                isOpen = false
                action()
            }

            TachiMenuAction(
                label = stringResource(UiR.string.ui_refresh),
                icon = rememberVectorPainter(Icons.Filled.Refresh),
                onClick = { pick { onEvent(WebViewEvent.Refreshed) } },
            )
            TachiMenuDivider()

            actions.onOpenInApp?.let { openInApp ->
                TachiMenuAction(
                    label = stringResource(R.string.webview_open_in_app),
                    icon = painterResource(R.drawable.ic_open_in_app_24dp),
                    onClick = { pick { openInApp() } },
                )
            }

            TachiMenuAction(
                label = stringResource(R.string.webview_open_in_browser),
                icon = painterResource(UiR.drawable.ic_language_24dp),
                onClick = { pick { actions.onOpenInBrowser() } },
            )
            TachiMenuAction(
                label = stringResource(R.string.webview_copy_link),
                icon = painterResource(R.drawable.ic_content_copy_24dp),
                onClick = { pick { actions.onCopyLink() } },
            )
            TachiMenuDivider()
            TachiMenuAction(
                label = stringResource(R.string.webview_clear_data),
                icon = rememberVectorPainter(Icons.Filled.Delete),
                isDestructive = true,
                onClick = { pick { onEvent(WebViewEvent.ClearDataRequested) } },
            )
        }
    }
}
