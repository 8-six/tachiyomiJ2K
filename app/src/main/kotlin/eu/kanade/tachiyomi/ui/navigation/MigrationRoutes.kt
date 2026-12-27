package eu.kanade.tachiyomi.ui.navigation

import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.migration.MigrationMode
import eu.kanade.tachiyomi.feature.migration.state.MigrationReceipt

/** One picked work opens J2K's single migration; several open the batch list. */
internal fun migrationRouteFor(keys: List<WorkKey>): NavKey? =
    when (keys.size) {
        0 -> null
        1 -> keys.single().let { key -> MigrationRoute(sourceId = key.sourceId, path = key.path) }
        else -> BatchMigrationRoute.forWorks(keys)
    }

/** Closes the migration sheet on the work's new page, which takes the place of the page of a work that moved. */
internal fun NavBackStack<NavKey>.openMigrated(receipt: MigrationReceipt) {
    val destination = receipt.destination
    val isMoved = receipt.mode == MigrationMode.MOVE

    if (lastOrNull() is MigrationRoute) removeLastOrNull()

    val isSourceShown = lastOrNull()?.isFor(receipt.source.key) == true
    val isDestinationUnder = getOrNull(lastIndex - 1)?.isFor(destination.key) == true

    if (isSourceShown && (isMoved || isDestinationUnder)) removeLastOrNull()

    if (lastOrNull()?.isFor(destination.key) != true) {
        add(
            EntryRoute(
                sourceId = destination.key.sourceId,
                path = destination.key.path,
                title = destination.title,
                coverUrl = destination.coverUrl,
                isFavorite = true,
            ),
        )
    }
}

/** Back to the library the migration was started from, or on to it from any other tab. */
internal fun NavBackStack<NavKey>.openLibrary(kind: MediaKind) {
    while (size > 1 && !last().isLibrary()) removeLastOrNull()

    if (lastOrNull()?.isLibrary() != true) this[0] = LibraryRoute(kind = kind)
}

private fun NavKey.isLibrary(): Boolean = this is LibraryRoute || this is FilteredLibraryRoute
