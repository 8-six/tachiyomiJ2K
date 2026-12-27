package eu.kanade.tachiyomi.feature.migration.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.EmptyState
import eu.kanade.tachiyomi.core.ui.components.ErrorState
import eu.kanade.tachiyomi.core.ui.components.LoadingState
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiSectionTitle
import eu.kanade.tachiyomi.core.ui.components.TachiSheetHeader
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.core.ui.components.tachiCardRow
import eu.kanade.tachiyomi.feature.migration.R
import eu.kanade.tachiyomi.feature.migration.components.MigrationCandidateItem
import eu.kanade.tachiyomi.feature.migration.components.MigrationSearchField
import eu.kanade.tachiyomi.feature.migration.components.counted
import eu.kanade.tachiyomi.feature.migration.state.MigrationCandidateRow
import eu.kanade.tachiyomi.feature.migration.state.MigrationEvent
import eu.kanade.tachiyomi.feature.migration.state.MigrationPage
import eu.kanade.tachiyomi.feature.migration.state.MigrationUiState

const val MIGRATION_DESTINATIONS_TAG = "migration_destinations"

/** The works to migrate to: the ones of the library that look alike and what the sources answered. */
@Composable
internal fun MigrationDestinationsPage(
    state: MigrationUiState,
    onEvent: (MigrationEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        TachiSheetHeader(
            title = stringResource(R.string.migration_change_destination),
            edge = TachiTokens.ListHorizontalMargin,
            navigation = { BackToWorks(onEvent = onEvent) },
            actions = {
                TachiTextButton(onClick = { onEvent(MigrationEvent.PageOpened(MigrationPage.SOURCES)) }) {
                    Text(stringResource(R.string.migration_choose_sources))
                }
            },
        )
        MigrationSearchField(
            query = state.query,
            onQueryChange = { query -> onEvent(MigrationEvent.QueryChanged(query)) },
            onSearch = { onEvent(MigrationEvent.QuerySubmitted) },
        )
        LazyColumn(
            modifier = Modifier.weight(1f).testTag(MIGRATION_DESTINATIONS_TAG),
            contentPadding = PaddingValues(vertical = LocalTachiSpacing.current.scaled(8.dp)),
        ) {
            if (state.libraryRows.isNotEmpty()) {
                item(key = "library_heading") {
                    TachiSectionTitle(title = stringResource(R.string.migration_library_heading), isFirst = true)
                }

                candidateItems(group = "library", rows = state.libraryRows, state = state, onEvent = onEvent)
            }

            item(key = "online_heading") {
                TachiSectionTitle(
                    title = stringResource(R.string.migration_found_heading),
                    isFirst = state.libraryRows.isEmpty(),
                )
            }

            candidateItems(group = "online", rows = state.onlineRows, state = state, onEvent = onEvent)
            item(key = "online_status") {
                OnlineStatus(state = state, onRetry = { onEvent(MigrationEvent.QuerySubmitted) })
            }
        }
    }
}

@Composable
internal fun BackToWorks(onEvent: (MigrationEvent) -> Unit) {
    TachiIconButton(
        icon = Icons.AutoMirrored.Filled.ArrowBack,
        contentDescription = stringResource(R.string.migration_back),
        onClick = { onEvent(MigrationEvent.PageOpened(MigrationPage.WORKS)) },
    )
}

private fun LazyListScope.candidateItems(
    group: String,
    rows: List<MigrationCandidateRow>,
    state: MigrationUiState,
    onEvent: (MigrationEvent) -> Unit,
) {
    itemsIndexed(
        items = rows,
        key = { _, row -> "$group:${row.key.sourceId}:${row.key.path}" },
    ) { index, row ->
        MigrationCandidateItem(
            row = row,
            isPicked = state.destination?.key == row.key,
            onClick = { onEvent(MigrationEvent.DestinationSelected(row.key)) },
            modifier = Modifier.tachiCardRow(isFirst = index == 0, isLast = index == rows.lastIndex),
        )
    }
}

@Composable
private fun OnlineStatus(
    state: MigrationUiState,
    onRetry: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        when {
            state.isSearching -> {
                LoadingState(label = stringResource(R.string.migration_online_searching))
            }

            state.hasSearchFailed -> {
                ErrorState(
                    title = stringResource(R.string.migration_online_failed),
                    retryLabel = stringResource(R.string.migration_online_retry),
                    onRetry = onRetry,
                )
            }

            state.onlineRows.isEmpty() -> {
                EmptyState(
                    title = stringResource(R.string.migration_online_no_candidates),
                    icon = Icons.Filled.Search,
                )
            }

            else -> {}
        }

        counted(id = R.plurals.migration_online_failed_sources, count = state.failedSources)?.let { text ->
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = TachiTokens.CardTextMargin, vertical = scaled(8.dp)),
            )
        }
    }
}
