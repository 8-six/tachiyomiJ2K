package eu.kanade.tachiyomi.feature.browse.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.domain.browse.SourcesFilterGroup
import eu.kanade.tachiyomi.domain.browse.SourcesSort

@Immutable
data class SourcesFilterUiState(
    val isLoading: Boolean = true,
    val groups: List<SourcesFilterGroup> = emptyList(),
    val sort: SourcesSort = SourcesSort.ALPHA,
    val query: String = "",
    /** The last enable or disable all, until its snackbar is shown. */
    val notice: SourcesToggleNotice? = null,
)

fun SourcesFilterUiState.reduce(event: SourcesFilterEvent): SourcesFilterUiState =
    when (event) {
        is SourcesFilterEvent.QueryChanged -> copy(query = event.query)

        SourcesFilterEvent.NoticeShown -> copy(notice = null)

        is SourcesFilterEvent.LanguageToggled,
        is SourcesFilterEvent.LanguageSourcesToggled,
        is SourcesFilterEvent.SourceToggled,
        is SourcesFilterEvent.SortSelected,
        is SourcesFilterEvent.AllToggled,
        -> this
    }
