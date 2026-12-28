package eu.kanade.tachiyomi.feature.recents.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.data.recents.RecentsWork
import eu.kanade.tachiyomi.feature.recents.state.UpcomingEvent
import eu.kanade.tachiyomi.feature.recents.state.UpcomingViewModel

/** The agenda of the releases predicted for the library. */
@Composable
fun UpcomingScreen(
    viewModel: UpcomingViewModel,
    onWorkClick: (RecentsWork) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onEvent(UpcomingEvent.Resumed) }

    UpcomingContent(
        state = state,
        onEvent = viewModel::onEvent,
        onWorkClick = onWorkClick,
        onBack = onBack,
        modifier = modifier,
    )
}
