package eu.kanade.tachiyomi.feature.library.state

import eu.kanade.tachiyomi.core.domain.WorkKey

// J2K's selection mode over the entries on screen. An entry can sit in more than one section (tags,
// for example), so the selection holds work keys, not rows.
internal fun LibraryUiState.reduceBulk(event: LibraryEvent.BulkEvent): LibraryUiState =
    when (event) {
        is LibraryEvent.EntrySelectionToggled -> {
            val isPicked = event.key !in selectedKeys
            val keys = if (isPicked) selectedKeys + event.key else selectedKeys - event.key

            copy(selectedKeys = keys, selectionAnchor = event.key.takeIf { isPicked })
        }

        is LibraryEvent.EntryRangeSelected -> {
            selectRange(event.key)
        }

        is LibraryEvent.SectionSelectionToggled -> {
            val keys =
                sections
                    .asSequence()
                    .filter { section -> section.key == event.section }
                    .flatMap { section -> section.entries }
                    .map { entry -> entry.key }
                    .toSet()
            val isAllPicked = keys.isNotEmpty() && selectedKeys.containsAll(keys)

            copy(selectedKeys = if (isAllPicked) selectedKeys - keys else selectedKeys + keys)
        }

        LibraryEvent.AllSelected -> {
            copy(selectedKeys = visibleKeys().toSet())
        }

        LibraryEvent.SelectionInverted -> {
            copy(selectedKeys = visibleKeys().toSet() - selectedKeys, selectionAnchor = null)
        }

        LibraryEvent.SelectionCleared -> {
            copy(selectedKeys = emptySet(), selectionAnchor = null)
        }
    }

/** Whether every entry of [section] is picked; the header shows a filled circle then. */
fun LibraryUiState.isSectionSelected(section: LibrarySection): Boolean =
    section.entries.isNotEmpty() && section.entries.all { entry -> entry.key in selectedKeys }

/** Drops picks whose work left the library, so a removed entry never stays counted. */
internal fun LibraryUiState.withLiveSelection(): LibraryUiState {
    val library = content?.entries.takeIf { selectedKeys.isNotEmpty() } ?: return this
    val liveKeys = library.mapTo(HashSet()) { entry -> entry.work.key }
    val kept = selectedKeys.filterTo(LinkedHashSet()) { key -> key in liveKeys }

    return if (kept.size == selectedKeys.size) {
        this
    } else {
        copy(selectedKeys = kept, selectionAnchor = selectionAnchor?.takeIf { anchor -> anchor in kept })
    }
}

private fun LibraryUiState.selectRange(key: WorkKey): LibraryUiState {
    val order = visibleKeys()
    val from = selectionAnchor?.let(order::indexOf) ?: -1
    val to = order.indexOf(key)

    return if (from < 0 || to < 0) {
        copy(selectedKeys = selectedKeys + key, selectionAnchor = key)
    } else {
        val range = order.subList(fromIndex = minOf(a = from, b = to), toIndex = maxOf(a = from, b = to) + 1)

        copy(selectedKeys = selectedKeys + range, selectionAnchor = key)
    }
}

private fun LibraryUiState.visibleKeys(): List<WorkKey> =
    sections
        .asSequence()
        .flatMap { section -> section.entries }
        .map { entry -> entry.key }
        .distinct()
        .toList()
