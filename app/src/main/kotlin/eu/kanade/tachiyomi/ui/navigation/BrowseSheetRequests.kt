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
import eu.kanade.tachiyomi.feature.browse.components.BrowseSheetAction
import eu.kanade.tachiyomi.ui.main.BrowseSheetRequest
import eu.kanade.tachiyomi.ui.main.DestinationRequestsEffect
import eu.kanade.tachiyomi.ui.main.MainDestination
import eu.kanade.tachiyomi.ui.main.MainRequest
import eu.kanade.tachiyomi.ui.main.MainUiState
import eu.kanade.tachiyomi.ui.main.destinationOf
import eu.kanade.tachiyomi.ui.main.resolveRecents
import kotlinx.coroutines.flow.Flow

/**
 * What a long press, a notification or a link asks of the Browse sheet: to open at its extensions, and perhaps to
 * update them all. Browse answers each once, whenever it comes on screen, and calls [onClose] as its sheet closes.
 */
@Stable
internal class BrowseSheetRequests(
    val onClose: () -> Unit = {},
) {
    var asked by mutableStateOf<BrowseSheetAction?>(null)
    var isUpdateAllAsked by mutableStateOf(false)

    /** Opens what [request] asks for: the sheet, and the screens over its tab. */
    fun open(
        backStack: NavBackStack<NavKey>,
        request: MainRequest,
        currentDestination: MainDestination?,
    ) {
        request.sheet?.let(::ask)
        backStack.open(request, currentDestination)
    }

    fun ask(request: BrowseSheetRequest) {
        asked = BrowseSheetAction.OPEN
        isUpdateAllAsked = isUpdateAllAsked || request.isUpdateAllRequested
    }
}

/** The requests of this shell, fed by the screens intents ask for, which also open the rest of each request. */
@Composable
internal fun rememberBrowseSheetRequests(
    backStack: NavBackStack<NavKey>,
    requests: Flow<MainRequest>,
    onClose: () -> Unit,
    state: () -> MainUiState,
): BrowseSheetRequests {
    val latestOnClose by rememberUpdatedState(onClose)
    val sheet = remember { BrowseSheetRequests(onClose = { latestOnClose() }) }

    DestinationRequestsEffect(requests = requests) { request ->
        val current = destinationOf(backStack.lastOrNull())

        sheet.open(backStack, state().resolveRecents(request, current), current)
    }

    return sheet
}
