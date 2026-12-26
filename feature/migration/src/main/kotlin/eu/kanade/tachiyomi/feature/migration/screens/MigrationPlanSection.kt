package eu.kanade.tachiyomi.feature.migration.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.ErrorState
import eu.kanade.tachiyomi.core.ui.components.LoadingState
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiCardGroups
import eu.kanade.tachiyomi.core.ui.components.TachiFilledButton
import eu.kanade.tachiyomi.core.ui.components.TachiGroupTitle
import eu.kanade.tachiyomi.core.ui.components.TachiLinearProgress
import eu.kanade.tachiyomi.core.ui.components.TachiSectionTitle
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.core.ui.components.tachiCardRow
import eu.kanade.tachiyomi.domain.migration.MigrationMode
import eu.kanade.tachiyomi.feature.migration.R
import eu.kanade.tachiyomi.feature.migration.state.MigrationConflictKind
import eu.kanade.tachiyomi.feature.migration.state.MigrationConflictRow
import eu.kanade.tachiyomi.feature.migration.state.MigrationError
import eu.kanade.tachiyomi.feature.migration.state.MigrationEvent
import eu.kanade.tachiyomi.feature.migration.state.MigrationPlanSummary
import eu.kanade.tachiyomi.feature.migration.state.MigrationUiState

private const val UNMATCHED_SHOWN = 5

@Composable
internal fun PlanSection(
    state: MigrationUiState,
    onEvent: (MigrationEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        TachiSectionTitle(stringResource(R.string.migration_plan_heading))

        if (state.isPlanning) {
            LoadingState(label = stringResource(R.string.migration_planning))
        }

        state.plan?.let { plan -> PlanDetails(plan = plan) }

        state.error?.let { error -> ErrorState(title = migrationErrorMessage(error)) }

        if (state.isApplying) {
            ApplyingRow()
        }

        val confirmLabel =
            when (state.mode) {
                MigrationMode.MOVE -> stringResource(R.string.migration_confirm_move)
                MigrationMode.COPY -> stringResource(R.string.migration_confirm_copy)
            }

        TachiFilledButton(
            onClick = { onEvent(MigrationEvent.ConfirmRequested) },
            enabled = state.plan != null && !state.isPlanning && !state.isApplying,
            modifier =
                Modifier
                    .padding(horizontal = TachiTokens.ListHorizontalMargin)
                    .fillMaxWidth()
                    .heightIn(min = TachiTokens.TouchTarget),
        ) {
            Text(confirmLabel)
        }
    }
}

/** Lives outside the list so the dialog stays up when the plan row scrolls away or the screen rotates. */
@Composable
internal fun MigrationConfirmation(
    state: MigrationUiState,
    onEvent: (MigrationEvent) -> Unit,
) {
    val confirmingPlan = state.plan

    if (state.isConfirming && confirmingPlan != null) {
        ConfirmDialog(
            mode = state.mode,
            destinationTitle = confirmingPlan.destinationTitle,
            onConfirm = { onEvent(MigrationEvent.ApplyRequested) },
            onDismiss = { onEvent(MigrationEvent.ConfirmDismissed) },
        )
    }
}

@Composable
private fun ConfirmDialog(
    mode: MigrationMode,
    destinationTitle: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val title =
        when (mode) {
            MigrationMode.MOVE -> stringResource(R.string.migration_confirm_dialog_move, destinationTitle)
            MigrationMode.COPY -> stringResource(R.string.migration_confirm_dialog_copy, destinationTitle)
        }

    val text =
        when (mode) {
            MigrationMode.MOVE -> stringResource(R.string.migration_confirm_dialog_move_text)
            MigrationMode.COPY -> stringResource(R.string.migration_confirm_dialog_copy_text)
        }

    val confirmLabel =
        when (mode) {
            MigrationMode.MOVE -> stringResource(R.string.migration_mode_move)
            MigrationMode.COPY -> stringResource(R.string.migration_mode_copy)
        }

    TachiAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = { TachiTextButton(onClick = onConfirm) { Text(confirmLabel) } },
        dismissButton = { TachiTextButton(onClick = onDismiss) { Text(stringResource(R.string.migration_cancel)) } },
    )
}

