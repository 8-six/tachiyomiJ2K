package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.domain.library.FilterState
import eu.kanade.tachiyomi.domain.library.LibraryFilter

private val TrackerGap = 8.dp
private val TrackerEdge = 16.dp

/** J2K's tracker filter: one logged-in tracker at a time that must track the work; picked again to clear it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DrawerTrackers(
    state: LibraryFilterSheetState,
    onFilterChange: (LibraryFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.trackers.isEmpty()) return

    FlowRow(
        modifier = modifier.fillMaxWidth().padding(horizontal = TrackerEdge).padding(bottom = TrackerGap),
        horizontalArrangement = Arrangement.spacedBy(TrackerGap),
    ) {
        state.trackers.forEach { tracker ->
            val filter = state.filter
            val isPicked = filter.trackerId == tracker.id && filter.tracked == FilterState.INCLUDE

            FilterChip(
                selected = isPicked,
                onClick = {
                    onFilterChange(
                        if (isPicked) {
                            filter.copy(trackerId = null, tracked = FilterState.IGNORE)
                        } else {
                            filter.copy(trackerId = tracker.id, tracked = FilterState.INCLUDE)
                        },
                    )
                },
                label = { Text(tracker.name) },
            )
        }
    }
}
