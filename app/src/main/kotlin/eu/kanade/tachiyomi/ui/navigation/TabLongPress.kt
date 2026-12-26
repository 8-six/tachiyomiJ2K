package eu.kanade.tachiyomi.ui.navigation

import android.content.Context
import android.widget.Toast
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateStarter
import eu.kanade.tachiyomi.ui.main.BrowseExtensionsRequest
import eu.kanade.tachiyomi.ui.main.MainDestination
import eu.kanade.tachiyomi.ui.main.MainUiState
import eu.kanade.tachiyomi.ui.main.resolveRecents

/** J2K's long press: the download queue over Recents, the extensions over Browse, and a library update. */
internal fun tabLongPressHandler(
    backStack: NavBackStack<NavKey>,
    currentDestination: MainDestination?,
    state: () -> MainUiState,
    browseRequests: BrowseRequests,
    onLibraryUpdate: () -> Unit,
): (MainDestination) -> Unit =
    { pressed ->
        val tab = state().resolveRecents(destination = pressed, current = currentDestination)

        if (tab.isRecents || tab == MainDestination.BROWSE) {
            if (tab != currentDestination) {
                selectDestination(backStack = backStack, currentDestination = currentDestination, destination = tab)
            }

            if (tab.isRecents) backStack.add(DownloadsRoute) else browseRequests.ask(BrowseExtensionsRequest())
        } else {
            onLibraryUpdate()
        }
    }

/**
 * J2K's tap on the Browse item already shown goes to its extensions or back to its sources, and on Recents opens the
 * queue.
 */
internal fun MainDestination?.tabTapHandler(
    onSelect: (MainDestination) -> Unit,
    onOpenQueue: (MainDestination) -> Unit,
    onBrowseToggle: () -> Unit,
): (MainDestination) -> Unit =
    { tapped ->
        when {
            tapped != this -> onSelect(tapped)
            tapped.isRecents -> onOpenQueue(tapped)
            tapped == MainDestination.BROWSE -> onBrowseToggle()
            else -> onSelect(tapped)
        }
    }

internal fun Context.updateLibrary(updates: LibraryUpdateStarter) {
    if (updates.start()) {
        Toast.makeText(this, R.string.library_update_progress_generic, Toast.LENGTH_SHORT).show()
    }
}
