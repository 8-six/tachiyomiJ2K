package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateRequest
import eu.kanade.tachiyomi.feature.library.state.LibraryCategorySwitcher
import eu.kanade.tachiyomi.feature.library.state.LibraryDisplaySettings
import eu.kanade.tachiyomi.feature.library.state.LibraryLayout
import eu.kanade.tachiyomi.feature.library.state.LibrarySection
import eu.kanade.tachiyomi.feature.library.state.layoutFor
import eu.kanade.tachiyomi.feature.library.state.sectionId

/** Everything the grid needs to draw the sections; one stable object per state change. */
@Immutable
internal data class LibraryGridModel(
    val sections: List<LibrarySection>,
    val display: LibraryDisplaySettings,
    val coverRatios: Map<Long, Float>,
    val isHeaderShown: Boolean,
    /** Works can be dragged in the categories sorted by hand, while nothing is filtered. */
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

/** Whether [section] is one row of covers: folded, or in the format that is always one. */
internal fun LibraryGridModel.isRow(section: LibrarySection): Boolean {
    val isRowLayout = display.layoutFor(section.sectionId()) == LibraryLayout.ROW

    return section.entries.isNotEmpty() &&
        if (section.isCollapsed) display.isCollapsedAsRow && !isRowLayout else isRowLayout
}

/** How many items the list holds for the works of [section]. */
internal fun LibraryGridModel.itemCount(section: LibrarySection): Int =
    when {
        isRow(section) -> 1
        section.isCollapsed -> 0
        else -> section.entries.size
    }
