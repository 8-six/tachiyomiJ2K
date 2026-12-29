package eu.kanade.tachiyomi.feature.browse.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiSearchBar
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.core.ui.components.TachiTopBar
import eu.kanade.tachiyomi.core.ui.components.rememberLinkHandler
import eu.kanade.tachiyomi.core.ui.components.rememberSearchField
import eu.kanade.tachiyomi.core.ui.components.rememberTypingEnd
import eu.kanade.tachiyomi.core.ui.components.tachiSearchCardPlace
import eu.kanade.tachiyomi.feature.browse.R
import eu.kanade.tachiyomi.feature.browse.state.SourceEvent
import eu.kanade.tachiyomi.feature.browse.state.SourceUiState
import eu.kanade.tachiyomi.core.ui.R as UiR

const val SOURCE_SEARCH_TAG = "source_search"
const val SOURCE_WEBVIEW_TAG = "source_webview"

// J2K LocalSource.HELP_URL.
private const val LOCAL_SOURCE_HELP_URL = "https://mihon.app/docs/guides/local-source/"

/**
 * J2K's browse source toolbar: the source name, the grid or list toggle and the source's settings, over a search that
 * runs on the keyboard's search key.
 */
@Composable
internal fun SourceTopBar(
    state: SourceUiState,
    onEvent: (SourceEvent) -> Unit,
    onBack: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        TachiTopBar(
            title = state.title,
            navigationIcon = {
                TachiIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(UiR.string.ui_back),
                    onClick = onBack,
                )
            },
            actions = { SourceActions(state = state, onEvent = onEvent, onSettingsClick = onSettingsClick) },
        )

        if (!state.isUnavailable) SourceSearch(state = state, onEvent = onEvent)
    }
}

@Composable
private fun SourceSearch(
    state: SourceUiState,
    onEvent: (SourceEvent) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val endTyping = rememberTypingEnd()
    val field = rememberSearchField(state.searchText) { text -> onEvent(SourceEvent.SearchTextChanged(text)) }

    // A search run from the history, or a change of list, replaces what the field shows.
    SideEffect(state.searchTextSets) {
        if (field.text.toString() != state.searchText) field.setTextAndPlaceCursorAtEnd(state.searchText)
        // The keyboard would cover the results.
        if (!state.isHistoryOpen) endTyping()
    }

    BackHandler(enabled = state.isHistoryShown) {
        focusManager.clearFocus()
        onEvent(SourceEvent.HistoryClosed)
    }

    TachiSearchBar(
        field = field,
        hint =
            if (state.title.isEmpty()) {
                stringResource(UiR.string.ui_search)
            } else {
                stringResource(R.string.source_search_hint, state.title)
            },
        clearLabel = stringResource(UiR.string.ui_clear_search),
        onSearch = {
            endTyping()
            onEvent(SourceEvent.SearchSubmitted)
        },
        modifier = Modifier.tachiSearchCardPlace(),
        fieldModifier =
            Modifier
                .testTag(SOURCE_SEARCH_TAG)
                .onFocusChanged { focus -> if (focus.isFocused) onEvent(SourceEvent.SearchFocused) },
    )
}

@Composable
private fun SourceActions(
    state: SourceUiState,
    onEvent: (SourceEvent) -> Unit,
    onSettingsClick: () -> Unit,
) {
    if (!state.isUnavailable) DisplayToggle(isList = state.display.isList, onEvent = onEvent)

    // J2K's Open in WebView: the source's site, to log in or pass a check before the list loads.
    if (state.webUrl != null) {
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
    if (state.isLocal) LocalSourceHelpButton()

    if (state.isConfigurable) {
        TachiIconButton(
            icon = Icons.Default.Settings,
            contentDescription = stringResource(R.string.browse_settings),
            onClick = onSettingsClick,
        )
    }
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
