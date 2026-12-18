package eu.kanade.tachiyomi.feature.manga.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.domain.WorkKey

/** J2K's suggestions screen: rows that load on their own, and one row opened whole as a grid. */
@Immutable
data class SuggestionsUiState(
    val title: String,
    val rows: List<SuggestionsRow> = emptyList(),
    val isLoadingRows: Boolean = true,
    val openedRowId: String? = null,
    /** A tapped suggestion, stored and ready to open. */
    val openedEntry: WorkKey? = null,
    /** A tapped tracker entry, whose title is searched in every source. */
    val searchedTitle: String? = null,
) {
    val openedRow: SuggestionsRow?
        get() = rows.firstOrNull { row -> row.id == openedRowId }
}
