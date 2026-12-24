package eu.kanade.tachiyomi.feature.migration.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiFilledButton
import eu.kanade.tachiyomi.core.ui.components.TachiListItem
import eu.kanade.tachiyomi.feature.migration.R
import eu.kanade.tachiyomi.feature.migration.state.BatchMigrationOutcomeKind
import eu.kanade.tachiyomi.feature.migration.state.BatchMigrationReportRow
import eu.kanade.tachiyomi.feature.migration.state.BatchMigrationReportSummary

const val BATCH_MIGRATION_REPORT_TAG = "batch_migration_report"

/** The final report: totals for the whole batch, then what happened to each work. */
@Composable
internal fun BatchMigrationReportPane(
    report: BatchMigrationReportSummary,
    onDone: () -> Unit,
    contentPadding: PaddingValues,
) {
    Column(modifier = Modifier.padding(contentPadding).fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f).testTag(BATCH_MIGRATION_REPORT_TAG),
            contentPadding = PaddingValues(LocalTachiSpacing.current.scaled(16.dp)),
            verticalArrangement = Arrangement.spacedBy(LocalTachiSpacing.current.scaled(4.dp)),
        ) {
            item(key = "title") {
                Text(
                    text = stringResource(R.string.migration_report_title),
                    style = MaterialTheme.typography.headlineSmall,
                )
            }

            item(key = "totals") { ReportTotals(report = report) }

            itemsIndexed(report.rows, key = { index, _ -> index }) { _, row ->
                ReportRow(row = row)
            }
        }

        TachiFilledButton(
            onClick = onDone,
            modifier = Modifier.padding(LocalTachiSpacing.current.scaled(16.dp)).fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Text(stringResource(R.string.migration_back_to_library))
        }
    }
}

@Composable
private fun ReportTotals(report: BatchMigrationReportSummary) {
    val totals = report.totals

    Column(
        modifier = Modifier.padding(vertical = LocalTachiSpacing.current.scaled(8.dp)),
        verticalArrangement = Arrangement.spacedBy(LocalTachiSpacing.current.scaled(4.dp)),
    ) {
        Text(pluralCount(id = R.plurals.migration_report_migrated, count = report.migrated))

        if (report.skipped > 0) {
            Text(pluralCount(id = R.plurals.migration_report_skipped, count = report.skipped))
        }

        if (report.failed > 0) {
            Text(
                text = pluralCount(id = R.plurals.migration_report_failed, count = report.failed),
                color = MaterialTheme.colorScheme.error,
            )
        }

        Text(pluralCount(id = R.plurals.migration_result_chapters, count = totals.writtenChapters))
        Text(pluralCount(id = R.plurals.migration_result_history, count = totals.writtenHistoryEntries))
        Text(pluralCount(id = R.plurals.migration_result_categories, count = totals.linkedCategories))
        Text(pluralCount(id = R.plurals.migration_result_tracking, count = totals.writtenTracking))

        if (totals.downloadsReassociated > 0) {
            Text(pluralCount(id = R.plurals.migration_result_downloads, count = totals.downloadsReassociated))
        }

        if (totals.downloadsFailed > 0) {
            Text(pluralCount(id = R.plurals.migration_result_downloads_failed, count = totals.downloadsFailed))
        }
    }
}

@Composable
private fun ReportRow(row: BatchMigrationReportRow) {
    val destination = row.destinationTitle.orEmpty()
    val text =
        when (row.outcome) {
            BatchMigrationOutcomeKind.MIGRATED -> stringResource(R.string.migration_outcome_migrated, destination)
            BatchMigrationOutcomeKind.COPIED -> stringResource(R.string.migration_outcome_copied, destination)
            BatchMigrationOutcomeKind.SKIPPED -> stringResource(R.string.migration_outcome_skipped)
            BatchMigrationOutcomeKind.NOT_FOUND -> stringResource(R.string.migration_status_not_found)
            BatchMigrationOutcomeKind.FAILED -> stringResource(R.string.migration_outcome_failed)
        }

    val color =
        if (row.outcome == BatchMigrationOutcomeKind.FAILED) {
            MaterialTheme.colorScheme.error
        } else {
            Color.Unspecified
        }

    TachiListItem(supportingContent = { Text(text = text, color = color) }) {
        Text(row.title)
    }
}
