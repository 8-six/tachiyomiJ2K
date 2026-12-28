package eu.kanade.tachiyomi.feature.manga.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.ui.components.EmptyState
import eu.kanade.tachiyomi.core.ui.components.TachiHeadingText
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiLoadingIndicator
import eu.kanade.tachiyomi.core.ui.components.TachiScaffold
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.core.ui.components.TachiTopBar
import eu.kanade.tachiyomi.core.ui.components.tachiFadeIn
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.components.SuggestionCard
import eu.kanade.tachiyomi.feature.manga.components.SuggestionCardItems
import eu.kanade.tachiyomi.feature.manga.components.SuggestionCardWidth
import eu.kanade.tachiyomi.feature.manga.components.SuggestionCards
import eu.kanade.tachiyomi.feature.manga.components.SuggestionCardsSkeleton
import eu.kanade.tachiyomi.feature.manga.components.SuggestionRowHeight
import eu.kanade.tachiyomi.feature.manga.state.SuggestionsEvent
import eu.kanade.tachiyomi.feature.manga.state.SuggestionsRow
import eu.kanade.tachiyomi.feature.manga.state.SuggestionsUiState
import eu.kanade.tachiyomi.feature.manga.state.SuggestionsViewModel
import kotlinx.coroutines.flow.mapNotNull
import eu.kanade.tachiyomi.core.ui.R as UiR

const val SUGGESTIONS_ROWS_TAG = "suggestions_rows"
const val SUGGESTIONS_GRID_TAG = "suggestions_grid"
const val SUGGESTIONS_ROW_RETRY_TAG = "suggestions_row_retry"

private val ScreenEdge = 16.dp

/**
 * J2K's suggestions screen, opened from the arrow of the details screen's row: the source's title search and each
 * tracker's recommendations in rows, and a row opened whole in a grid. A source's work opens its details; a
 * tracker's entry searches every source for its title.
 */
