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

/** J2K's long press: the download queue over Recents, the extensions from Browse, and a library update. */
internal fun tabLongPressHandler(
    backStack: NavBackStack<NavKey>,
    currentDestination: MainDestination?,
    state: () -> MainUiState,
    onLibraryUpdate: () -> Unit,
): (MainDestination) -> Unit =
    { pressed ->
        val tab = state().resolveRecents(destination = pressed, current = currentDestination)
        val select = { destination: MainDestination ->
            selectDestination(backStack = backStack, currentDestination = currentDestination, destination = destination)
        }

        when {
            tab.isRecents -> {
                select(tab)
                backStack.add(DownloadsRoute)
            }

            tab == MainDestination.BROWSE -> {
                select(MainDestination.EXTENSIONS)
            }

            else -> {
                onLibraryUpdate()
            }
        }
    }

/** J2K's tap on the Recents item already shown, which opens the queue. */
internal fun MainDestination?.tabTapHandler(
    onSelect: (MainDestination) -> Unit,
    onOpenQueue: (MainDestination) -> Unit,
): (MainDestination) -> Unit =
    { tapped -> if (tapped == this && tapped.isRecents) onOpenQueue(tapped) else onSelect(tapped) }

internal fun Context.updateLibrary(updates: LibraryUpdateStarter) {
    if (updates.start()) {
        Toast.makeText(this, R.string.library_update_progress_generic, Toast.LENGTH_SHORT).show()
    }
}
