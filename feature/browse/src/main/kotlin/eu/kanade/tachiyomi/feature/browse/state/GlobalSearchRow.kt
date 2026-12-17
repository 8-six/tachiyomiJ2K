package eu.kanade.tachiyomi.feature.browse.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.domain.browse.BrowseSource

/** J2K's `GlobalSearchItem`: one source, its answer, and how much of the search's filters it took. */
@Immutable
data class GlobalSearchRow(
    val source: BrowseSource,
    val isPinned: Boolean,
    val status: GlobalSearchRowStatus = GlobalSearchRowStatus.Loading,
    val filterResult: FilterApplyResult? = null,
) {
    val hasResults: Boolean
        get() = status is GlobalSearchRowStatus.Results
}
