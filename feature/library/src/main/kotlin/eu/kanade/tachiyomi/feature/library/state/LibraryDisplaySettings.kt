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
    // Tachi only: with this on each category keeps its own layout, found by its section id.
    val isLayoutPerCategory: Boolean = false,
    // J2K's "Show all categories": off shows one category at a time, picked with the category selector.
    val isAllCategoriesShown: Boolean = true,
    // J2K's `show_all_categories_when_searching_single_category`: a search looks in every category.
    val isSearchAcrossCategories: Boolean = false,
    // J2K's "Always show current category" (`category_in_title`): the search card names the category in view.
    val isCurrentCategoryShown: Boolean = false,
    // J2K's `hide_reading_button`: the play button on a cover that opens the entry.
    val isStartReadingHidden: Boolean = false,
    val categoryLayouts: Map<String, LibraryLayout> = emptyMap(),
    val isSourceBadgeShown: Boolean = false,
    val isShowingEmptyCategoriesWhileFiltering: Boolean = false,
    val isShowingSearchSuggestions: Boolean = false,
    val isCollapsedDynamicAtBottom: Boolean = false,
    // J2K's "Large toolbar" setting (Appearance): the big title above the search card, or the card alone.
    val isLargeToolbar: Boolean = true,
    // J2K's "Hide category selector" and what a long press on it does.
    val hopperHiding: HopperHiding = HopperHiding.WHILE_SCROLLING,
    val hopperLongPress: HopperLongPress = HopperLongPress.SEARCH,
    // J2K's `hopper_gravity`: 0 start, 1 center, 2 end.
    val hopperGravity: Int = 1,
    // J2K's first-use tips, until `shown_hopper_swipe` and `shown_long_press_category` are set.
    val isHopperTipPending: Boolean = false,
    val isLongPressTipPending: Boolean = false,
)

/** The layout [sectionId] is drawn with: its own when each category keeps one, else the shared layout. */
fun LibraryDisplaySettings.layoutFor(sectionId: String): LibraryLayout =
    if (isLayoutPerCategory) categoryLayouts[sectionId] ?: layout else layout
