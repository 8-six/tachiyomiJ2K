package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue
import eu.kanade.tachiyomi.feature.manga.state.CoverSort

/** How the trackers' covers are shown: their order, and whether the grid of all of them is open. */
@Stable
internal class CoverPickerState(
    sort: CoverSort = CoverSort.VOLUME,
    isGalleryOpen: Boolean = false,
) {
    var sort by mutableStateOf(sort)
    var isGalleryOpen by mutableStateOf(isGalleryOpen)

    companion object {
        val Saver =
            listSaver<CoverPickerState, Any>(
                save = { state -> listOf(state.sort, state.isGalleryOpen) },
                restore = { saved -> CoverPickerState(saved[0] as CoverSort, saved[1] as Boolean) },
            )
    }
}
