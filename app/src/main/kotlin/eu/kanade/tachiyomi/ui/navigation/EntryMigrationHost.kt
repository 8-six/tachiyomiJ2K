package eu.kanade.tachiyomi.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.feature.manga.screens.EntryNotice
import eu.kanade.tachiyomi.feature.migration.components.migrationNotice
import eu.kanade.tachiyomi.feature.migration.screens.MigrationReceiptSheet
import eu.kanade.tachiyomi.feature.migration.state.MigrationReceipts
import eu.kanade.tachiyomi.feature.migration.R as MigrationR

/** What the last migration says on the page of the work it made, once. */
@Composable
internal fun rememberMigrationNotice(
    receipts: MigrationReceipts,
    route: EntryRoute,
    onReceiptOpen: () -> Unit,
): EntryNotice? {
    val receipt = remember(receipts, route) { receipts.unreadOf(route.key()) }

    return receipt?.let { shown ->
        EntryNotice(
            text = migrationNotice(shown),
            actionLabel = stringResource(MigrationR.string.migration_see_all),
            onAction = onReceiptOpen,
            onShow = receipts::markRead,
        )
    }
}

/** Everything the migration did, over the page of the work it made. */
@Composable
internal fun MigrationReceiptHost(
    receipts: MigrationReceipts,
    route: EntryRoute,
    onLibraryOpen: () -> Unit,
    onDismiss: () -> Unit,
) {
    // Gone with the process: the sheet that was open has nothing left to show.
    receipts.receiptOf(route.key())?.let { receipt ->
        MigrationReceiptSheet(receipt = receipt, onLibraryOpen = onLibraryOpen, onDismiss = onDismiss)
    }
}
