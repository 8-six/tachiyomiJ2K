package eu.kanade.tachiyomi.ui.navigation

import androidx.navigation3.runtime.NavKey
import eu.kanade.tachiyomi.feature.recents.components.RecentsViewTab
import eu.kanade.tachiyomi.ui.main.MainDestination
import eu.kanade.tachiyomi.ui.main.destinationOf

/** The navigation destination each of the Recents view tabs opens. */
internal fun RecentsViewTab.destination(): MainDestination =
    when (this) {
        RecentsViewTab.GROUPED -> MainDestination.RECENTS_GROUPED
        RecentsViewTab.ALL -> MainDestination.RECENTS_ALL
        RecentsViewTab.HISTORY -> MainDestination.HISTORY
        RecentsViewTab.UPDATES -> MainDestination.UPDATES
        RecentsViewTab.UPCOMING -> MainDestination.UPCOMING
    }

/** The view tab a Recents route stands for. */
internal fun recentsTabOf(route: NavKey): RecentsViewTab {
    val destination = destinationOf(route)

    return RecentsViewTab.entries.first { tab -> tab.destination() == destination }
}
