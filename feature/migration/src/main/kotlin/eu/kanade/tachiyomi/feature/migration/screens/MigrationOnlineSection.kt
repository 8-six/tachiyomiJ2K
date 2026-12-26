package eu.kanade.tachiyomi.feature.migration.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.MaterialTheme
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
import eu.kanade.tachiyomi.core.ui.components.TachiSectionTitle
import eu.kanade.tachiyomi.core.ui.components.tachiCardRow
import eu.kanade.tachiyomi.feature.migration.R
import eu.kanade.tachiyomi.feature.migration.state.MigrationEvent
import eu.kanade.tachiyomi.feature.migration.state.MigrationUiState

internal fun LazyListScope.onlineItems(
    state: MigrationUiState,
    onEvent: (MigrationEvent) -> Unit,
) {
    item(key = "online_heading") { TachiSectionTitle(title = stringResource(R.string.migration_online_heading)) }

    item(key = "query") {
        MigrationQueryField(
            query = state.query,
            onQueryChange = { query -> onEvent(MigrationEvent.QueryChanged(query)) },
            onSearch = { onEvent(MigrationEvent.QuerySubmitted) },
            modifier = Modifier.padding(horizontal = TachiTokens.ListHorizontalMargin),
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
    Column(modifier = modifier.fillMaxWidth()) {
        when {
            state.isSearchingOnline -> {
                LoadingState(label = stringResource(R.string.migration_online_searching))
            }

            state.hasOnlineSearchFailed -> {
                ErrorState(
                    title = stringResource(R.string.migration_online_failed),
                    retryLabel = stringResource(R.string.migration_online_retry),
                    onRetry = { onEvent(MigrationEvent.OnlineSearchRequested) },
                )
            }

            state.onlineCandidates.isEmpty() -> {
                EmptyState(
                    title = stringResource(R.string.migration_online_no_candidates),
                    icon = Icons.Default.Search,
                )
            }

            else -> {
                Column {
                    state.onlineCandidates.forEachIndexed { index, row ->
                        CandidateItem(
                            row = row,
                            selected = state.selectedDestination == row.key,
                            onClick = { onEvent(MigrationEvent.DestinationSelected(row.key)) },
                            modifier =
                                Modifier.tachiCardRow(
                                    isFirst = index == 0,
                                    isLast = index == state.onlineCandidates.lastIndex,
                                ),
                        )
                    }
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
                modifier =
                    Modifier.padding(
                        start = TachiTokens.ListHorizontalMargin * 2,
                        end = TachiTokens.ListHorizontalMargin * 2,
                        top = LocalTachiSpacing.current.scaled(8.dp),
                    ),
            )
        }
    }
}
