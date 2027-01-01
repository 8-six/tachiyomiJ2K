package eu.kanade.tachiyomi.ui.main

import androidx.navigation3.runtime.NavKey

/**
 * What an intent asks the shell to show: the tab [destination] and the [routes] pushed above it, such as a work's
 * details over the Library. The back stack becomes the tab followed by the routes, so Back returns to the tab.
 */
data class MainRequest(
    val destination: MainDestination,
    val routes: List<NavKey> = emptyList(),
    /** Set when the Extensions tab, once shown, also updates every extension. */
    val isUpdateAllRequested: Boolean = false,
    /** A repository the Extensions tab, once shown, offers to add. */
    val repoUrl: String? = null,
)
