package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.ui.components.TachiSuggestionChip
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.feature.library.R

const val LIBRARY_SEARCH_HISTORY_TAG = "library_search_history"

private val HistoryEdge = 16.dp
private val ChipSpacing = 8.dp

/** This session's recent searches under the open, empty search card; a tap searches one again. */
@Composable
internal fun LibrarySearchHistory(
    searchState: LibrarySearchBarState,
    isVisible: Boolean,
    onSearch: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(visible = isVisible && searchState.history.isNotEmpty(), modifier = modifier) {
        SearchHistory(searchState = searchState, onSearch = onSearch)
    }
}

@Composable
private fun SearchHistory(
    searchState: LibrarySearchBarState,
    onSearch: (String) -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(start = HistoryEdge, end = HistoryEdge / 2, bottom = HistoryEdge / 2)
                .testTag(LIBRARY_SEARCH_HISTORY_TAG),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.library_search_recent),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            TachiTextButton(onClick = searchState.onHistoryClear) {
                Text(text = stringResource(R.string.library_search_history_clear))
            }
        }

        FlowRow(
            modifier = Modifier.padding(end = HistoryEdge / 2),
            horizontalArrangement = Arrangement.spacedBy(ChipSpacing),
        ) {
            searchState.history.forEach { query ->
                TachiSuggestionChip(
                    onClick = { onSearch(query) },
                    label = { Text(text = query, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    icon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_history_24dp),
                            contentDescription = null,
                            modifier = Modifier.size(SuggestionChipDefaults.IconSize),
                        )
                    },
                )
            }
        }
    }
}

@Preview
@Composable
private fun LibrarySearchHistoryPreview() {
    TachiTheme(dynamicColor = false) {
        SearchHistory(
            searchState =
                LibrarySearchBarState(
                    field = TextFieldState(),
                    subtitle = null,
                    onSubmit = {},
                    history = listOf("romance", "Frieren", "isekai, -harem"),
                ),
            onSearch = {},
        )
    }
}
