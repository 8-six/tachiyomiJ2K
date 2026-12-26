package eu.kanade.tachiyomi.feature.migration.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.EmptyState
import eu.kanade.tachiyomi.core.ui.components.ErrorState
import eu.kanade.tachiyomi.core.ui.components.LoadingState
import eu.kanade.tachiyomi.core.ui.components.TachiListItem
import eu.kanade.tachiyomi.core.ui.components.TachiModalBottomSheet
import eu.kanade.tachiyomi.core.ui.components.TachiSheetHeader
import eu.kanade.tachiyomi.core.ui.components.tachiCardRow
import eu.kanade.tachiyomi.core.ui.components.tachiItemColors
import eu.kanade.tachiyomi.feature.migration.R
import eu.kanade.tachiyomi.feature.migration.state.BatchManualSearch
import eu.kanade.tachiyomi.feature.migration.state.BatchMigrationEvent
import eu.kanade.tachiyomi.feature.migration.state.MigrationCandidateRow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BatchManualSearchSheet(
    search: BatchManualSearch,
    title: String,
    onEvent: (BatchMigrationEvent) -> Unit,
) {
    TachiModalBottomSheet(onDismissRequest = { onEvent(BatchMigrationEvent.ManualSearchDismissed) }) {
        BatchManualSearchContent(search = search, title = title, onEvent = onEvent)
    }
}

/** J2K's "Search manually" for one row: a query over the picked sources; a pick needs chapters to be used. */
@Composable
internal fun BatchManualSearchContent(
    search: BatchManualSearch,
    title: String,
    onEvent: (BatchMigrationEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(vertical = LocalTachiSpacing.current.scaled(8.dp)),
        verticalArrangement = Arrangement.spacedBy(LocalTachiSpacing.current.scaled(8.dp)),
    ) {
        TachiSheetHeader(
            title = stringResource(R.string.migration_manual_title, title),
            edge = TachiTokens.ListHorizontalMargin * 2,
        )
        MigrationQueryField(
            query = search.query,
            onQueryChange = { query -> onEvent(BatchMigrationEvent.ManualQueryChanged(query)) },
            onSearch = { onEvent(BatchMigrationEvent.ManualQuerySubmitted) },
            modifier = Modifier.padding(horizontal = TachiTokens.ListHorizontalMargin),
        )
        ManualStatus(
            search = search,
            onRetry = { onEvent(BatchMigrationEvent.ManualQuerySubmitted) },
        )

        if (search.results.isNotEmpty()) {
            Column {
                search.results.forEachIndexed { index, row ->
                    ManualResult(
                        row = row,
                        isEnabled = !search.isPreparing,
                        onClick = { onEvent(BatchMigrationEvent.ManualCandidatePicked(row.key)) },
                        modifier =
                            Modifier.tachiCardRow(
                                isFirst = index == 0,
                                isLast = index == search.results.lastIndex,
                            ),
                    )
                }
            }
        }
    }
}

@Composable
private fun ManualStatus(
    search: BatchManualSearch,
    onRetry: () -> Unit,
) {
    when {
        search.isSearching || search.isPreparing -> {
            val label =
                stringResource(
                    if (search.isPreparing) {
                        R.string.migration_manual_preparing
                    } else {
                        R.string.migration_status_searching
                    },
                )

            LoadingState(label = label)
        }

        search.hasNoChapters -> {
            ErrorState(title = stringResource(R.string.migration_manual_no_chapters))
        }

        search.hasFailed -> {
            ErrorState(
                title = stringResource(R.string.migration_online_failed),
                retryLabel = stringResource(R.string.migration_online_retry),
                onRetry = onRetry,
            )
        }

        search.results.isEmpty() -> {
            EmptyState(
                title = stringResource(R.string.migration_online_no_candidates),
                icon = Icons.Default.Search,
            )
        }

        else -> {}
    }
}

@Composable
private fun ManualResult(
    row: MigrationCandidateRow,
    isEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val supporting = listOfNotNull(row.author, row.sourceName).joinToString(separator = " · ")

    TachiListItem(
        colors = tachiItemColors(),
        modifier = modifier.clickable(enabled = isEnabled, onClick = onClick),
        supportingContent = supporting.takeIf { text -> text.isNotEmpty() }?.let { text -> { Text(text) } },
    ) {
        Text(row.title)
    }
}
