package eu.kanade.tachiyomi.feature.browse.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.catalog.CatalogEntry

/** The results picked on a source's page, by the same rules as the library's selection. */
@Immutable
data class SourceSelection(
    val keys: Set<WorkKey> = emptySet(),
    /** The result picked last, where a long press on another one starts its range. */
    val anchor: WorkKey? = null,
)

/** The picked results that are still on the page; there is a selection while it has any. */
val SourceUiState.picks: List<CatalogEntry>
    get() =
        if (selection.keys.isEmpty()) {
            emptyList()
        } else {
            entries.filter { entry -> entry.item.key in selection.keys }
        }

val SourceUiState.isSelecting: Boolean
    get() = picks.isNotEmpty()

internal fun SourceUiState.reducePicks(event: SourceEvent.Picks): SourceUiState =
    when (event) {
        SourceEvent.AllSelected -> {
            copy(selection = selection.copy(keys = shownKeys()))
        }

        SourceEvent.SelectionInverted -> {
            copy(selection = SourceSelection(keys = shownKeys() - selection.keys))
        }

        SourceEvent.NewSelected -> {
            val keys = entries.filterNot { entry -> entry.isInLibrary }.mapTo(LinkedHashSet()) { it.item.key }

            // With none to pick the picks stay, or the selection would end.
            if (keys.isEmpty()) this else copy(selection = SourceSelection(keys = keys))
        }

        SourceEvent.SelectionCleared -> {
            copy(selection = SourceSelection())
        }

        SourceEvent.ShareHandled -> {
            copy(shareText = null)
        }
    }

/** A press during a selection: picks [key], or lets it go. */
internal fun SourceUiState.toggled(key: WorkKey): SourceUiState {
    val isPicked = key !in selection.keys
    val keys = if (isPicked) selection.keys + key else selection.keys - key

    return copy(selection = SourceSelection(keys = keys, anchor = key.takeIf { isPicked }))
}

/** A long press: starts the selection, or picks everything between the last pick and [key]. */
internal fun SourceUiState.pickedUpTo(key: WorkKey): SourceUiState {
    val order = entries.map { entry -> entry.item.key }
    val start = if (isSelecting) order.indexOf(selection.anchor) else -1
    val end = order.indexOf(key)
    val range =
        if (start >= 0 && end >= 0) order.slice(minOf(a = start, b = end)..maxOf(a = start, b = end)) else listOf(key)
    val kept = if (isSelecting) selection.keys else emptySet()

    return copy(selection = SourceSelection(keys = kept + range, anchor = key), isHistoryOpen = false)
}

private fun SourceUiState.shownKeys(): Set<WorkKey> = entries.mapTo(LinkedHashSet()) { entry -> entry.item.key }
