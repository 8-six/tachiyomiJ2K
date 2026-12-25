package eu.kanade.tachiyomi.ui.navigation

import android.content.Context
import android.widget.Toast
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateStarter
import eu.kanade.tachiyomi.ui.main.BrowseSheetRequest
import eu.kanade.tachiyomi.ui.main.MainDestination
import eu.kanade.tachiyomi.ui.main.MainUiState
import eu.kanade.tachiyomi.ui.main.resolveRecents

/** J2K's long press: the download queue over Recents, the extensions over Browse, and a library update. */
internal fun tabLongPressHandler(
    backStack: NavBackStack<NavKey>,
    currentDestination: MainDestination?,
    state: () -> MainUiState,
    browseSheet: BrowseSheetRequests,
    onLibraryUpdate: () -> Unit,
): (MainDestination) -> Unit =
    { pressed ->
        val tab = state().resolveRecents(destination = pressed, current = currentDestination)

        if (tab.isRecents || tab == MainDestination.BROWSE) {
            if (tab != currentDestination) {
                selectDestination(backStack = backStack, currentDestination = currentDestination, destination = tab)
            }

            if (tab.isRecents) backStack.add(DownloadsRoute) else browseSheet.ask(BrowseSheetRequest())
        } else {
            onLibraryUpdate()
        }
    }

/** J2K's tap on the Browse item already shown opens or closes its sheet, and on Recents opens the queue. */
internal fun MainDestination?.tabTapHandler(
    onSelect: (MainDestination) -> Unit,
    onOpenQueue: (MainDestination) -> Unit,
    onSheetToggle: () -> Unit,
): (MainDestination) -> Unit =
    { tapped ->
        when {
            tapped != this -> onSelect(tapped)
            tapped.isRecents -> onOpenQueue(tapped)
            tapped == MainDestination.BROWSE -> onSheetToggle()
            else -> onSelect(tapped)
        }
    }

internal fun Context.updateLibrary(updates: LibraryUpdateStarter) {
    if (updates.start()) {
        Toast.makeText(this, R.string.library_update_progress_generic, Toast.LENGTH_SHORT).show()
    }
}
