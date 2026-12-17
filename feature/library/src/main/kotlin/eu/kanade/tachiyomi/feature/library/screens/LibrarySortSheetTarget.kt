package eu.kanade.tachiyomi.feature.library.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import eu.kanade.tachiyomi.feature.library.components.LibrarySortSheet
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
import eu.kanade.tachiyomi.feature.library.state.LibrarySection
import eu.kanade.tachiyomi.feature.library.state.LibraryUiState
import eu.kanade.tachiyomi.feature.library.state.isSortDynamic
import eu.kanade.tachiyomi.feature.library.state.sortEvent
import eu.kanade.tachiyomi.feature.library.state.sortTarget
import eu.kanade.tachiyomi.feature.library.state.sortingFor

/** Which header opened the sort sheet: a category id, the library sort, or null while closed. */
@Stable
internal class LibrarySortSheetTarget(
    initial: Long? = null,
) {
    var target: Long? by mutableStateOf(initial)
        private set

    fun open(section: LibrarySection) {
        target = section.sortTarget()
    }

    fun close() {
        target = null
    }

    companion object {
        val Saver: Saver<LibrarySortSheetTarget, Long> =
            Saver(save = { sheet -> sheet.target }, restore = { target -> LibrarySortSheetTarget(target) })
    }
}

@Composable
internal fun rememberLibrarySortSheetTarget(): LibrarySortSheetTarget =
    rememberSaveable(saver = LibrarySortSheetTarget.Saver) { LibrarySortSheetTarget() }

/** The header sort sheet; it reads the live sort, so a pick shows its arrow at once. */
@Composable
internal fun LibrarySortSheetHost(
    state: LibraryUiState,
    sheet: LibrarySortSheetTarget,
    onEvent: (LibraryEvent) -> Unit,
) {
    val target = sheet.target ?: return

    LibrarySortSheet(
        sorting = state.sortingFor(target),
        isDynamic = state.isSortDynamic,
        onSortPick = { sort -> onEvent(state.sortEvent(target = target, sort = sort)) },
        onDismiss = sheet::close,
    )
}
