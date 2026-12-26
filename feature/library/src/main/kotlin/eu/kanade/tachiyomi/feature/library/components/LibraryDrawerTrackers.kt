package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiFilterChip
import eu.kanade.tachiyomi.domain.library.FilterState
import eu.kanade.tachiyomi.domain.library.LibraryFilter

private val TrackerGap = 8.dp
private val TrackerEdge = 16.dp

/**
 * J2K's tracker filter: while Tracked or Not tracked is on and more than one tracker is logged in, one of them at a
 * time narrows it; picked again to clear it.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DrawerTrackers(
    state: LibraryFilterSheetState,
    onFilterChange: (LibraryFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.trackers.size <= 1 || state.filter.tracked == FilterState.IGNORE) return

    FlowRow(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = scaled(TrackerEdge))
                .padding(bottom = scaled(TrackerGap)),
        horizontalArrangement = Arrangement.spacedBy(scaled(TrackerGap)),
    ) {
        state.trackers.forEach { tracker ->
            val filter = state.filter
            val isPicked = filter.trackerId == tracker.id

            TachiFilterChip(
                selected = isPicked,
                onClick = { onFilterChange(filter.copy(trackerId = tracker.id.takeUnless { isPicked })) },
                label = { Text(tracker.name) },
            )
        }
    }
}
