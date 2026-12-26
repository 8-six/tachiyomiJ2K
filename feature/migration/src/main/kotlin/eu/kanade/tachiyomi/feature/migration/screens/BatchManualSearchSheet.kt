package eu.kanade.tachiyomi.feature.migration.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiLinearProgress
import eu.kanade.tachiyomi.core.ui.components.TachiListItem
import eu.kanade.tachiyomi.core.ui.components.TachiModalBottomSheet
import eu.kanade.tachiyomi.core.ui.components.TachiSheetHeader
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
                .padding(
                    horizontal = LocalTachiSpacing.current.scaled(16.dp),
                    vertical = LocalTachiSpacing.current.scaled(8.dp),
                ),
        verticalArrangement = Arrangement.spacedBy(LocalTachiSpacing.current.scaled(8.dp)),
    ) {
        TachiSheetHeader(title = stringResource(R.string.migration_manual_title, title), edge = 0.dp)
        MigrationQueryField(
            query = search.query,
            onQueryChange = { query -> onEvent(BatchMigrationEvent.ManualQueryChanged(query)) },
            onSearch = { onEvent(BatchMigrationEvent.ManualQuerySubmitted) },
        )
        ManualStatus(search = search)

        for (row in search.results) {
            ManualResult(
                row = row,
                isEnabled = !search.isPreparing,
                onClick = { onEvent(BatchMigrationEvent.ManualCandidatePicked(row.key)) },
            )
        }
    }
}

@Composable
private fun ManualStatus(search: BatchManualSearch) {
    when {
        search.isSearching || search.isPreparing -> {
            Column(verticalArrangement = Arrangement.spacedBy(LocalTachiSpacing.current.scaled(8.dp))) {
                TachiLinearProgress(modifier = Modifier.fillMaxWidth())

                if (search.isPreparing) {
                    Text(
                        text = stringResource(R.string.migration_manual_preparing),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }

        search.hasNoChapters -> {
            ErrorText(stringResource(R.string.migration_manual_no_chapters))
        }

        search.hasFailed -> {
            ErrorText(stringResource(R.string.migration_online_failed))
        }

        search.results.isEmpty() -> {
            Text(
                text = stringResource(R.string.migration_online_no_candidates),
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        else -> {}
    }
}

@Composable
private fun ErrorText(text: String) {
    Text(text = text, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
}

@Composable
private fun ManualResult(
    row: MigrationCandidateRow,
    isEnabled: Boolean,
    onClick: () -> Unit,
) {
    val supporting = listOfNotNull(row.author, row.sourceName).joinToString(separator = " · ")

    TachiListItem(
        modifier = Modifier.clickable(enabled = isEnabled, onClick = onClick),
        supportingContent = supporting.takeIf { text -> text.isNotEmpty() }?.let { text -> { Text(text) } },
    ) {
        Text(row.title)
    }
}
