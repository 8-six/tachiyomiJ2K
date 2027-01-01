package eu.kanade.tachiyomi.feature.recents.components

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiTabHeader
import eu.kanade.tachiyomi.feature.recents.R
import eu.kanade.tachiyomi.feature.recents.screens.RecentsLinks
import eu.kanade.tachiyomi.feature.recents.state.RecentsEvent
import eu.kanade.tachiyomi.feature.recents.state.RecentsUiState

/** The title of the Recents tab with Upcoming and the ⋮ beside it, over the search with its filter. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RecentsTopBar(
    state: RecentsUiState,
    onEvent: (RecentsEvent) -> Unit,
    links: RecentsLinks,
    scrollBehavior: TopAppBarScrollBehavior,
    modifier: Modifier = Modifier,
) {
    TachiTabHeader(
        title = stringResource(R.string.recents_title),
        scrollBehavior = scrollBehavior,
        modifier = modifier,
        actions = {
            TachiIconButton(
                icon = ImageVector.vectorResource(R.drawable.ic_upcoming_24dp),
                contentDescription = stringResource(R.string.recents_upcoming),
                onClick = links.onUpcoming,
            )
            RecentsOverflowMenu(
                onHistoryClick = links.onHistory,
                onDownloadsClick = links.onDownloads,
                onLibraryUpdate = { onEvent(RecentsEvent.LibraryUpdateRequested) },
                overflowItems = links.overflowItems,
            )
        },
    ) { place ->
        RecentsSearchBar(
            query = state.query,
            hint = stringResource(R.string.recents_search),
            onQueryChange = { query -> onEvent(RecentsEvent.QueryChanged(query)) },
            modifier = place,
            hasBackArrow = true,
            actions = { RecentsFilterMenu(state = state, onEvent = onEvent) },
        )
    }
}
