package eu.kanade.tachiyomi.feature.recents.components

import androidx.compose.runtime.Immutable

/** The date line under an Updates-style row, which J2K words by where the row stands. */
@Immutable
internal sealed interface UpdatesRowBody {
    /** Updates tab: the upload date, or the fetch date when sorted by fetch. */
    data object UpdateDate : UpdatesRowBody

    /** A new chapter in Recents: when it was fetched and when it was uploaded. */
    data object FetchedAndUpdated : UpdatesRowBody

    /** A new addition in Recents: when the work joined the library. */
    data class Added(
        val at: Long,
    ) : UpdatesRowBody
}
