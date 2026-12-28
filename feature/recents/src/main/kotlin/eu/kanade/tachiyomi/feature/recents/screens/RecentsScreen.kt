package eu.kanade.tachiyomi.feature.recents.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.feature.recents.state.RecentsEvent
import eu.kanade.tachiyomi.feature.recents.state.RecentsViewModel

/** The Recents tab: day by day, what came out, what was read and what is expected tomorrow. */
@Composable
fun RecentsScreen(
    viewModel: RecentsViewModel,
    links: RecentsLinks,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    RecentsShownEffect(viewModel.visibility)
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onEvent(RecentsEvent.Resumed) }

    RecentsContent(state = state, onEvent = viewModel::onEvent, links = links, modifier = modifier)
}
