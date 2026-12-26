package eu.kanade.tachiyomi.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import eu.kanade.tachiyomi.feature.browse.components.BrowsePageRequest
import eu.kanade.tachiyomi.ui.main.BrowseExtensionsRequest
import eu.kanade.tachiyomi.ui.main.DestinationRequestsEffect
import eu.kanade.tachiyomi.ui.main.MainDestination
import eu.kanade.tachiyomi.ui.main.MainRequest
import eu.kanade.tachiyomi.ui.main.MainUiState
import eu.kanade.tachiyomi.ui.main.destinationOf
import eu.kanade.tachiyomi.ui.main.resolveRecents
import kotlinx.coroutines.flow.Flow

/**
 * What a long press, a notification or a link asks of Browse: to open at its extensions, and perhaps to update
 * them all. Browse answers each once, whenever it comes on screen, and calls [onPageChange] as its tab changes.
 */
@Stable
internal class BrowseRequests(
    val onPageChange: () -> Unit = {},
) {
    var asked by mutableStateOf<BrowsePageRequest?>(null)
    var isUpdateAllAsked by mutableStateOf(false)

    /** Opens what [request] asks for: the extensions, and the screens over Browse. */
    fun open(
        backStack: NavBackStack<NavKey>,
        request: MainRequest,
        currentDestination: MainDestination?,
    ) {
        request.extensions?.let(::ask)
        backStack.open(request, currentDestination)
    }

    fun ask(request: BrowseExtensionsRequest) {
        asked = BrowsePageRequest.EXTENSIONS
        isUpdateAllAsked = isUpdateAllAsked || request.isUpdateAllRequested
    }
}

/** The requests of this shell, fed by the screens intents ask for, which also open the rest of each request. */
@Composable
internal fun rememberBrowseRequests(
    backStack: NavBackStack<NavKey>,
    requests: Flow<MainRequest>,
    onPageChange: () -> Unit,
    state: () -> MainUiState,
): BrowseRequests {
    val latestOnPageChange by rememberUpdatedState(onPageChange)
    val browse = remember { BrowseRequests(onPageChange = { latestOnPageChange() }) }

    DestinationRequestsEffect(requests = requests) { request ->
        val current = destinationOf(backStack.lastOrNull())

        browse.open(backStack, state().resolveRecents(request, current), current)
    }

    return browse
}
