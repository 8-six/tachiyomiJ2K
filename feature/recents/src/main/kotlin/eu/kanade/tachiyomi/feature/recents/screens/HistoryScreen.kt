package eu.kanade.tachiyomi.feature.recents.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.feature.recents.state.HistoryEvent
import eu.kanade.tachiyomi.feature.recents.state.HistoryViewModel

/** The reading history, day by day. */
@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel,
    links: RecentsLinks,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    RecentsShownEffect(viewModel.visibility)
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.onEvent(HistoryEvent.Resumed) }

    HistoryContent(
        state = state,
        onEvent = viewModel::onEvent,
        links = links,
        onBack = onBack,
        modifier = modifier,
    )
}
