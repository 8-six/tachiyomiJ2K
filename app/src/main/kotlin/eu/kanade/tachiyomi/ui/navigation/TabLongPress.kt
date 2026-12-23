package eu.kanade.tachiyomi.ui.navigation

import android.content.Context
import android.widget.Toast
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateStarter
import eu.kanade.tachiyomi.ui.main.MainDestination
import eu.kanade.tachiyomi.ui.main.MainUiState
import eu.kanade.tachiyomi.ui.main.resolveRecents

/** J2K's long press: the download queue over Recents, the extensions over Browse, and a library update. */
internal fun tabLongPressHandler(
    backStack: NavBackStack<NavKey>,
    currentDestination: MainDestination?,
    state: () -> MainUiState,
    onLibraryUpdate: () -> Unit,
): (MainDestination) -> Unit =
    { pressed ->
        val tab = state().resolveRecents(destination = pressed, current = currentDestination)

        if (tab.isRecents || tab == MainDestination.BROWSE) {
            if (tab != currentDestination) {
                selectDestination(backStack = backStack, currentDestination = currentDestination, destination = tab)
            }

            backStack.add(if (tab.isRecents) DownloadsRoute else ExtensionsRoute())
        } else {
            onLibraryUpdate()
        }
    }

/** J2K's tap on the Recents or Browse item already shown opens what its long press does. Others are selected. */
internal fun tabTapHandler(
    currentDestination: MainDestination?,
    onSelect: (MainDestination) -> Unit,
    onOpenSheet: (MainDestination) -> Unit,
): (MainDestination) -> Unit =
    { tapped ->
        val hasSheet = tapped.isRecents || tapped == MainDestination.BROWSE

        if (hasSheet && tapped == currentDestination) onOpenSheet(tapped) else onSelect(tapped)
    }

internal fun Context.updateLibrary(updates: LibraryUpdateStarter) {
    if (updates.start()) {
        Toast.makeText(this, R.string.library_update_progress_generic, Toast.LENGTH_SHORT).show()
    }
}
