package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue
import eu.kanade.tachiyomi.feature.manga.state.CoverSort

/** Where the user is in the edit sheet, and the order of the trackers' covers. */
@Stable
internal class EditSheetState(
    sort: CoverSort = CoverSort.VOLUME,
    page: EditSheetPage = EditSheetPage.FIELDS,
) {
    var sort by mutableStateOf(sort)
    var page by mutableStateOf(page)

    fun close() {
        page = EditSheetPage.FIELDS
    }

    companion object {
        val Saver =
            listSaver<EditSheetState, Any>(
                save = { state -> listOf(state.sort, state.page) },
                restore = { saved -> EditSheetState(saved[0] as CoverSort, saved[1] as EditSheetPage) },
            )
    }
}
