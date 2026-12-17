package eu.kanade.tachiyomi.ui.main

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

/** Tabs an intent asks for, such as a notification that opens Updates. Each request is shown once. */
@Stable
class MainDestinationRequests {
    private val channel = Channel<MainDestination>(Channel.CONFLATED)

    val requests: Flow<MainDestination> = channel.receiveAsFlow()

    fun request(destination: MainDestination) {
        channel.trySend(destination)
    }
}

// A notification can ask for a tab while the screen is up; the latest selector sees the current back stack.
@Composable
internal fun DestinationRequestsEffect(
    requests: Flow<MainDestination>,
    onDestinationSelect: (MainDestination) -> Unit,
) {
    val latestOnDestinationSelect by rememberUpdatedState(onDestinationSelect)

    LaunchedEffect(requests) {
        requests.collect { destination -> latestOnDestinationSelect(destination) }
    }
}
