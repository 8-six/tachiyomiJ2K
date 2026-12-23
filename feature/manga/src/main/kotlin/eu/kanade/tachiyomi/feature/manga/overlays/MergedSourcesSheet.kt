package eu.kanade.tachiyomi.feature.manga.overlays

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.MergedSourceRow
import eu.kanade.tachiyomi.feature.manga.state.MergedSourcesEvent
import eu.kanade.tachiyomi.feature.manga.state.MergedSourcesUiState
import eu.kanade.tachiyomi.feature.manga.state.MergedSourcesViewModel
import kotlinx.coroutines.flow.mapNotNull

const val MERGED_SOURCES_TAG = "merged_sources"

/** J2K's merged sources sheet over a merged work's details; [onRestore] opens the work an unmerge put back. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MergedSourcesSheet(
    viewModel: MergedSourcesViewModel,
    onDismiss: () -> Unit,
    onRestore: (WorkKey) -> Unit,
    onAddSource: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val latestOnRestore by rememberUpdatedState(onRestore)

    LaunchedEffect(viewModel) {
        // A source added since the sheet last showed is read again.
        viewModel.onEvent(MergedSourcesEvent.Opened)
        viewModel.state
            .mapNotNull { current -> current.restoredKey }
            .collect { key ->
                viewModel.onEvent(MergedSourcesEvent.RestoredOpened)
                latestOnRestore(key)
            }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        MergedSourcesContent(state = state, onEvent = viewModel::onEvent, onAddSource = onAddSource)
    }
}

@Composable
fun MergedSourcesContent(
    state: MergedSourcesUiState,
    onEvent: (MergedSourcesEvent) -> Unit,
    modifier: Modifier = Modifier,
    /** Opens the merge search, whose pick joins this merge. */
    onAddSource: () -> Unit = {},
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 16.dp)
                .testTag(MERGED_SOURCES_TAG),
    ) {
        Text(
            text = stringResource(R.string.entry_merged_sources),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
        )

        state.rows.forEachIndexed { index, row ->
            if (index > 0) HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

            MemberRow(
                row = row,
                isFirst = index == 0,
                isLast = index == state.rows.lastIndex,
                isRemovable = state.isRemovable,
                onEvent = onEvent,
            )
        }

        if (!state.isLoading && !state.isRemovable) {
            Text(
                text = stringResource(R.string.entry_merged_last_member),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            )
        }

        FlowRow(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilledTonalButton(onClick = onAddSource) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Text(stringResource(R.string.entry_merged_add), modifier = Modifier.padding(start = 8.dp))
            }

            OutlinedButton(onClick = { onEvent(MergedSourcesEvent.UnmergeAsked) }) {
                Text(stringResource(R.string.entry_merged_unmerge))
            }
        }
    }

    MergedSourcesDialogs(state = state, onEvent = onEvent)
}

@Composable
private fun MemberRow(
    row: MergedSourceRow,
    isFirst: Boolean,
    isLast: Boolean,
    isRemovable: Boolean,
    onEvent: (MergedSourcesEvent) -> Unit,
) {
    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f).padding(start = 8.dp)) {
                Text(
                    text = row.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = row.sourceName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            TachiIconButton(
                icon = Icons.Filled.KeyboardArrowUp,
                contentDescription = stringResource(R.string.entry_merged_move_up, row.sourceName),
                onClick = { onEvent(MergedSourcesEvent.Moved(key = row.key, isUp = true)) },
                enabled = !isFirst,
            )
            TachiIconButton(
                icon = Icons.Filled.KeyboardArrowDown,
                contentDescription = stringResource(R.string.entry_merged_move_down, row.sourceName),
                onClick = { onEvent(MergedSourcesEvent.Moved(key = row.key, isUp = false)) },
                enabled = !isLast,
            )
            TachiIconButton(
                icon = Icons.Filled.Delete,
                contentDescription = stringResource(R.string.entry_merged_remove, row.sourceName),
                onClick = { onEvent(MergedSourcesEvent.RemoveAsked(row.key)) },
                enabled = isRemovable,
            )
        }

        MemberOptions(row = row, onEvent = onEvent)
    }
}

@Composable
private fun MemberOptions(
    row: MergedSourceRow,
    onEvent: (MergedSourcesEvent) -> Unit,
) {
    Column {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = LocalTachiSpacing.current.rowHeight)
                    .selectable(
                        selected = row.isInfo,
                        role = Role.RadioButton,
                        onClick = { onEvent(MergedSourcesEvent.InfoPicked(row.key)) },
                    ),
        ) {
            RadioButton(selected = row.isInfo, onClick = null)
            Text(stringResource(R.string.entry_merged_info), style = MaterialTheme.typography.bodyMedium)
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = LocalTachiSpacing.current.rowHeight)
                    .toggleable(
                        value = row.hasChapterUpdates,
                        role = Role.Switch,
                        onValueChange = { onEvent(MergedSourcesEvent.UpdatesToggled(row.key)) },
                    ),
        ) {
            Text(
                text = stringResource(R.string.entry_merged_updates),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f).padding(start = 8.dp),
            )
            Switch(checked = row.hasChapterUpdates, onCheckedChange = null)
        }
    }
}

@Composable
private fun MergedSourcesDialogs(
    state: MergedSourcesUiState,
    onEvent: (MergedSourcesEvent) -> Unit,
) {
    val dismiss = { onEvent(MergedSourcesEvent.DialogDismissed) }

    state.pendingRemoval?.let { row ->
        ConfirmDialog(
            text = stringResource(R.string.entry_merged_remove_question, row.sourceName),
            confirmLabel = stringResource(R.string.entry_merged_remove_confirm),
            onConfirm = { onEvent(MergedSourcesEvent.RemoveConfirmed) },
            onDismiss = dismiss,
        )
    }

    if (state.isUnmergeAsked) {
        ConfirmDialog(
            text = stringResource(R.string.entry_merged_unmerge_question),
            confirmLabel = stringResource(R.string.entry_merged_unmerge),
            onConfirm = { onEvent(MergedSourcesEvent.UnmergeConfirmed) },
            onDismiss = dismiss,
        )
    }
}

@Composable
private fun ConfirmDialog(
    text: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    TachiAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.entry_merged_sources)) },
        text = { Text(text) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirmLabel) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.entry_edit_cancel)) } },
    )
}

@Preview
@Composable
private fun MergedSourcesContentPreview() {
    TachiTheme(dynamicColor = false) {
        MergedSourcesContent(state = previewState(), onEvent = {})
    }
}

private fun previewState(): MergedSourcesUiState =
    MergedSourcesUiState(
        isLoading = false,
        rows =
            listOf(
                MergedSourceRow(
                    key = WorkKey(sourceId = 1L, path = "/a"),
                    title = "Blue Period",
                    sourceName = "MangaDex",
                    isInfo = true,
                    hasChapterUpdates = true,
                ),
                MergedSourceRow(
                    key = WorkKey(sourceId = 2L, path = "/b"),
                    title = "Blue Period (Official)",
                    sourceName = "Comick",
                    isInfo = false,
                    hasChapterUpdates = false,
                ),
            ),
    )
