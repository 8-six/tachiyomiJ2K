package eu.kanade.tachiyomi.feature.browse.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.domain.catalog.CatalogEntry
import eu.kanade.tachiyomi.domain.catalog.CatalogWebIssue

/** Where one source's row of a global search stands. */
@Immutable
sealed interface GlobalSearchRowStatus {
    data object Loading : GlobalSearchRowStatus

    /** The covers of the row; [arrival] orders the rows with results by when they came, as J2K's `loadTime`. */
    data class Results(
        val entries: List<CatalogEntry>,
        val arrival: Int,
    ) : GlobalSearchRowStatus

    data object Empty : GlobalSearchRowStatus

    /** A search with filters only that this source could take none of. */
    data object Skipped : GlobalSearchRowStatus

    data class Failed(
        val message: String,
        val webIssue: CatalogWebIssue? = null,
    ) : GlobalSearchRowStatus
}
