package eu.kanade.tachiyomi.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import eu.kanade.tachiyomi.ui.main.DestinationRequestsEffect
import eu.kanade.tachiyomi.ui.main.MainDestination
import eu.kanade.tachiyomi.ui.main.MainRequest
import eu.kanade.tachiyomi.ui.main.MainUiState
import eu.kanade.tachiyomi.ui.main.destinationOf
import eu.kanade.tachiyomi.ui.main.resolveRecents
import kotlinx.coroutines.flow.Flow

/** What a notification asks of the Extensions tab, which answers once, whenever it comes on screen. */
@Stable
internal class ExtensionRequests {
    var isUpdateAllAsked by mutableStateOf(false)

    /** Opens the tab and the screens [request] asks for, and keeps what the tab must do. */
    fun open(
        backStack: NavBackStack<NavKey>,
        request: MainRequest,
        currentDestination: MainDestination?,
    ) {
        isUpdateAllAsked = isUpdateAllAsked || request.isUpdateAllRequested
        backStack.open(request, currentDestination)
    }
}

/** The requests of this shell, fed by the screens intents ask for, which also open the rest of each request. */
@Composable
internal fun rememberExtensionRequests(
    backStack: NavBackStack<NavKey>,
    requests: Flow<MainRequest>,
    state: () -> MainUiState,
): ExtensionRequests {
    val extensions = remember { ExtensionRequests() }

    DestinationRequestsEffect(requests = requests) { request ->
        val current = destinationOf(backStack.lastOrNull())

        extensions.open(backStack, state().resolveRecents(request, current), current)
    }

    return extensions
}
