package eu.kanade.tachiyomi.feature.browse.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.domain.browse.BrowseGrouping
import eu.kanade.tachiyomi.domain.browse.BrowseSourceGroup
import eu.kanade.tachiyomi.domain.browse.SourceContentType

@Immutable
data class BrowseUiState(
    val isLoading: Boolean = true,
    val hasError: Boolean = false,
    val groups: List<BrowseSourceGroup> = emptyList(),
    val isShowingContentTypeFilter: Boolean = false,
    val contentType: SourceContentType = SourceContentType.ALL,
    val query: String = "",
    /** Kept for this screen only: J2K had no repository grouping to store. */
    val grouping: BrowseGrouping = BrowseGrouping.LANGUAGE,
    val enabledLanguages: Set<String> = emptySet(),
    val icons: Map<Long, String> = emptyMap(),
    /** J2K's `browse_source_category`: the category that limits the list. */
    val category: SourceCategoryState = SourceCategoryState(),
)

/** The events that only change what this screen holds; the others write preferences. */
fun BrowseUiState.reduce(event: BrowseEvent): BrowseUiState =
    when (event) {
        is BrowseEvent.QueryChanged -> {
            copy(query = event.query)
        }

        BrowseEvent.GroupingToggled -> {
            copy(
                grouping =
                    when (grouping) {
                        BrowseGrouping.LANGUAGE -> BrowseGrouping.REPOSITORY
                        BrowseGrouping.REPOSITORY -> BrowseGrouping.LANGUAGE
                    },
            )
        }

        BrowseEvent.Retried -> {
            copy(isLoading = true, hasError = false)
        }

        is BrowseEvent.ContentTypeSelected,
        is BrowseEvent.PinToggled,
        is BrowseEvent.SourceHidden,
        is BrowseEvent.SourceUnhidden,
        is BrowseEvent.SourceOpened,
        is BrowseEvent.Category,
        -> {
            this
        }
    }
