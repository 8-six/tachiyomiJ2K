package eu.kanade.tachiyomi.ui.main

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

/** Screens an intent asks for, such as a notification that opens Updates. Each request is shown once. */
@Stable
class MainDestinationRequests {
    private val channel = Channel<MainRequest>(Channel.CONFLATED)

    val requests: Flow<MainRequest> = channel.receiveAsFlow()

    fun request(request: MainRequest) {
        channel.trySend(request)
    }
}

// A notification can ask for a screen while the app is up; the latest handler sees the current back stack.
@Composable
internal fun DestinationRequestsEffect(
    requests: Flow<MainRequest>,
    onRequest: (MainRequest) -> Unit,
) {
    val latestOnRequest by rememberUpdatedState(onRequest)

    LaunchedEffect(requests) {
        requests.collect { request -> latestOnRequest(request) }
    }
}
