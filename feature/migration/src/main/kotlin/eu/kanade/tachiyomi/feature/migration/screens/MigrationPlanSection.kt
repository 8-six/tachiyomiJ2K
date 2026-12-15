package eu.kanade.tachiyomi.feature.migration.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.domain.migration.MigrationMode
import eu.kanade.tachiyomi.feature.migration.R
import eu.kanade.tachiyomi.feature.migration.state.MigrationConflictKind
import eu.kanade.tachiyomi.feature.migration.state.MigrationConflictRow
import eu.kanade.tachiyomi.feature.migration.state.MigrationError
import eu.kanade.tachiyomi.feature.migration.state.MigrationEvent
import eu.kanade.tachiyomi.feature.migration.state.MigrationPlanSummary
import eu.kanade.tachiyomi.feature.migration.state.MigrationUiState

@Composable
internal fun PlanSection(
    state: MigrationUiState,
    onEvent: (MigrationEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionTitle(stringResource(R.string.migration_plan_heading))
        val plan = state.plan

        if (state.isPlanning) {
            Text(text = stringResource(R.string.migration_planning), style = MaterialTheme.typography.bodyMedium)
        }

        if (plan != null) {
            PlanDetails(plan = plan)
        }

        val error = state.error

        if (error != null) {
            Text(
                text = migrationErrorMessage(error),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
            )
        }

        if (state.isApplying) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            Text(text = stringResource(R.string.migration_applying), style = MaterialTheme.typography.bodyMedium)
        }

        val confirmLabel =
            when (state.mode) {
                MigrationMode.MOVE -> stringResource(R.string.migration_confirm_move)
                MigrationMode.COPY -> stringResource(R.string.migration_confirm_copy)
            }

        Button(
            onClick = { onEvent(MigrationEvent.ApplyRequested) },
            enabled = plan != null && !state.isPlanning && !state.isApplying,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Text(confirmLabel)
        }
    }
}

@Composable
private fun PlanDetails(
    plan: MigrationPlanSummary,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(pluralCount(id = R.plurals.migration_plan_chapters, count = plan.chapters))
        Text(pluralCount(id = R.plurals.migration_plan_history, count = plan.history))
        Text(pluralCount(id = R.plurals.migration_plan_categories, count = plan.categories.size))
        Text(pluralCount(id = R.plurals.migration_plan_tracking, count = plan.tracking))

        if (plan.downloads > 0) {
            Text(pluralCount(id = R.plurals.migration_plan_downloads, count = plan.downloads))
        }

        if (plan.unmatchedChapters > 0) {
            Text(pluralCount(id = R.plurals.migration_plan_unmatched, count = plan.unmatchedChapters))
        }

        SectionTitle(stringResource(R.string.migration_conflicts_heading))

        if (plan.conflicts.isEmpty()) {
            Text(
                text = stringResource(R.string.migration_no_conflicts),
                style = MaterialTheme.typography.bodyMedium,
            )
        } else {
            for (conflict in plan.conflicts) {
                ConflictRow(conflict = conflict)
            }
        }
    }
}

@Composable
private fun ConflictRow(
    conflict: MigrationConflictRow,
    modifier: Modifier = Modifier,
) {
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

    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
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
