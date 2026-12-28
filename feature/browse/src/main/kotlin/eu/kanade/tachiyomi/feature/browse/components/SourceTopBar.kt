package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.core.ui.components.TachiTopBar
import eu.kanade.tachiyomi.core.ui.components.rememberLinkHandler
import eu.kanade.tachiyomi.feature.browse.R
import eu.kanade.tachiyomi.feature.browse.state.SourceEvent
import eu.kanade.tachiyomi.feature.browse.state.SourceUiState
import eu.kanade.tachiyomi.core.ui.R as UiR

const val SOURCE_SEARCH_TAG = "source_search"
const val SOURCE_WEBVIEW_TAG = "source_webview"

// J2K LocalSource.HELP_URL.
private const val LOCAL_SOURCE_HELP_URL = "https://mihon.app/docs/guides/local-source/"

/**
 * J2K's browse source toolbar: the source name, a search that runs on the keyboard's search key, the grid or list
 * toggle and the source's settings.
 */
@Suppress("CognitiveComplexMethod", "LongMethod") // One flat branch per J2K toolbar action.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SourceTopBar(
    state: SourceUiState,
    onEvent: (SourceEvent) -> Unit,
    onBack: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiTopBar(
        title = {
            if (state.isSearchOpen) {
                // A history entry or a submit replaces the query, so the field starts again from it.
                key(state.query) {
                    BarSearchField(
                        initialText = state.searchText,
                        hint = stringResource(R.string.source_search_hint),
                        onTextChange = { text -> onEvent(SourceEvent.SearchTextChanged(text)) },
                        onSearch = { onEvent(SourceEvent.SearchSubmitted) },
                        tag = SOURCE_SEARCH_TAG,
                    )
                }
            } else {
                Text(text = state.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        },
        navigationIcon = {
            TachiIconButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(UiR.string.ui_back),
                onClick = onBack,
            )
        },
        actions = {
            // One X at a time: with words typed it is the field's, which clears them; this one closes an empty search.
            if (state.isSearchOpen) {
                if (state.searchText.isEmpty()) {
                    TachiIconButton(
                        icon = Icons.Default.Close,
                        contentDescription = stringResource(UiR.string.ui_close_search),
                        onClick = { onEvent(SourceEvent.SearchClosed) },
                    )
                }
            } else if (!state.isUnavailable) {
                TachiIconButton(
                    icon = Icons.Default.Search,
                    contentDescription = stringResource(UiR.string.ui_search),
                    onClick = { onEvent(SourceEvent.SearchOpened) },
                )
            }

            if (!state.isUnavailable) DisplayToggle(isList = state.display.isList, onEvent = onEvent)

            // J2K's Open in WebView: the source's site, to log in or pass a check before the list loads.
            if (state.webUrl != null && !state.isSearchOpen) {
                TachiTooltip(label = stringResource(UiR.string.ui_open_in_webview)) {
                    TachiIconButton(
                        onClick = { onEvent(SourceEvent.WebViewOpened) },
                        modifier = Modifier.size(TachiTokens.TouchTarget).testTag(SOURCE_WEBVIEW_TAG),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_open_in_webview_24dp),
                            contentDescription = stringResource(UiR.string.ui_open_in_webview),
                            modifier = Modifier.size(TachiTokens.Icon),
                        )
                    }
                }
            }

            // J2K's "Local source guide", only on the local source.
            if (state.isLocal && !state.isSearchOpen) LocalSourceHelpButton()

            if (state.isConfigurable) {
                TachiIconButton(
                    icon = Icons.Default.Settings,
                    contentDescription = stringResource(R.string.browse_settings),
                    onClick = onSettingsClick,
                )
            }
        },
        modifier = modifier,
    )
}

@Composable
private fun LocalSourceHelpButton() {
    val uriHandler = rememberLinkHandler()

    TachiTooltip(label = stringResource(R.string.source_local_help_guide)) {
        TachiIconButton(
            onClick = { uriHandler.openUri(LOCAL_SOURCE_HELP_URL) },
            modifier = Modifier.size(TachiTokens.TouchTarget),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_source_help_outline_24dp),
                contentDescription = stringResource(R.string.source_local_help_guide),
                modifier = Modifier.size(TachiTokens.Icon),
            )
        }
    }
}

@Composable
private fun DisplayToggle(
    isList: Boolean,
    onEvent: (SourceEvent) -> Unit,
) {
    TachiTooltip(label = stringResource(if (isList) R.string.source_display_grid else R.string.source_display_list)) {
        TachiIconButton(
            onClick = { onEvent(SourceEvent.DisplayModeToggled) },
            modifier = Modifier.size(TachiTokens.TouchTarget),
        ) {
            Icon(
                painter = painterResource(if (isList) R.drawable.ic_view_module_24dp else R.drawable.ic_view_list_24dp),
                contentDescription =
                    stringResource(if (isList) R.string.source_display_grid else R.string.source_display_list),
                modifier = Modifier.size(TachiTokens.Icon),
            )
        }
    }
}
