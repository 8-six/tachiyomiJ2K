package eu.kanade.tachiyomi.feature.migration.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.domain.migration.MigrationMode
import eu.kanade.tachiyomi.feature.migration.R
import eu.kanade.tachiyomi.feature.migration.state.MigrationReceipt

/** The two lines the new work's page announces the migration with. */
@ReadOnlyComposable
@Composable
fun migrationNotice(receipt: MigrationReceipt): String {
    val name = receipt.destination.sourceName
    val title =
        when (receipt.mode) {
            MigrationMode.MOVE -> {
                name?.let { source -> stringResource(R.string.migration_notice_moved, source) }
                    ?: stringResource(R.string.migration_notice_moved_unknown)
            }

            MigrationMode.COPY -> {
                name?.let { source -> stringResource(R.string.migration_notice_copied, source) }
                    ?: stringResource(R.string.migration_notice_copied_unknown)
            }
        }

    val carried = receipt.readCount + receipt.tracking
    val parts =
        listOf(
            counted(id = R.plurals.migration_count_read, count = receipt.readCount),
            counted(id = R.plurals.migration_count_trackers, count = receipt.tracking),
        ).joined(textLocale)

    return when (carried) {
        0 -> title
        1 -> title + "\n" + stringResource(R.string.migration_came_along_one, parts)
        else -> title + "\n" + stringResource(R.string.migration_came_along, parts)
    }
}
