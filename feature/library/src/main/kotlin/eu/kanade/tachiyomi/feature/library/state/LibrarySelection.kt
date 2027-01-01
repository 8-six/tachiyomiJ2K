package eu.kanade.tachiyomi.feature.library.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.LibraryEntry
import eu.kanade.tachiyomi.domain.library.LibrarySource
import kotlin.math.abs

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

        LibraryEvent.UnreadSelected -> {
            picking { entry -> entry.unreadCount > 0 }
        }

        LibraryEvent.NovelsSelected -> {
            picking { entry -> entry.kind == MediaKind.NOVEL }
        }

        LibraryEvent.SelectionCleared -> {
            copy(selectedKeys = emptySet(), selectionAnchor = null)
        }
    }

/** Whether every entry of [section] is picked; the header shows a filled circle then. */
fun LibraryUiState.isSectionSelected(section: LibrarySection): Boolean =
    section.entries.isNotEmpty() && section.entries.all { entry -> entry.key in selectedKeys }

/** What the picks still allow, which decides what each button of the selection bar does. */
@Immutable
data class LibraryPickStatus(
    val hasUnread: Boolean = false,
    val hasRead: Boolean = false,
    /** Chapters of online works that are not on the device. */
    val hasMissing: Boolean = false,
    val hasDownloads: Boolean = false,
)

val LibraryUiState.pickStatus: LibraryPickStatus
    get() {
        val picked = selectedEntries()
        val online = picked.filterNot { entry -> entry.details.source.isLocal }

        return LibraryPickStatus(
            hasUnread = picked.any { entry -> entry.unreadCount > 0 },
            hasRead = picked.any { entry -> entry.hasRead },
            hasMissing = online.any { entry -> entry.details.activity.downloadedChapters < entry.totalChapters },
            hasDownloads = online.any { entry -> entry.details.activity.downloadedChapters > 0 },
        )
    }

/** J2K's selection "Edit": every picked work is online, since a local work keeps its details in its files. */
val LibraryUiState.isBulkEditable: Boolean
    get() = selectedKeys.isNotEmpty() && selectedSources().none { source -> source.isLocal }

/** J2K's selection "Share": at least one picked work has a source that can give its web address. */
val LibraryUiState.isShareable: Boolean
    get() = selectedSources().any { source -> !source.isLocal }

/** The picked works that are not local, in the order they were picked, for "Share". */
internal fun LibraryUiState.onlineSelectedKeys(): List<WorkKey> {
    val local = selectedEntries().filter { entry -> entry.details.source.isLocal }.mapTo(HashSet()) { it.work.key }

    return selectedKeys.filter { key -> key !in local }
}

/** Each picked work's source name by source id, which tells a series type apart as the library shows it. */
internal fun LibraryUiState.selectedSourceNames(): Map<Long, String> =
    selectedEntries().associate { entry -> entry.work.key.sourceId to entry.details.source.name }

private fun LibraryUiState.selectedSources(): List<LibrarySource> =
    selectedEntries().map { entry -> entry.details.source }

private fun LibraryUiState.selectedEntries(): List<LibraryEntry> =
    content?.entries.orEmpty().filter { entry -> entry.work.key in selectedKeys }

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
    val order =
        sections.filterNot { section -> section.isCollapsed }.flatMap { section -> section.entries.map { it.key } }

    val ends = order.indices.filter { index -> order[index] == key }
    // A work in several groups is there more than once: the range is the shortest one between the two.
    val range =
        order.indices
            .filter { index -> order[index] == selectionAnchor }
            .flatMap { start -> ends.map { end -> start to end } }
            .minByOrNull { (start, end) -> abs(start - end) }
            ?.let { (start, end) -> order.slice(minOf(a = start, b = end)..maxOf(a = start, b = end)) }

    return copy(selectedKeys = selectedKeys + (range ?: listOf(key)), selectionAnchor = key)
}

// With none to pick the picks stay, or the selection would end.
private fun LibraryUiState.picking(isPicked: (LibraryEntryItem) -> Boolean): LibraryUiState {
    val keys =
        sections
            .asSequence()
            .flatMap { section -> section.entries }
            .filter(isPicked)
            .mapTo(LinkedHashSet()) { entry -> entry.key }

    return if (keys.isEmpty()) this else copy(selectedKeys = keys, selectionAnchor = null)
}

private fun LibraryUiState.visibleKeys(): List<WorkKey> =
    sections
        .asSequence()
        .flatMap { section -> section.entries }
        .map { entry -> entry.key }
        .distinct()
        .toList()
