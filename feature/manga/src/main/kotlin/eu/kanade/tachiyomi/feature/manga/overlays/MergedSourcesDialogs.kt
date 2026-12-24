package eu.kanade.tachiyomi.feature.manga.overlays

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiCheckRow
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.MergedSourcesEvent
import eu.kanade.tachiyomi.feature.manga.state.MergedSourcesUiState

/** What the merged sources sheet asks before a source leaves the merge or the merge ends. */
@Composable
internal fun MergedSourcesDialogs(
    state: MergedSourcesUiState,
    onEvent: (MergedSourcesEvent) -> Unit,
) {
    val dismiss = { onEvent(MergedSourcesEvent.DialogDismissed) }

    state.pendingRemoval?.let { row ->
        TachiAlertDialog(
            onDismissRequest = dismiss,
            title = { Text(stringResource(R.string.entry_merged_remove_question, row.sourceName)) },
            text = { Text(stringResource(R.string.entry_merged_remove_message)) },
            confirmButton = {
                TachiTextButton(onClick = { onEvent(MergedSourcesEvent.RemoveConfirmed) }) {
                    Text(stringResource(R.string.entry_merged_remove))
                }
            },
            dismissButton = { CancelButton(onClick = dismiss) },
        )
    }

    if (state.isUnmergeAsked) {
        UnmergeDialog(hasOthers = state.isRemovable, onEvent = onEvent, onDismiss = dismiss)
    }
}

@Composable
private fun UnmergeDialog(
    hasOthers: Boolean,
    onEvent: (MergedSourcesEvent) -> Unit,
    onDismiss: () -> Unit,
) {
    var isKeepingAll by rememberSaveable { mutableStateOf(false) }

    TachiAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.entry_merged_unmerge_question)) },
        text = {
            Column {
                Text(stringResource(R.string.entry_merged_unmerge_message))

                if (hasOthers) {
                    TachiCheckRow(
                        isChecked = isKeepingAll,
                        onCheckedChange = { isChecked -> isKeepingAll = isChecked },
                        modifier = Modifier.padding(top = 8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.entry_merged_unmerge_all),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TachiTextButton(onClick = { onEvent(MergedSourcesEvent.UnmergeConfirmed(isKeepingAll)) }) {
                Text(stringResource(R.string.entry_merged_unmerge))
            }
        },
        dismissButton = { CancelButton(onClick = onDismiss) },
    )
}

@Composable
private fun CancelButton(onClick: () -> Unit) {
    TachiTextButton(onClick = onClick) { Text(stringResource(R.string.entry_edit_cancel)) }
}
