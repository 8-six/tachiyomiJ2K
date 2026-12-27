package eu.kanade.tachiyomi.feature.browse.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.catalog.CatalogItem

/** What [WorkEditor] waits for the user on. */
@Immutable
data class WorkState(
    /** A work stored and ready to open; the screen navigates once and reports [WorkEvent.Opened]. */
    val opened: WorkKey? = null,
    /** The library work whose removal waits for a confirmation. */
    val removal: CatalogItem? = null,
    val categoryPick: SourceCategoryPick? = null,
    val notice: SourceNotice? = null,
    /** Counts the removals, so each one gets a message of its own with its own time to undo. */
    val removals: Int = 0,
)
