package eu.kanade.tachiyomi.feature.migration.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiFilledButton
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiListItem
import eu.kanade.tachiyomi.core.ui.components.TachiLoadingIndicator
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.core.ui.components.TachiOutlinedButton
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.domain.migration.MigrationMode
import eu.kanade.tachiyomi.feature.migration.R
import eu.kanade.tachiyomi.feature.migration.state.BatchMigrationEvent
import eu.kanade.tachiyomi.feature.migration.state.BatchMigrationItem
import eu.kanade.tachiyomi.feature.migration.state.BatchMigrationStatus
import eu.kanade.tachiyomi.feature.migration.state.BatchMigrationUiState

const val BATCH_MIGRATION_LIST_TAG = "batch_migration_list"

/** J2K's migration list: one row per work with its search status and a menu to fix it by hand. */
@Composable
internal fun BatchMigrationReviewPane(
    state: BatchMigrationUiState,
    onEvent: (BatchMigrationEvent) -> Unit,
    contentPadding: PaddingValues,
) {
    Column(modifier = Modifier.padding(contentPadding).fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f).testTag(BATCH_MIGRATION_LIST_TAG),
            contentPadding = PaddingValues(vertical = LocalTachiSpacing.current.scaled(8.dp)),
        ) {
            items(state.items, key = { item -> "${item.key.sourceId}:${item.key.path}" }) { item ->
                BatchMigrationRow(item = item, onEvent = onEvent)
            }
        }

        Row(
            modifier = Modifier.padding(LocalTachiSpacing.current.scaled(16.dp)),
            horizontalArrangement = Arrangement.spacedBy(LocalTachiSpacing.current.scaled(8.dp)),
        ) {
            TachiOutlinedButton(
                onClick = { onEvent(BatchMigrationEvent.ApplyAllClicked(MigrationMode.COPY)) },
                enabled = state.isApplyAvailable,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.migration_copy_all))
            }

            TachiFilledButton(
                onClick = { onEvent(BatchMigrationEvent.ApplyAllClicked(MigrationMode.MOVE)) },
                enabled = state.isApplyAvailable,
                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
            ) {
                Text(stringResource(R.string.migration_migrate_all))
            }
        }
    }

    state.manualSearch?.let { search ->
        val title =
            state.items
                .firstOrNull { item -> item.key == search.item }
                ?.title
                .orEmpty()

        BatchManualSearchSheet(search = search, title = title, onEvent = onEvent)
    }
}

@Composable
private fun BatchMigrationRow(
    item: BatchMigrationItem,
    onEvent: (BatchMigrationEvent) -> Unit,
) {
    TachiListItem(
        supportingContent = {
            Text(
                text = statusText(item),
                color =
                    if (item.status == BatchMigrationStatus.FOUND) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
            )
        },
        overlineContent = item.sourceName?.let { name -> { Text(name) } },
        trailingContent = { RowTrailing(item = item, onEvent = onEvent) },
    ) {
        Text(item.title)
    }
}

@Composable
private fun RowTrailing(
    item: BatchMigrationItem,
    onEvent: (BatchMigrationEvent) -> Unit,
) {
    if (item.status.isPending) {
        Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
            if (item.status == BatchMigrationStatus.SEARCHING) {
                TachiLoadingIndicator(modifier = Modifier.size(24.dp))
            }
        }
    } else {
        RowMenu(item = item, onEvent = onEvent)
    }
}

@Composable
private fun RowMenu(
    item: BatchMigrationItem,
    onEvent: (BatchMigrationEvent) -> Unit,
) {
    var isExpanded by remember { mutableStateOf(false) }
    val pick = { event: BatchMigrationEvent ->
        isExpanded = false
        onEvent(event)
    }

    val isFound = item.status == BatchMigrationStatus.FOUND

    Box {
        TachiTooltip(label = stringResource(R.string.migration_more_actions, item.title)) {
            TachiIconButton(onClick = { isExpanded = true }) {
                Icon(
                    imageVector = Icons.Filled.MoreVert,
                    contentDescription = stringResource(R.string.migration_more_actions, item.title),
                )
            }
        }

        TachiDropdownMenu(expanded = isExpanded, onDismissRequest = { isExpanded = false }) {
            TachiMenuItem(
                text = { Text(stringResource(R.string.migration_search_label)) },
                enabled = item.status != BatchMigrationStatus.MISSING,
                onClick = { pick(BatchMigrationEvent.ManualSearchOpened(item.key)) },
            )
            TachiMenuItem(
                text = { Text(stringResource(R.string.migration_dont_migrate)) },
                enabled = item.status != BatchMigrationStatus.SKIPPED,
                onClick = { pick(BatchMigrationEvent.SkipClicked(item.key)) },
            )
            TachiMenuItem(
                text = { Text(stringResource(R.string.migration_migrate_now)) },
                enabled = isFound,
                onClick = { pick(BatchMigrationEvent.MigrateNowClicked(key = item.key, mode = MigrationMode.MOVE)) },
            )
            TachiMenuItem(
                text = { Text(stringResource(R.string.migration_copy_now)) },
                enabled = isFound,
                onClick = { pick(BatchMigrationEvent.MigrateNowClicked(key = item.key, mode = MigrationMode.COPY)) },
            )
        }
    }
}

@Composable
@ReadOnlyComposable
private fun statusText(item: BatchMigrationItem): String {
    val destination = item.destination

    return when (item.status) {
        BatchMigrationStatus.WAITING -> {
            stringResource(R.string.migration_status_waiting)
        }

        BatchMigrationStatus.SEARCHING -> {
            stringResource(R.string.migration_status_searching)
        }

        BatchMigrationStatus.FOUND -> {
            foundText(
                title = destination?.title.orEmpty(),
                sourceName = destination?.sourceName,
                chapterCount = destination?.chapterCount ?: 0,
            )
        }

        BatchMigrationStatus.NOT_FOUND -> {
            stringResource(R.string.migration_status_not_found)
        }

        BatchMigrationStatus.SKIPPED -> {
            stringResource(R.string.migration_status_skipped)
        }

        BatchMigrationStatus.MISSING -> {
            stringResource(R.string.migration_status_missing)
        }
    }
}

@Composable
@ReadOnlyComposable
private fun foundText(
    title: String,
    sourceName: String?,
    chapterCount: Int,
): String {
    val target = stringResource(R.string.migration_migrating_to, title)
    val chapters = pluralCount(id = R.plurals.migration_candidate_chapters, count = chapterCount)
    val detail =
        sourceName?.let { name -> stringResource(R.string.migration_candidate_supporting, name, chapters) }
            ?: chapters

    return "$target\n$detail"
}
