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
    val isSourceBadgeShown: Boolean = false,
    val isShowingEmptyCategoriesWhileFiltering: Boolean = false,
    val isShowingSearchSuggestions: Boolean = false,
    val isCollapsedDynamicAtBottom: Boolean = false,
)
