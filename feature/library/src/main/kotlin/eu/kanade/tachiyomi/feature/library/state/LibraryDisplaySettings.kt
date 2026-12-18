package eu.kanade.tachiyomi.feature.library.state

import androidx.compose.runtime.Immutable

@Immutable
data class LibraryDisplaySettings(
    val layout: LibraryLayout = LibraryLayout.COMFORTABLE_GRID,
    val gridSize: Float = 1f,
    val isUniformGrid: Boolean = true,
    val isStaggeredGrid: Boolean = false,
    val isOutlineOnCovers: Boolean = true,
    val isCompactGridAuthors: Boolean = false,
    val isCategoryItemCountShown: Boolean = false,
    val isCategoryUpdateButtonHidden: Boolean = true,
    val isSourceBadgeShown: Boolean = false,
    val isShowingEmptyCategoriesWhileFiltering: Boolean = false,
    val isShowingSearchSuggestions: Boolean = false,
    val isCollapsedDynamicAtBottom: Boolean = false,
    // J2K's "Large toolbar" setting (Appearance): the big title above the search card, or the card alone.
    val isLargeToolbar: Boolean = true,
    // J2K's "Hide category selector" and what a long press on it does.
    val hopperHiding: HopperHiding = HopperHiding.WHILE_SCROLLING,
    val hopperLongPress: HopperLongPress = HopperLongPress.SEARCH,
)
