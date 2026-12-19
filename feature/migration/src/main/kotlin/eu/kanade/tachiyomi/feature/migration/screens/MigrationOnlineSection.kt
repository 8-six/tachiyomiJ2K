package eu.kanade.tachiyomi.feature.migration.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.feature.migration.R
import eu.kanade.tachiyomi.feature.migration.state.MigrationEvent
import eu.kanade.tachiyomi.feature.migration.state.MigrationOptionsEvent
import eu.kanade.tachiyomi.feature.migration.state.MigrationUiState

internal fun LazyListScope.onlineItems(
    state: MigrationUiState,
    onEvent: (MigrationEvent) -> Unit,
) {
    item(key = "online_heading") { SectionTitle(stringResource(R.string.migration_online_heading)) }

    if (state.options.sources.isNotEmpty()) {
        item(key = "sources") {
            MigrationSourceChips(
                options = state.options,
                onToggle = { id -> onEvent(MigrationEvent.Options(MigrationOptionsEvent.SourceToggled(id))) },
            )
        }
    }

    item(key = "query") {
        MigrationQueryField(
            query = state.query,
            onQueryChange = { query -> onEvent(MigrationEvent.QueryChanged(query)) },
            onSearch = { onEvent(MigrationEvent.QuerySubmitted) },
        )
    }

    item(key = "online") { OnlineDestinations(state = state, onEvent = onEvent) }
}

@Composable
private fun OnlineDestinations(
    state: MigrationUiState,
    onEvent: (MigrationEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when {
            state.isSearchingOnline -> {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Text(
                    text = stringResource(R.string.migration_online_searching),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            state.hasOnlineSearchFailed -> {
                Text(
                    text = stringResource(R.string.migration_online_failed),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                )

                TextButton(onClick = { onEvent(MigrationEvent.OnlineSearchRequested) }) {
                    Text(stringResource(R.string.migration_online_retry))
                }
            }

            state.onlineCandidates.isEmpty() -> {
                Text(
                    text = stringResource(R.string.migration_online_no_candidates),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            else -> {
                for (row in state.onlineCandidates) {
                    CandidateItem(
                        row = row,
                        selected = state.selectedDestination == row.key,
                        onClick = { onEvent(MigrationEvent.DestinationSelected(row.key)) },
                    )
                }
            }
        }

        if (state.onlineFailedSources > 0) {
            Text(
                text =
                    pluralCount(
                        id = R.plurals.migration_online_failed_sources,
                        count = state.onlineFailedSources,
                    ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
