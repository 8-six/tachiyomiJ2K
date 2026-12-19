package eu.kanade.tachiyomi.feature.recents.screens

import androidx.compose.runtime.Stable

/** A reading row acts as a History row, a new chapter or addition row as an Updates row. */
@Stable
internal data class RecentsListActions(
    val history: HistoryListActions,
    val updates: UpdatesListActions,
    val onLoadMore: () -> Unit,
)
