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

/** The buttons of the selection bar: only actions that would change a picked chapter, one per kind of change. */
val EntryUiState.bulkActions: List<EntryBulkAction>
    get() {
        val picked = pickedRows
        val statuses = picked.mapNotNull { row -> row.download?.status }.toSet()

        if (picked.isEmpty()) return emptyList()

        return buildList {
            add(if (picked.any { row -> !row.isRead }) EntryBulkAction.MARK_READ else EntryBulkAction.MARK_UNREAD)
            add(
                if (picked.any { row -> !row.isBookmarked }) {
                    EntryBulkAction.BOOKMARK
                } else {
                    EntryBulkAction.REMOVE_BOOKMARK
                },
            )

            if (ChapterDownloadStatus.NOT_DOWNLOADED in statuses) add(EntryBulkAction.DOWNLOAD)
            if (ChapterDownloadStatus.DOWNLOADED in statuses) add(EntryBulkAction.DELETE_DOWNLOAD)
        }
    }

/** What the bar leaves to its menu: the way back for picks that are read or bookmarked only in part. */
val EntryUiState.extraBulkActions: List<EntryBulkAction>
    get() {
        val picked = pickedRows

        return buildList {
            if (picked.distinctBy { row -> row.isRead }.size > 1) add(EntryBulkAction.MARK_UNREAD)
            if (picked.distinctBy { row -> row.isBookmarked }.size > 1) add(EntryBulkAction.REMOVE_BOOKMARK)
        }
    }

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
