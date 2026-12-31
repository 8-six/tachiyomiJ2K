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
    // Tachi only: with this on each category keeps its own layout, found by its section id.
    val isLayoutPerCategory: Boolean = false,
    // J2K's "Show all categories": off shows one category at a time, picked with the category selector.
    val isAllCategoriesShown: Boolean = true,
    // J2K's `show_all_categories_when_searching_single_category`: a search looks in every category.
    val isSearchAcrossCategories: Boolean = false,
    val categoryLayouts: Map<String, LibraryLayout> = emptyMap(),
    val isSourceBadgeShown: Boolean = false,
    val isShowingEmptyCategoriesWhileFiltering: Boolean = false,
    val isShowingSearchSuggestions: Boolean = false,
    val isCollapsedDynamicAtBottom: Boolean = false,
    // J2K's "Large toolbar" setting (Appearance): the big title above the search card, or the card alone.
    val isLargeToolbar: Boolean = true,
    /** The way to another category that stays on screen. */
    val categoryJump: LibraryCategoryJump = LibraryCategoryJump.NONE,
    /** A folded category shows its covers in one row; off, only its title. */
    val isCollapsedAsRow: Boolean = true,
)

/** The layout [sectionId] is drawn with: its own when each category keeps one, else the shared layout. */
fun LibraryDisplaySettings.layoutFor(sectionId: String): LibraryLayout =
    if (isLayoutPerCategory) categoryLayouts[sectionId] ?: layout else layout
