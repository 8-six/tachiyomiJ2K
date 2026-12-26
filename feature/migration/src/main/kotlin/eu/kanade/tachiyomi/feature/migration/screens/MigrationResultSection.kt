package eu.kanade.tachiyomi.feature.migration.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiCardGroups
import eu.kanade.tachiyomi.core.ui.components.TachiFilledButton
import eu.kanade.tachiyomi.core.ui.components.TachiGroupBreak
import eu.kanade.tachiyomi.core.ui.components.TachiSectionTitle
import eu.kanade.tachiyomi.feature.migration.R
import eu.kanade.tachiyomi.feature.migration.state.MigrationApplySummary

@Composable
internal fun MigrationResult(
    summary: MigrationApplySummary,
    onDone: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.padding(contentPadding).fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(vertical = LocalTachiSpacing.current.scaled(8.dp)),
        ) {
            item(key = "title") {
                TachiSectionTitle(
                    title = stringResource(R.string.migration_result_title),
                    isFirst = true,
                )
            }

            item(key = "summary") { ResultSummary(summary = summary) }
        }

        TachiFilledButton(
            onClick = onDone,
            modifier =
                Modifier
                    .padding(LocalTachiSpacing.current.scaled(16.dp))
                    .fillMaxWidth()
                    .heightIn(min = TachiTokens.TouchTarget),
        ) {
            Text(stringResource(R.string.migration_back_to_library))
        }
    }
}

@Composable
private fun ResultSummary(summary: MigrationApplySummary) {
    TachiCardGroups {
        MigrationSummaryRow(stringResource(R.string.migration_result_destination, summary.destinationTitle))
        TachiGroupBreak()
        MigrationSummaryRow(pluralCount(id = R.plurals.migration_result_chapters, count = summary.writtenChapters))
        MigrationSummaryRow(pluralCount(id = R.plurals.migration_result_history, count = summary.writtenHistoryEntries))
        MigrationSummaryRow(pluralCount(id = R.plurals.migration_result_categories, count = summary.linkedCategories))
        MigrationSummaryRow(pluralCount(id = R.plurals.migration_result_tracking, count = summary.writtenTracking))

        if (summary.downloadsReassociated > 0) {
            MigrationSummaryRow(
                pluralCount(id = R.plurals.migration_result_downloads, count = summary.downloadsReassociated),
            )
        }

        if (summary.downloadsFailed > 0) {
            MigrationSummaryRow(
                pluralCount(id = R.plurals.migration_result_downloads_failed, count = summary.downloadsFailed),
            )
        }
    }
}
