package eu.kanade.tachiyomi.feature.migration.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.EmptyState
import eu.kanade.tachiyomi.core.ui.components.TachiListItem
import eu.kanade.tachiyomi.core.ui.components.TachiSectionTitle
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.core.ui.components.tachiCardRow
import eu.kanade.tachiyomi.core.ui.components.tachiItemColors
import eu.kanade.tachiyomi.feature.migration.R
import eu.kanade.tachiyomi.feature.migration.state.MigrationEvent
import eu.kanade.tachiyomi.feature.migration.state.MigrationOptionsEvent
import eu.kanade.tachiyomi.feature.migration.state.MigrationUiState

internal fun LazyListScope.formHeaderItems(
    state: MigrationUiState,
    onEvent: (MigrationEvent) -> Unit,
) {
    item(key = "source_heading") {
        TachiSectionTitle(
            title = stringResource(R.string.migration_source_heading),
            isFirst = true,
        )
    }

    item(key = "source") {
        TachiListItem(
            colors = tachiItemColors(),
            modifier = Modifier.tachiCardRow(isFirst = true, isLast = true),
        ) {
            Text(state.sourceTitle)
        }
    }

    item(key = "flags_heading") { TachiSectionTitle(stringResource(R.string.migration_flags_heading)) }
    item(key = "flags") {
        Box(
            modifier =
                Modifier
                    .tachiCardRow(isFirst = true, isLast = true)
                    .padding(LocalTachiSpacing.current.scaled(16.dp)),
        ) {
            MigrationFlagChips(
                flags = state.options.values.flags,
                onToggle = { flag ->
                    onEvent(MigrationEvent.Options(MigrationOptionsEvent.FlagToggled(flag)))
                },
            )
        }
    }
}

internal fun LazyListScope.destinationItems(
    state: MigrationUiState,
    onEvent: (MigrationEvent) -> Unit,
) {
    item(key = "destination_heading") {
        TachiSectionTitle(stringResource(R.string.migration_destination_heading))
    }

    if (state.candidates.isEmpty()) {
        item(key = "no_candidates") {
            EmptyState(
                title = stringResource(R.string.migration_no_candidates),
                icon = Icons.Default.Search,
            )
        }
    } else {
        itemsIndexed(
            items = state.candidates,
            key = { _, row -> "${row.key.sourceId}:${row.key.path}" },
        ) { index, row ->
            CandidateItem(
                row = row,
                selected = state.selectedDestination == row.key,
                onClick = { onEvent(MigrationEvent.DestinationSelected(row.key)) },
                modifier =
                    Modifier
                        .animateItem()
                        .tachiCardRow(isFirst = index == 0, isLast = index == state.candidates.lastIndex),
            )
        }
    }
}

internal fun LazyListScope.planItems(
    state: MigrationUiState,
    onEvent: (MigrationEvent) -> Unit,
) {
    if (state.selectedDestination == null) {
        item(key = "destination_hint") {
            EmptyState(title = stringResource(R.string.migration_select_destination))
        }
    } else {
        item(key = "plan") { PlanSection(state = state, onEvent = onEvent) }
    }
}

internal fun LazyListScope.formSkipItem(
    state: MigrationUiState,
    onSkip: () -> Unit,
) {
    item(key = "skip") {
        TachiTextButton(
            onClick = onSkip,
            enabled = !state.isApplying,
            modifier =
                Modifier
                    .padding(horizontal = TachiTokens.ListHorizontalMargin)
                    .fillMaxWidth(),
        ) {
            Text(stringResource(R.string.migration_dont_migrate))
        }
    }
}
