package eu.kanade.tachiyomi.ui.navigation

import androidx.compose.runtime.Composable
import eu.kanade.tachiyomi.feature.recents.components.RecentsHeaderState
import eu.kanade.tachiyomi.feature.recents.components.RecentsModeTabs
import eu.kanade.tachiyomi.feature.recents.components.RecentsViewTab
import eu.kanade.tachiyomi.ui.main.MainDestination

/** The navigation destination each of the Recents view tabs opens. */
internal fun RecentsViewTab.destination(): MainDestination =
    when (this) {
        RecentsViewTab.GROUPED -> MainDestination.RECENTS_GROUPED
        RecentsViewTab.ALL -> MainDestination.RECENTS_ALL
        RecentsViewTab.HISTORY -> MainDestination.HISTORY
        RecentsViewTab.UPDATES -> MainDestination.UPDATES
        RecentsViewTab.UPCOMING -> MainDestination.UPCOMING
    }

/** The tab row a Recents screen shows above its feed, with [selected] lit. */
internal fun recentsTabs(
    selected: RecentsViewTab,
    header: RecentsHeaderState,
    onSelect: (MainDestination) -> Unit,
): @Composable () -> Unit =
    {
        RecentsModeTabs(
            selected = selected,
            onSelect = { next -> onSelect(next.destination()) },
            scroll = header.tabsScroll,
        )
    }
