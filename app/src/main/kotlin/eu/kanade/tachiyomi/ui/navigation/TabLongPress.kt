package eu.kanade.tachiyomi.ui.navigation

import android.content.Context
import android.widget.Toast
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateStarter
import eu.kanade.tachiyomi.ui.main.MainDestination
import eu.kanade.tachiyomi.ui.main.isRecents

/** J2K's long press: the download queue over Recents, the extensions over Browse, and a library update. */
internal fun onTabLongPress(
    tab: MainDestination,
    backStack: NavBackStack<NavKey>,
    currentDestination: MainDestination?,
    onLibraryUpdate: () -> Unit,
) {
    val sheet = if (tab.isRecents) DownloadsRoute else ExtensionsRoute()

    if (tab.isRecents || tab == MainDestination.BROWSE) {
        if (tab != currentDestination) {
            selectDestination(backStack = backStack, currentDestination = currentDestination, destination = tab)
        }

        backStack.add(sheet)
    } else {
        onLibraryUpdate()
    }
}

internal fun Context.updateLibrary(updates: LibraryUpdateStarter) {
    if (updates.start()) {
        Toast.makeText(this, R.string.library_update_progress_generic, Toast.LENGTH_SHORT).show()
    }
}
