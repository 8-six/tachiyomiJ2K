package eu.kanade.tachiyomi.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import eu.kanade.tachiyomi.ui.main.MainDestination
import eu.kanade.tachiyomi.ui.main.MainEvent
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow

// A tap on the page already shown tells it to step its drawer, as J2K's navigation bar does.
@Composable
internal fun rememberReselectEvents(): MutableSharedFlow<Unit> =
    remember {
        MutableSharedFlow(replay = 0, extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    }

internal fun destinationSelectHandler(
    backStack: NavBackStack<NavKey>,
    currentDestination: MainDestination?,
    reselectEvents: MutableSharedFlow<Unit>,
    onEvent: (MainEvent) -> Unit,
): (MainDestination) -> Unit =
    { destination ->
        if (destination == currentDestination) {
            reselectEvents.tryEmit(Unit)
        } else if (destination.isRecents) {
            onEvent(MainEvent.RecentsViewPicked(destination))
        }

        selectDestination(backStack = backStack, currentDestination = currentDestination, destination = destination)
    }
