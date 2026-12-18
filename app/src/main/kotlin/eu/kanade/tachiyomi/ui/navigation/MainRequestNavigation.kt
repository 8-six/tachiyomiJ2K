package eu.kanade.tachiyomi.ui.navigation

import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import eu.kanade.tachiyomi.ui.main.MainDestination
import eu.kanade.tachiyomi.ui.main.MainRequest
import eu.kanade.tachiyomi.ui.main.routeFor

/**
 * Shows [request]: its tab at the root and its routes above, as J2K's shortcuts pop to the tab root before they
 * push. A bare tab that is already shown keeps its back stack, as a tab tap does.
 */
internal fun NavBackStack<NavKey>.open(
    request: MainRequest,
    currentDestination: MainDestination?,
) {
    if (request.routes.isEmpty() && request.destination == currentDestination) return

    // Trimmed in place, never emptied, because NavDisplay needs an entry at every point.
    while (size > 1) {
        removeAt(lastIndex)
    }

    val root = routeFor(request.destination)

    if (isEmpty()) add(root) else set(0, root)
    addAll(request.routes)
}
