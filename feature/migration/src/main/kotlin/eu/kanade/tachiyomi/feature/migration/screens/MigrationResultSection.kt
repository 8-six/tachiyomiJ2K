package eu.kanade.tachiyomi.feature.migration.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiFilledButton
import eu.kanade.tachiyomi.feature.migration.R
import eu.kanade.tachiyomi.feature.migration.state.MigrationApplySummary

@Composable
internal fun MigrationResult(
    summary: MigrationApplySummary,
    onDone: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(contentPadding).padding(LocalTachiSpacing.current.scaled(16.dp)).fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(LocalTachiSpacing.current.scaled(8.dp)),
    ) {
        Text(text = stringResource(R.string.migration_result_title), style = MaterialTheme.typography.headlineSmall)
        Text(
            text = stringResource(R.string.migration_result_destination, summary.destinationTitle),
            style = MaterialTheme.typography.bodyLarge,
        )
        Text(pluralCount(id = R.plurals.migration_result_chapters, count = summary.writtenChapters))
        Text(pluralCount(id = R.plurals.migration_result_history, count = summary.writtenHistoryEntries))
        Text(pluralCount(id = R.plurals.migration_result_categories, count = summary.linkedCategories))
        Text(pluralCount(id = R.plurals.migration_result_tracking, count = summary.writtenTracking))

        if (summary.downloadsReassociated > 0) {
            Text(pluralCount(id = R.plurals.migration_result_downloads, count = summary.downloadsReassociated))
        }

        if (summary.downloadsFailed > 0) {
            Text(pluralCount(id = R.plurals.migration_result_downloads_failed, count = summary.downloadsFailed))
        }

        Spacer(modifier = Modifier.weight(1f))
        TachiFilledButton(
            onClick = onDone,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Text(stringResource(R.string.migration_back_to_library))
        }
    }
}
