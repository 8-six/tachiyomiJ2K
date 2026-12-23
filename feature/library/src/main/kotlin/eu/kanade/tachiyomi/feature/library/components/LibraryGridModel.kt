package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateRequest
import eu.kanade.tachiyomi.feature.library.state.LibraryCategorySwitcher
import eu.kanade.tachiyomi.feature.library.state.LibraryDisplaySettings
import eu.kanade.tachiyomi.feature.library.state.LibrarySection

/** Everything the grid needs to draw the sections; one stable object per state change. */
@Immutable
internal data class LibraryGridModel(
    val sections: List<LibrarySection>,
    val display: LibraryDisplaySettings,
    val coverRatios: Map<Long, Float>,
    val isHeaderShown: Boolean,
    /** J2K drags entries only while the library is grouped by category and nothing is filtered. */
    val isReorderable: Boolean = false,
    /** The picked works of J2K's selection mode. */
    val selectedKeys: Set<WorkKey> = emptySet(),
    /** J2K's filtered library: its headers only sort and pick. */
    val isScoped: Boolean = false,
    /** The library update that runs now, for the headers' refresh buttons. */
    val runningUpdate: LibraryUpdateRequest? = null,
    /** With one category shown, what its header offers to switch to. */
    val switcher: LibraryCategorySwitcher? = null,
) {
    val isSelecting: Boolean
        get() = selectedKeys.isNotEmpty()
}
