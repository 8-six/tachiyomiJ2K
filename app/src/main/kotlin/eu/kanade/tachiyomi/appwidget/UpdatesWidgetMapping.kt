package eu.kanade.tachiyomi.appwidget

import eu.kanade.tachiyomi.core.data.recents.RecentsUpdate

/**
 * The widget's state from the updates list, newest fetch first: one cell per work, at most [maxCells]. A locked app
 * shows no covers at all, as in J2K.
 */
fun updatesWidgetState(
    isLocked: Boolean,
    updates: List<RecentsUpdate>,
    maxCells: Int,
): UpdatesWidgetState =
    if (isLocked) {
        UpdatesWidgetState.Locked
    } else {
        val cells =
            updates
                .asSequence()
                .filter { update -> update.work.isFavorite }
                .distinctBy { update -> update.work.key }
                .take(maxCells)
                .map(::widgetCell)
                .toList()

        UpdatesWidgetState.Covers(cells)
    }

private fun widgetCell(update: RecentsUpdate): UpdatesWidgetCell =
    UpdatesWidgetCell(key = update.work.key, title = update.work.title, coverUrl = update.work.coverUrl)
