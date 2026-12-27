package eu.kanade.tachiyomi.feature.migration.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiButtonPair
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiLinearProgress
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.core.ui.components.TachiPairButton
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.core.ui.components.tachiCardRow
import eu.kanade.tachiyomi.domain.migration.MigrationMode
import eu.kanade.tachiyomi.feature.migration.R
import eu.kanade.tachiyomi.feature.migration.components.BatchMigrationRow
import eu.kanade.tachiyomi.feature.migration.components.counted
import eu.kanade.tachiyomi.feature.migration.state.BatchMigrationEvent
import eu.kanade.tachiyomi.feature.migration.state.BatchMigrationItem
import eu.kanade.tachiyomi.feature.migration.state.BatchMigrationStatus
import eu.kanade.tachiyomi.feature.migration.state.BatchMigrationUiState

const val BATCH_MIGRATION_LIST_TAG = "batch_migration_list"

private val ProgressRoom = 4.dp

/** J2K's migration list: one row per work with its search status and a menu to fix it by hand. */
@Composable
internal fun BatchMigrationReviewPane(
    state: BatchMigrationUiState,
    onEvent: (BatchMigrationEvent) -> Unit,
    contentPadding: PaddingValues,
) {
    Column(modifier = Modifier.padding(contentPadding).fillMaxSize()) {
        // Its room stays when it ends, so the list under it does not jump.
        Box(modifier = Modifier.fillMaxWidth().heightIn(min = ProgressRoom)) {
            if (!state.isSearchFinished) {
                TachiLinearProgress(
                    progress = { state.doneCount.toFloat() / state.items.size },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).testTag(BATCH_MIGRATION_LIST_TAG),
            contentPadding = PaddingValues(vertical = LocalTachiSpacing.current.scaled(8.dp)),
        ) {
            itemsIndexed(
                items = state.items,
                key = { _, item -> "${item.key.sourceId}:${item.key.path}" },
            ) { index, item ->
                BatchMigrationRow(
                    item = item,
                    menu = { RowMenu(item = item, onEvent = onEvent) },
                    modifier =
                        Modifier.tachiCardRow(
                            isFirst = index == 0,
                            isLast = index == state.items.lastIndex,
                        ),
                )
            }
        }

        BatchButtons(state = state, onEvent = onEvent)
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
private fun BatchButtons(
    state: BatchMigrationUiState,
    onEvent: (BatchMigrationEvent) -> Unit,
) {
    val count = state.foundCount

    TachiButtonPair(
        other =
            TachiPairButton(
                label =
                    counted(id = R.plurals.migration_batch_copy, count = count)
                        ?: stringResource(R.string.migration_mode_copy),
                icon = rememberVectorPainter(Icons.Filled.Add),
                isEnabled = state.isApplyAvailable,
                onClick = { onEvent(BatchMigrationEvent.ApplyAllClicked(MigrationMode.COPY)) },
            ),
        main =
            TachiPairButton(
                label =
                    counted(id = R.plurals.migration_batch_move, count = count)
                        ?: stringResource(R.string.migration_mode_move),
                icon = painterResource(R.drawable.ic_swap_horiz_24dp),
                isEnabled = state.isApplyAvailable,
                onClick = { onEvent(BatchMigrationEvent.ApplyAllClicked(MigrationMode.MOVE)) },
            ),
        modifier = Modifier.padding(horizontal = TachiTokens.CardMargin, vertical = scaled(8.dp)),
    )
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
                text = { Text(stringResource(R.string.migration_choose_destination)) },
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
