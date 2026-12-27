package eu.kanade.tachiyomi.feature.migration.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import eu.kanade.tachiyomi.core.ui.components.TachiWorkRow
import eu.kanade.tachiyomi.core.ui.cover.CoverImage
import eu.kanade.tachiyomi.core.ui.cover.sourceCover
import eu.kanade.tachiyomi.feature.migration.R
import eu.kanade.tachiyomi.feature.migration.state.BatchMigrationItem
import eu.kanade.tachiyomi.feature.migration.state.BatchMigrationStatus
import eu.kanade.tachiyomi.feature.migration.state.MigrationCandidateRow

/** One work of the batch: where it is, where it goes and by how many chapters the two differ. */
@Composable
internal fun BatchMigrationRow(
    item: BatchMigrationItem,
    modifier: Modifier = Modifier,
    menu: @Composable () -> Unit,
) {
    TachiWorkRow(
        title = item.title,
        cover = {
            CoverImage(
                model = sourceCover(sourceId = item.key.sourceId, url = item.coverUrl),
                contentDescription = null,
                shape = MaterialTheme.shapes.small,
            )
        },
        supportingContent = { RowDetails(item = item) },
        trailingContent = menu,
        modifier = modifier,
    )
}

@Composable
private fun RowDetails(item: BatchMigrationItem) {
    val status =
        when (item.status) {
            BatchMigrationStatus.WAITING -> R.string.migration_batch_waiting
            BatchMigrationStatus.SEARCHING -> R.string.migration_batch_searching
            BatchMigrationStatus.FOUND -> null
            BatchMigrationStatus.NOT_FOUND -> R.string.migration_batch_not_found
            BatchMigrationStatus.SKIPPED -> R.string.migration_batch_skipped
            BatchMigrationStatus.MISSING -> null
        }

    val destination = item.destination

    when {
        destination != null -> FoundDetails(item = item, destination = destination)
        status != null -> Text(stringResource(R.string.migration_joined, placeText(item), stringResource(status)))
        else -> Text(stringResource(R.string.migration_status_missing))
    }
}

@Composable
private fun FoundDetails(
    item: BatchMigrationItem,
    destination: MigrationCandidateRow,
) {
    val old = placeText(item)
    val new =
        stringResource(
            R.string.migration_batch_place,
            destination.sourceName ?: stringResource(R.string.migration_unknown_source),
            destination.chapterCount,
        )
    val missing = item.chapterCount - destination.chapterCount
    val fewer = counted(id = R.plurals.migration_batch_fewer, count = missing)
    val way = stringResource(R.string.migration_batch_found, old, new)
    val spoken = stringResource(R.string.migration_batch_found_description, old, new)

    Column {
        Text(
            text = fewer?.let { text -> stringResource(R.string.migration_joined, way, text) } ?: way,
            color = if (fewer == null) Color.Unspecified else MaterialTheme.colorScheme.error,
            modifier =
                Modifier.semantics {
                    contentDescription = listOfNotNull(spoken, fewer).joinToString(separator = ", ")
                },
        )

        // A match under another name is the user's to judge.
        if (!destination.title.equals(other = item.title, ignoreCase = true)) {
            Text(text = destination.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@ReadOnlyComposable
@Composable
private fun placeText(item: BatchMigrationItem): String =
    stringResource(
        R.string.migration_batch_place,
        item.sourceName ?: stringResource(R.string.migration_unknown_source),
        item.chapterCount,
    )
