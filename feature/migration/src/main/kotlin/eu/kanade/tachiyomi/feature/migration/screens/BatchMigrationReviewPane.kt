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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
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
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiLinearProgress
import eu.kanade.tachiyomi.core.ui.components.TachiMenuAction
import eu.kanade.tachiyomi.core.ui.components.TachiMenuDivider
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.core.ui.components.tachiCardRow
import eu.kanade.tachiyomi.domain.migration.MigrationMode
import eu.kanade.tachiyomi.feature.migration.R
import eu.kanade.tachiyomi.feature.migration.components.BatchMigrationRow
import eu.kanade.tachiyomi.feature.migration.state.BatchMigrationEvent
import eu.kanade.tachiyomi.feature.migration.state.BatchMigrationItem
import eu.kanade.tachiyomi.feature.migration.state.BatchMigrationStatus
import eu.kanade.tachiyomi.feature.migration.state.BatchMigrationUiState

const val BATCH_MIGRATION_LIST_TAG = "batch_migration_list"

private val ProgressRoom = 4.dp

// The two floating buttons one over the other, as large text puts them, with the space around them.
private val ButtonsRoom = 152.dp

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
            contentPadding = PaddingValues(top = scaled(8.dp), bottom = ButtonsRoom),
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
            TachiMenuAction(
                label = stringResource(R.string.migration_migrate_now),
                icon = painterResource(R.drawable.ic_swap_horiz_24dp),
                isEnabled = isFound,
                onClick = { pick(BatchMigrationEvent.MigrateNowClicked(key = item.key, mode = MigrationMode.MOVE)) },
            )
            TachiMenuAction(
                label = stringResource(R.string.migration_copy_now),
                icon = painterResource(R.drawable.ic_content_copy_24dp),
                isEnabled = isFound,
                onClick = { pick(BatchMigrationEvent.MigrateNowClicked(key = item.key, mode = MigrationMode.COPY)) },
            )
            TachiMenuAction(
                label = stringResource(R.string.migration_choose_destination),
                icon = rememberVectorPainter(Icons.Default.Search),
                isEnabled = item.status != BatchMigrationStatus.MISSING,
                onClick = { pick(BatchMigrationEvent.ManualSearchOpened(item.key)) },
            )
            TachiMenuDivider()
            TachiMenuAction(
                label = stringResource(R.string.migration_dont_migrate),
                icon = rememberVectorPainter(Icons.Default.Close),
                isEnabled = item.status != BatchMigrationStatus.SKIPPED,
                isDestructive = true,
                onClick = { pick(BatchMigrationEvent.SkipClicked(item.key)) },
            )
        }
    }
}