@Composable
private fun PlanDetails(
    plan: MigrationPlanSummary,
    modifier: Modifier = Modifier,
) {
    TachiCardGroups(modifier = modifier) {
        MigrationSummaryRow(pluralCount(id = R.plurals.migration_plan_chapters, count = plan.chapters))
        MigrationSummaryRow(pluralCount(id = R.plurals.migration_plan_history, count = plan.history))
        MigrationSummaryRow(pluralCount(id = R.plurals.migration_plan_categories, count = plan.categories.size))
        MigrationSummaryRow(pluralCount(id = R.plurals.migration_plan_tracking, count = plan.tracking))

        if (plan.downloads > 0) {
            MigrationSummaryRow(pluralCount(id = R.plurals.migration_plan_downloads, count = plan.downloads))
        }

        if (plan.unmatchedChapters > 0) {
            MigrationSummaryRow(pluralCount(id = R.plurals.migration_plan_unmatched, count = plan.unmatchedChapters))
        }

        if (plan.unmatchedTitles.isNotEmpty()) {
            UnmatchedTitles(plan = plan)
        }

        TachiGroupTitle(stringResource(R.string.migration_conflicts_heading))

        if (plan.conflicts.isEmpty()) {
            MigrationSummaryRow(
                text = stringResource(R.string.migration_no_conflicts),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        } else {
            for (conflict in plan.conflicts) {
                ConflictRow(conflict = conflict)
            }
        }
    }
}

// Lists the first few unmatched source chapters so the user sees what the destination lacks before applying.
@Composable
private fun UnmatchedTitles(plan: MigrationPlanSummary) {
    val titles = plan.unmatchedTitles

    TachiGroupTitle(stringResource(R.string.migration_unmatched_heading))

    for (title in titles.take(UNMATCHED_SHOWN)) {
        MigrationSummaryRow(
            text = title,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
    }

    if (titles.size > UNMATCHED_SHOWN) {
        MigrationSummaryRow(
            text = pluralCount(id = R.plurals.migration_unmatched_more, count = titles.size - UNMATCHED_SHOWN),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun ConflictRow(conflict: MigrationConflictRow) {
    val text =
        when (conflict.kind) {
            MigrationConflictKind.DUPLICATE_DESTINATION_NUMBER -> {
                pluralStringResource(
                    id = R.plurals.migration_conflict_destination_number,
                    count = conflict.count,
                    formatArgs = arrayOf<Any>(conflict.number.orEmpty(), conflict.count),
                )
            }

            MigrationConflictKind.DUPLICATE_DESTINATION_TITLE -> {
                pluralStringResource(
                    id = R.plurals.migration_conflict_destination_title,
                    count = conflict.count,
                    formatArgs = arrayOf<Any>(conflict.target.orEmpty(), conflict.count),
                )
            }

            MigrationConflictKind.DUPLICATE_SOURCE_NUMBER -> {
                pluralStringResource(
                    id = R.plurals.migration_conflict_source_number,
                    count = conflict.count,
                    formatArgs = arrayOf<Any>(conflict.number.orEmpty(), conflict.count),
                )
            }

            MigrationConflictKind.EXISTING_CHAPTER_STATE -> {
                stringResource(R.string.migration_conflict_existing_chapter, conflict.target.orEmpty())
            }

            MigrationConflictKind.EXISTING_HISTORY -> {
                stringResource(R.string.migration_conflict_existing_history, conflict.target.orEmpty())
            }
        }

    MigrationSummaryRow(
        text = text,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodySmall,
    )
}

@Composable
private fun ApplyingRow() {
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .tachiCardRow(isFirst = true, isLast = true)
                .padding(LocalTachiSpacing.current.scaled(16.dp)),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(LocalTachiSpacing.current.scaled(8.dp))) {
            TachiLinearProgress(modifier = Modifier.fillMaxWidth())
            Text(
                text = stringResource(R.string.migration_applying),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@ReadOnlyComposable
@Composable
private fun migrationErrorMessage(error: MigrationError): String =
    stringResource(
        when (error) {
            MigrationError.FORMAT_MISMATCH -> R.string.migration_error_format_mismatch
            MigrationError.SAME_WORK -> R.string.migration_error_same_work
            MigrationError.ENTRY_MISSING -> R.string.migration_error_entry_missing
            MigrationError.DESTINATION_FETCH_FAILED -> R.string.migration_error_destination_fetch_failed
            MigrationError.APPLY_FAILED -> R.string.migration_error_apply_failed
        },
    )