@Composable
fun SuggestionsScreen(
    viewModel: SuggestionsViewModel,
    onBack: () -> Unit,
    onEntryOpen: (WorkKey) -> Unit,
    onSearch: (query: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val latestOnEntryOpen by rememberUpdatedState(onEntryOpen)
    val latestOnSearch by rememberUpdatedState(onSearch)

    LaunchedEffect(viewModel) {
        viewModel.state
            .mapNotNull { current -> current.openedEntry }
            .collect { key ->
                viewModel.onEvent(SuggestionsEvent.EntryOpened)
                latestOnEntryOpen(key)
            }
    }

    LaunchedEffect(viewModel) {
        viewModel.state
            .mapNotNull { current -> current.searchedTitle }
            .collect { title ->
                viewModel.onEvent(SuggestionsEvent.SearchOpened)
                latestOnSearch(title)
            }
    }

    SuggestionsContent(state = state, onEvent = viewModel::onEvent, onBack = onBack, modifier = modifier)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SuggestionsContent(
    state: SuggestionsUiState,
    onEvent: (SuggestionsEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val openedRow = state.openedRow
    val close = { onEvent(SuggestionsEvent.RowClosed) }

    BackHandler(enabled = openedRow != null, onBack = close)

    TachiScaffold(
        modifier = modifier,
        topBar = {
            TachiTopBar(
                navigationIcon = {
                    TachiIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(UiR.string.ui_back),
                        onClick = if (openedRow != null) close else onBack,
                    )
                },
                title = { SuggestionsTitle(title = openedRow?.name, subtitle = state.title) },
            )
        },
    ) { padding ->
        val content = Modifier.fillMaxSize().padding(padding)

        when {
            state.isLoadingRows -> {
                Box(modifier = content, contentAlignment = Alignment.Center) { TachiLoadingIndicator() }
            }

            state.rows.isEmpty() -> {
                Box(modifier = content, contentAlignment = Alignment.Center) {
                    EmptyState(title = stringResource(R.string.suggestions_none))
                }
            }

            openedRow != null -> {
                SuggestionsGrid(row = openedRow, onEvent = onEvent, modifier = content)
            }

            else -> {
                SuggestionsRows(state = state, onEvent = onEvent, modifier = content)
            }
        }
    }
}

@Composable
private fun SuggestionsTitle(
    title: String?,
    subtitle: String,
) {
    Column {
        Text(
            text = title ?: stringResource(R.string.entry_suggestions),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SuggestionsRows(
    state: SuggestionsUiState,
    onEvent: (SuggestionsEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.testTag(SUGGESTIONS_ROWS_TAG),
        contentPadding = PaddingValues(bottom = scaled(ScreenEdge)),
    ) {
        items(state.rows, key = { row -> row.id }) { row ->
            Column(modifier = Modifier.fillMaxWidth().padding(bottom = scaled(8.dp))) {
                RowHeading(row = row, onEvent = onEvent)
                RowBody(row = row, onEvent = onEvent)
            }
        }
    }
}

// J2K's row title is the source or the tracker, under it where its works come from, and an arrow to see them all.
@Composable
private fun RowHeading(
    row: SuggestionsRow,
    onEvent: (SuggestionsEvent) -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = TachiTokens.TouchTarget)
                .padding(start = scaled(ScreenEdge), end = scaled(4.dp)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
            TachiHeadingText(text = row.name)
            Text(
                text =
                    stringResource(
                        if (row.trackerId ==
                            null
                        ) {
                            R.string.suggestions_from_source
                        } else {
                            R.string.suggestions_from_tracker
                        },
                    ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (row.items.isNotEmpty()) {
            TachiIconButton(
                icon = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = stringResource(R.string.suggestions_show_row, row.name),
                onClick = { onEvent(SuggestionsEvent.RowOpened(row.id)) },
            )
        }
    }
}

@Composable
private fun RowBody(
    row: SuggestionsRow,
    onEvent: (SuggestionsEvent) -> Unit,
) {
    when {
        row.status == SuggestionsRow.Status.LOADING -> {
            SuggestionCardsSkeleton(modifier = Modifier.heightIn(min = SuggestionRowHeight))
        }

        row.status == SuggestionsRow.Status.FAILED -> {
            Column(modifier = Modifier.padding(horizontal = scaled(ScreenEdge))) {
                RowMessage(text = stringResource(R.string.entry_suggestions_failed))
                TachiTextButton(
                    onClick = { onEvent(SuggestionsEvent.RowRetried(row.id)) },
                    modifier = Modifier.testTag(SUGGESTIONS_ROW_RETRY_TAG),
                ) {
                    Text(stringResource(UiR.string.ui_retry))
                }
            }
        }

        row.items.isEmpty() -> {
            RowMessage(
                text = stringResource(R.string.suggestions_row_empty),
                modifier = Modifier.padding(horizontal = scaled(ScreenEdge)),
            )
        }

        else -> {
            SuggestionCards(
                cards = SuggestionCardItems(row.items),
                onClick = { item -> onEvent(SuggestionsEvent.Clicked(item)) },
                modifier = Modifier.tachiFadeIn(Unit),
            )
        }
    }
}

@Composable
private fun RowMessage(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

@Composable
private fun SuggestionsGrid(
    row: SuggestionsRow,
    onEvent: (SuggestionsEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = SuggestionCardWidth),
        modifier = modifier.testTag(SUGGESTIONS_GRID_TAG),
        contentPadding = PaddingValues(scaled(ScreenEdge)),
        horizontalArrangement = Arrangement.spacedBy(TachiTokens.GridGap),
        verticalArrangement = Arrangement.spacedBy(TachiTokens.GridGap),
    ) {
        items(row.items, key = { item -> item.id }) { item ->
            SuggestionCard(item = item, onClick = { onEvent(SuggestionsEvent.Clicked(item)) })
        }
    }
}
