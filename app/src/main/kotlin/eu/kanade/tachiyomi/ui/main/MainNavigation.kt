package eu.kanade.tachiyomi.ui.main

import androidx.navigation3.runtime.NavKey
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.preferences.PreferenceValues
import eu.kanade.tachiyomi.ui.navigation.BrowseRoute
import eu.kanade.tachiyomi.ui.navigation.HistoryRoute
import eu.kanade.tachiyomi.ui.navigation.LibraryRoute
import eu.kanade.tachiyomi.ui.navigation.RecentsMode
import eu.kanade.tachiyomi.ui.navigation.RecentsRoute
import eu.kanade.tachiyomi.ui.navigation.SettingsRoute
import eu.kanade.tachiyomi.ui.navigation.UpcomingRoute
import eu.kanade.tachiyomi.ui.navigation.UpdatesRoute

private const val SIDE_NAV_MIN_WIDTH_DP = 720
private const val STARTING_TAB_LIBRARY = -1
private const val STARTING_TAB_RECENTS = -2
private const val STARTING_TAB_BROWSE = -3

/** The intent action that opens the Updates tab, as the library update notifications do. */
const val ACTION_OPEN_UPDATES = "eu.kanade.tachiyomi.action.OPEN_UPDATES"

fun destinationForAction(action: String?): MainDestination? = requestFor(DeepLinkIntent(action))?.destination

fun destinationOf(route: NavKey?): MainDestination? =
    when (route) {
        is LibraryRoute -> {
            if (route.kind == MediaKind.NOVEL) MainDestination.NOVELS else MainDestination.LIBRARY
        }

        is RecentsRoute -> {
            if (route.mode == RecentsMode.GROUPED) MainDestination.RECENTS_GROUPED else MainDestination.RECENTS_ALL
        }

        HistoryRoute -> {
            MainDestination.HISTORY
        }

        UpdatesRoute -> {
            MainDestination.UPDATES
        }

        UpcomingRoute -> {
            MainDestination.UPCOMING
        }

        BrowseRoute -> {
            MainDestination.BROWSE
        }

        is SettingsRoute -> {
            MainDestination.SETTINGS
        }

        else -> {
            null
        }
    }

fun routeFor(destination: MainDestination): NavKey =
    when (destination) {
        MainDestination.LIBRARY -> LibraryRoute(kind = MediaKind.MANGA)
        MainDestination.NOVELS -> LibraryRoute(kind = MediaKind.NOVEL)
        MainDestination.RECENTS_GROUPED -> RecentsRoute(mode = RecentsMode.GROUPED)
        MainDestination.RECENTS_ALL -> RecentsRoute(mode = RecentsMode.ALL)
        MainDestination.HISTORY -> HistoryRoute
        MainDestination.UPDATES -> UpdatesRoute
        MainDestination.UPCOMING -> UpcomingRoute
        MainDestination.BROWSE -> BrowseRoute
        MainDestination.SETTINGS -> SettingsRoute()
    }

// J2K's `recents_view_type` values; the upcoming calendar is not one of them.
private val recentsViews =
    listOf(
        MainDestination.RECENTS_GROUPED,
        MainDestination.RECENTS_ALL,
        MainDestination.HISTORY,
        MainDestination.UPDATES,
    )

val MainDestination.recentsViewType: Int?
    get() = recentsViews.indexOf(this).takeIf { it >= 0 }

fun recentsDestinationFor(viewType: Int): MainDestination =
    recentsViews.getOrNull(viewType) ?: MainDestination.RECENTS_GROUPED

fun startDestinationFor(startingTab: Int): MainDestination =
    when (startingTab) {
        0, STARTING_TAB_LIBRARY -> MainDestination.LIBRARY
        1, STARTING_TAB_RECENTS -> MainDestination.RECENTS_GROUPED
        STARTING_TAB_BROWSE -> MainDestination.BROWSE
        else -> MainDestination.LIBRARY
    }

fun shouldUseSideNavigation(
    widthDp: Float,
    mode: PreferenceValues.SideNavMode,
): Boolean =
    when (mode) {
        PreferenceValues.SideNavMode.ALWAYS -> true
        PreferenceValues.SideNavMode.NEVER -> false
        PreferenceValues.SideNavMode.DEFAULT -> widthDp >= SIDE_NAV_MIN_WIDTH_DP
    }
