package eu.kanade.tachiyomi.feature.browse.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiSearchBar
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.core.ui.components.rememberSearchField
import eu.kanade.tachiyomi.core.ui.components.rememberTypingEnd
import eu.kanade.tachiyomi.feature.browse.R
import eu.kanade.tachiyomi.feature.browse.state.SourceEvent
import eu.kanade.tachiyomi.feature.browse.state.SourceUiState
import eu.kanade.tachiyomi.feature.browse.state.picks
import eu.kanade.tachiyomi.core.ui.R as UiR

const val SOURCE_SEARCH_TAG = "source_search"
const val SOURCE_WEBVIEW_TAG = "source_webview"
const val SOURCE_FILTER_TAG = "source_filter"

/** What stands beside a source's title: its site, to log in or pass a check before the list loads, and the ⋮. */
@Composable
internal fun SourceTitleActions(
    state: SourceUiState,
    onEvent: (SourceEvent) -> Unit,
    onSettingsClick: () -> Unit,
) {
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

    if (!state.isUnavailable) {
        SourceOverflowMenu(state = state, onEvent = onEvent, onSettingsClick = onSettingsClick)
    }
}

/** The search over the results, which runs on the keyboard's search key, with the source's filters inside it. */
@Composable
internal fun SourceSearch(
    state: SourceUiState,
    onEvent: (SourceEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    val picked = state.picks.size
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
        modifier = modifier,
        selectionRow =
            if (picked > 0) {
                { SourceSelectionRow(count = picked, onEvent = onEvent) }
            } else {
                null
            },
        fieldModifier =
            Modifier
                .testTag(SOURCE_SEARCH_TAG)
                .onFocusChanged { focus -> if (focus.isFocused) onEvent(SourceEvent.SearchFocused) },
        actions = {
            if (state.hasFilters) {
                FilterButton(isActive = state.hasActiveFilters, onClick = { onEvent(SourceEvent.FilterSheetOpened) })
            }
        },
    )
}

// Marked while a filter is on, since the results alone do not say so.
@Composable
private fun FilterButton(
    isActive: Boolean,
    onClick: () -> Unit,
) {
    val label = stringResource(UiR.string.ui_filter)
    val activeLabel = stringResource(R.string.source_filters_active)

    TachiTooltip(label = label) {
        TachiIconButton(
            onClick = onClick,
            modifier =
                Modifier
                    .testTag(SOURCE_FILTER_TAG)
                    .semantics { if (isActive) stateDescription = activeLabel },
        ) {
            BadgedBox(badge = { if (isActive) Badge(containerColor = MaterialTheme.colorScheme.primary) }) {
                Icon(painter = painterResource(R.drawable.ic_filter_list_24dp), contentDescription = label)
            }
        }
    }
}
