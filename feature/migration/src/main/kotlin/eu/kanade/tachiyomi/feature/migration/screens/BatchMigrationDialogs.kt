package eu.kanade.tachiyomi.feature.migration.screens

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.domain.migration.MigrationMode
import eu.kanade.tachiyomi.feature.migration.R
import eu.kanade.tachiyomi.feature.migration.components.pluralCount
import eu.kanade.tachiyomi.feature.migration.state.BatchMigrationEvent
import eu.kanade.tachiyomi.feature.migration.state.BatchMigrationUiState
import eu.kanade.tachiyomi.core.ui.R as UiR

@Composable
internal fun BatchMigrationDialogs(
    state: BatchMigrationUiState,
    onEvent: (BatchMigrationEvent) -> Unit,
    onStop: () -> Unit,
) {
    val mode = state.confirmingMode

    if (mode != null) {
        ApplyAllDialog(
            mode = mode,
            count = state.foundCount,
            skipped = state.items.size - state.foundCount,
            onConfirm = { onEvent(BatchMigrationEvent.ApplyConfirmed) },
            onDismiss = { onEvent(BatchMigrationEvent.ConfirmDismissed) },
        )
    }

    if (state.isStopConfirming) {
        TachiAlertDialog(
            onDismissRequest = { onEvent(BatchMigrationEvent.StopDismissed) },
            title = { Text(stringResource(R.string.migration_stop_title)) },
            text = { Text(stringResource(R.string.migration_stop_text)) },
            confirmButton = { TachiTextButton(onClick = onStop) { Text(stringResource(R.string.migration_stop)) } },
            dismissButton = {
                TachiTextButton(onClick = { onEvent(BatchMigrationEvent.StopDismissed) }) {
                    Text(stringResource(UiR.string.ui_cancel))
                }
            },
        )
    }
}

@Composable
private fun ApplyAllDialog(
    mode: MigrationMode,
    count: Int,
    skipped: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val title =
        when (mode) {
            MigrationMode.MOVE -> pluralCount(id = R.plurals.migration_batch_confirm_move, count = count)
            MigrationMode.COPY -> pluralCount(id = R.plurals.migration_batch_confirm_copy, count = count)
        }

    val confirmLabel =
        when (mode) {
            MigrationMode.MOVE -> stringResource(R.string.migration_mode_move)
            MigrationMode.COPY -> stringResource(R.string.migration_mode_copy)
        }

    TachiAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text =
            if (skipped > 0) {
                { Text(pluralCount(id = R.plurals.migration_batch_confirm_skipping, count = skipped)) }
            } else {
                null
            },
        confirmButton = { TachiTextButton(onClick = onConfirm) { Text(confirmLabel) } },
        dismissButton = { TachiTextButton(onClick = onDismiss) { Text(stringResource(UiR.string.ui_cancel)) } },
    )
}
