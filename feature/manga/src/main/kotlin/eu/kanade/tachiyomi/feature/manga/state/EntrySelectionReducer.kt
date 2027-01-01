package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.domain.download.ChapterDownloadStatus

internal fun EntryUiState.reduceSelection(event: EntrySelectionEvent): EntryUiState =
    when (event) {
        is EntrySelectionEvent.LongPressed -> {
            copy(selection = selection.longPressed(path = event.path, order = chapters.map { row -> row.path }))
        }

        is EntrySelectionEvent.Toggled -> {
            copy(
                selection =
                    selection.rangeAction?.let { action -> rangedSelection(event.path, action) }
                        ?: selection.toggled(event.path),
            )
        }

        is EntrySelectionEvent.RangeStarted -> {
            copy(selection = EntrySelection(rangeAction = event.action))
        }

        EntrySelectionEvent.AllSelected -> {
            copy(selection = EntrySelection(paths = chapters.mapTo(mutableSetOf()) { row -> row.path }))
        }

        EntrySelectionEvent.Inverted -> {
            copy(selection = EntrySelection(paths = chapters.map { row -> row.path }.toSet() - selection.paths))
        }

        EntrySelectionEvent.Cleared -> {
            copy(selection = EntrySelection())
        }
    }

/** Keeps the picks the rebuilt list still shows, so a filter or a reload never acts on hidden chapters. */
internal fun EntrySelection.within(rows: List<EntryChapterRow>): EntrySelection {
    val shown = rows.mapTo(mutableSetOf()) { row -> row.path }
    val kept = paths.intersect(shown)

    return copy(paths = kept, anchor = anchor?.takeIf { path -> path in kept })
}

/**
 * The buttons of the selection bar, always as many and in the same order: read, bookmark and download. Each offers what
 * is still missing from a pick, and the way back once no pick misses it.
 */
val EntryUiState.bulkActions: List<EntryBulkAction>
    get() {
        val picked = pickedRows

        if (picked.isEmpty()) return emptyList()

        return listOf(
            if (picked.any { row -> !row.isRead }) EntryBulkAction.MARK_READ else EntryBulkAction.MARK_UNREAD,
            if (picked.any { row -> !row.isBookmarked }) EntryBulkAction.BOOKMARK else EntryBulkAction.REMOVE_BOOKMARK,
            picked.downloadActions().firstOrNull() ?: EntryBulkAction.DOWNLOAD,
        )
    }

/** What the bar leaves to its menu: the way back for picks that differ, and hiding them from the list. */
val EntryUiState.extraBulkActions: List<EntryBulkAction>
    get() {
        val picked = pickedRows

        return buildList {
            if (picked.distinctBy { row -> row.isRead }.size > 1) add(EntryBulkAction.MARK_UNREAD)
            if (picked.distinctBy { row -> row.isBookmarked }.size > 1) add(EntryBulkAction.REMOVE_BOOKMARK)

            addAll(picked.downloadActions().drop(1))

            if (picked.any { row -> !row.isHidden }) add(EntryBulkAction.HIDE)
            if (picked.any { row -> row.isHidden }) add(EntryBulkAction.UNHIDE)
        }
    }

/** False for the chapters of a local work, which are already files on the device. */
val EntryUiState.arePicksDownloadable: Boolean
    get() = pickedRows.downloadActions().isNotEmpty()

// What the downloads of the picks allow, the first of them for the bar.
private fun List<EntryChapterRow>.downloadActions(): List<EntryBulkAction> {
    val statuses = mapNotNull { row -> row.download?.status }.toSet()

    return buildList {
        if (statuses.any { status -> status in MissingStatuses }) add(EntryBulkAction.DOWNLOAD)
        if (ChapterDownloadStatus.DOWNLOADED in statuses) add(EntryBulkAction.DELETE_DOWNLOAD)
        if (statuses.any { status -> status in WaitingStatuses }) add(EntryBulkAction.CANCEL_DOWNLOAD)
    }
}

/** Neither saved nor on the way: "Download" queues these. */
internal val MissingStatuses = setOf(ChapterDownloadStatus.NOT_DOWNLOADED, ChapterDownloadStatus.ERROR)

/** In the queue, where "Cancel" takes them out. */
internal val WaitingStatuses = setOf(ChapterDownloadStatus.QUEUED, ChapterDownloadStatus.DOWNLOADING)

/** The one picked chapter, which the bar's menu is then about. */
val EntryUiState.pickedChapter: EntryChapterRow?
    get() = pickedRows.singleOrNull()

private val EntryUiState.pickedRows: List<EntryChapterRow>
    get() = chapters.filter { row -> row.path in selection.paths }

private fun EntrySelection.longPressed(
    path: String,
    order: List<String>,
): EntrySelection {
    val start = order.indexOf(anchor)
    val end = order.indexOf(path)

    return when {
        !isActive -> EntrySelection(paths = setOf(path), anchor = path)
        start < 0 || end < 0 -> EntrySelection(paths = paths + path, anchor = path)
        else -> EntrySelection(paths = paths + order.slice(if (start < end) start..end else end..start), anchor = path)
    }
}

// The first tap of a custom range marks its start; the second one picks everything between the two.
private fun EntryUiState.rangedSelection(
    path: String,
    action: EntryBulkAction,
): EntrySelection =
    if (selection.paths.isEmpty()) {
        EntrySelection(paths = setOf(path), anchor = path, rangeAction = action)
    } else {
        selection.longPressed(path = path, order = chapters.map { row -> row.path }).copy(rangeAction = action)
    }

private fun EntrySelection.toggled(path: String): EntrySelection =
    if (path in paths) {
        EntrySelection(paths = paths - path, anchor = anchor.takeUnless { it == path })
    } else {
        EntrySelection(paths = paths + path, anchor = path)
    }

/** How many picked chapters Delete downloads would remove, for its confirmation. */
val EntryUiState.downloadedPickCount: Int
    get() =
        chapters.count { row ->
            row.path in selection.paths && row.download?.status == ChapterDownloadStatus.DOWNLOADED
        }
