package eu.kanade.tachiyomi.feature.migration.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.domain.migration.MigrationMode
import eu.kanade.tachiyomi.feature.migration.R
import eu.kanade.tachiyomi.feature.migration.components.counted
import eu.kanade.tachiyomi.feature.migration.components.joined
import eu.kanade.tachiyomi.feature.migration.components.sourceLabel
import eu.kanade.tachiyomi.feature.migration.components.textLocale
import eu.kanade.tachiyomi.feature.migration.components.unmatchedNames
import eu.kanade.tachiyomi.feature.migration.state.MigrationEvent
import eu.kanade.tachiyomi.feature.migration.state.MigrationPlanSummary
import eu.kanade.tachiyomi.feature.migration.state.MigrationUiState
import eu.kanade.tachiyomi.core.ui.R as UiR

/** Asks before the work moves or is copied, and says what comes along and what does not. */
@Composable
internal fun MigrationConfirmDialog(
    state: MigrationUiState,
    onEvent: (MigrationEvent) -> Unit,
) {
    val mode = state.confirming
    val plan = state.plan
    val destination = state.destination

    if (mode == null || plan == null || destination == null) return

    val title =
        when (mode) {
            MigrationMode.MOVE -> R.string.migration_confirm_dialog_move
            MigrationMode.COPY -> R.string.migration_confirm_dialog_copy
        }

    val confirm =
        when (mode) {
            MigrationMode.MOVE -> R.string.migration_mode_move
            MigrationMode.COPY -> R.string.migration_mode_copy
        }

    TachiAlertDialog(
        onDismissRequest = { onEvent(MigrationEvent.ConfirmDismissed) },
        title = { Text(stringResource(title, sourceLabel(destination))) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(scaled(12.dp)),
            ) {
                Text(carriedText(plan))

                if (mode == MigrationMode.COPY) {
                    state.work?.let { work ->
                        Text(stringResource(R.string.migration_confirm_stays, sourceLabel(work)))
                    }
                }

                if (plan.unmatched.isNotEmpty()) {
                    Text(
                        pluralStringResource(
                            id = R.plurals.migration_confirm_unmatched,
                            count = plan.unmatched.size,
                            formatArgs = arrayOf<Any>(plan.unmatched.size, unmatchedNames(plan)),
                        ),
                    )
                }

                if (mode == MigrationMode.MOVE) {
                    counted(id = R.plurals.migration_confirm_left, count = plan.downloadsLeft)?.let { text ->
                        Text(text)
                    }
                }
            }
        },
        confirmButton = {
            TachiTextButton(onClick = { onEvent(MigrationEvent.ApplyRequested) }) { Text(stringResource(confirm)) }
        },
        dismissButton = {
            TachiTextButton(onClick = { onEvent(MigrationEvent.ConfirmDismissed) }) {
                Text(stringResource(UiR.string.ui_cancel))
            }
        },
    )
}

@ReadOnlyComposable
@Composable
private fun carriedText(plan: MigrationPlanSummary): String {
    val total = plan.run { readCount + history + categories + tracking + downloads }
    val parts =
        listOf(
            counted(id = R.plurals.migration_count_read, count = plan.readCount),
            counted(id = R.plurals.migration_count_history, count = plan.history),
            counted(id = R.plurals.migration_count_categories, count = plan.categories),
            counted(id = R.plurals.migration_count_trackers, count = plan.tracking),
            counted(id = R.plurals.migration_count_downloads, count = plan.downloads),
        ).joined(textLocale)

    return when (total) {
        0 -> stringResource(R.string.migration_nothing_along)
        1 -> stringResource(R.string.migration_goes_along, parts)
        else -> stringResource(R.string.migration_go_along, parts)
    }
}
