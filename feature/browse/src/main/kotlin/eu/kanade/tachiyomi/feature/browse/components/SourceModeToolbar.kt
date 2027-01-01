package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiFloatingSwitch
import eu.kanade.tachiyomi.core.ui.components.TachiSwitchOption
import eu.kanade.tachiyomi.feature.browse.R
import eu.kanade.tachiyomi.feature.browse.state.SourceEvent
import eu.kanade.tachiyomi.feature.browse.state.SourceUiState

const val SOURCE_POPULAR_TAG = "source_popular"
const val SOURCE_LATEST_TAG = "source_latest"

/** The source's two own lists under the results. A search or a filter runs over neither, so none is marked then. */
@Composable
internal fun SourceModeToolbar(
    state: SourceUiState,
    onEvent: (SourceEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiFloatingSwitch(
        options =
            listOf(
                TachiSwitchOption(
                    label = stringResource(R.string.source_popular),
                    icon = painterResource(R.drawable.ic_heart_24dp),
                    tag = SOURCE_POPULAR_TAG,
                ),
                TachiSwitchOption(
                    label = stringResource(R.string.browse_latest),
                    icon = painterResource(R.drawable.ic_schedule_24dp),
                    tag = SOURCE_LATEST_TAG,
                ),
            ),
        selectedIndex =
            when {
                state.isFiltered -> null
                state.isLatest -> 1
                else -> 0
            },
        onSelect = { index -> onEvent(if (index == 0) SourceEvent.PopularSelected else SourceEvent.LatestSelected) },
        modifier = modifier,
    )
}
