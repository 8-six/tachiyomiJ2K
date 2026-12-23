@file:Suppress("MagicNumber") // J2K stores these integer codes; the mapping tables mirror the legacy values.

package eu.kanade.tachiyomi.feature.library.state

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.preferences.LibraryPreferences
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.domain.library.FilterState
import eu.kanade.tachiyomi.domain.library.LibraryBadgeSettings
import eu.kanade.tachiyomi.domain.library.LibraryFilter
import eu.kanade.tachiyomi.domain.library.LibraryGrouping
import eu.kanade.tachiyomi.domain.library.LibrarySort
import eu.kanade.tachiyomi.domain.library.LibrarySorting
import eu.kanade.tachiyomi.domain.library.SeriesType
import eu.kanade.tachiyomi.domain.library.UnreadBadgeMode
import eu.kanade.tachiyomi.domain.library.UnreadFilter
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.flatMapMerge
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart

/**
 * Reads and writes the existing J2K preference keys for the Library screen.
 *
 * J2K stores the active category as category order instead of id, and keeps grouping and category
 * selection per media kind. Sorting, filters, layout and badges stay shared.
 */
@Suppress("TooManyFunctions") // One accessor per J2K preference key and media kind.
internal class LibraryPreferencesAdapter(
    private val preferences: Preferences,
) {
    private val library: LibraryPreferences
        get() = preferences

    fun read(kind: MediaKind): LibraryPreferenceSnapshot {
        val display =
            LibraryDisplaySettings(
                layout = LibraryLayout.fromStored(library.libraryLayout().get()),
                gridSize = library.gridSize().get(),
                isUniformGrid = library.uniformGrid().get(),
                isStaggeredGrid = preferences.useStaggeredGrid().get(),
                isOutlineOnCovers = library.outlineOnCovers().get(),
                isCompactGridAuthors = library.compactGridAuthors().get(),
                isCategoryItemCountShown = library.categoryNumberOfItems().get(),
                isCategoryUpdateButtonHidden = library.hideCategoryUpdateButton().get(),
                isLayoutPerCategory = library.layoutPerCategory().get(),
                isAllCategoriesShown = preferences.showAllCategories().get(),
                isSearchAcrossCategories = preferences.showAllCategoriesWhenSearchingSingleCategory().get(),
                isCurrentCategoryShown = preferences.showCategoryInTitle().get(),
                isStartReadingHidden = library.hideStartReadingButton().get(),
                hopperGravity = preferences.hopperGravity().get(),
                isHopperTipPending = !preferences.shownHopperSwipeTutorial().get(),
                isLongPressTipPending = !preferences.shownLongPressCategoryTutorial().get(),
                categoryLayouts = decodeCategoryLayouts(library.categoryLayouts().get()),
                isSourceBadgeShown = library.sourceBadge().get(),
                isShowingEmptyCategoriesWhileFiltering = library.showEmptyCategoriesWhileFiltering().get(),
                isShowingSearchSuggestions = library.showLibrarySearchSuggestions().get(),
                isCollapsedDynamicAtBottom = library.collapsedDynamicAtBottom().get(),
                isLargeToolbar = preferences.useLargeToolbar().get(),
                hopperHiding = readHopperHiding(),
                hopperLongPress =
                    HopperLongPress.entries.getOrElse(preferences.hopperLongPressAction().get()) {
                        HopperLongPress.SEARCH
                    },
            )

        return LibraryPreferenceSnapshot(
            kind = kind,
            filter = readFilter(),
            sorting = readSorting(),
            defaultCategoryOrder = preferences.defaultMangaOrder().get(),
            grouping = groupingFromStored(groupingPreference(kind).get()),
            badgeSettings = readBadgeSettings(),
            display = display,
            collapsedCategoryIds = parseCollapsedCategories(library.collapsedCategories().get()),
            collapsedDynamicGroups =
                library
                    .collapsedDynamicCategories()
                    .get()
                    .filter { it.isNotBlank() }
                    .toSet(),
            lastUsedCategoryOrder = lastCategoryPreference(kind).get(),
            isLastUsedCategoryAtTop = lastCategoryAtTopPreference(kind).get(),
            coverRatios = parseCoverRatios(library.coverRatios().get()),
            coverColors = parseCoverColors(library.coverColors().get()),
            searchSuggestion = library.librarySearchSuggestion().get().takeIf { it.isNotBlank() },
            isSmartMergeEnabled = library.smartScanlatorMerge().get(),
            filterOrder = filterOrderFromStored(preferences.filterOrder().get()),
            isFilterTutorialShown = preferences.shownFilterTutorial().get(),
        )
    }

    /**
     * Once when collected, then once per change. Each preference replays its value to a new collector, which made the
     * library rebuild once per preference at every start.
     */
    @OptIn(ExperimentalCoroutinesApi::class) // Unlimited concurrency subscribes to every preference flow.
    fun changes(): Flow<Unit> =
        preferenceFlows()
            .asFlow()
            .flatMapMerge(concurrency = Int.MAX_VALUE) { flow -> flow.drop(1) }
            .onStart { emit(Unit) }

    private fun preferenceFlows(): List<Flow<Unit>> =
        listOf(
            preferences.groupLibraryBy(),
            preferences.novelGroupLibraryBy(),
            preferences.lastUsedCategory(),
            preferences.novelLastUsedCategory(),
            preferences.lastUsedCategoryAtTop(),
            preferences.novelLastUsedCategoryAtTop(),
            preferences.libraryLayout(),
            preferences.gridSize(),
            preferences.uniformGrid(),
            preferences.useStaggeredGrid(),
            preferences.outlineOnCovers(),
            preferences.compactGridAuthors(),
            preferences.sourceBadge(),
            preferences.downloadBadge(),
            preferences.languageBadge(),
            preferences.unreadBadgeType(),
            preferences.categoryNumberOfItems(),
            preferences.hideCategoryUpdateButton(),
            preferences.layoutPerCategory(),
            preferences.showAllCategories(),
            preferences.showAllCategoriesWhenSearchingSingleCategory(),
            preferences.showCategoryInTitle(),
            preferences.hideStartReadingButton(),
            preferences.categoryLayouts(),
            preferences.showEmptyCategoriesWhileFiltering(),
            preferences.showLibrarySearchSuggestions(),
            preferences.librarySearchSuggestion(),
            preferences.collapsedCategories(),
            preferences.collapsedDynamicCategories(),
            preferences.collapsedDynamicAtBottom(),
            preferences.coverRatios(),
            preferences.coverColors(),
            preferences.filterDownloaded(),
            preferences.filterUnread(),
            preferences.filterCompleted(),
            preferences.filterBookmarked(),
            preferences.filterTracked(),
            preferences.filterMangaType(),
            preferences.filterOrder(),
            preferences.shownFilterTutorial(),
            preferences.librarySortingMode(),
            preferences.librarySortingAscending(),
            preferences.removeArticles(),
            preferences.defaultMangaOrder(),
            preferences.smartScanlatorMerge(),
            preferences.useLargeToolbar(),
            preferences.hideHopper(),
            preferences.autohideHopper(),
            preferences.hopperLongPressAction(),
            preferences.hopperGravity(),
            preferences.shownHopperSwipeTutorial(),
            preferences.shownLongPressCategoryTutorial(),
        ).map { preference -> preference.changes().map { } }

    fun lastUsedCategoryOrder(kind: MediaKind): Int = lastCategoryPreference(kind).get()

    fun setLastUsedCategory(
        kind: MediaKind,
        order: Int,
    ) {
        lastCategoryPreference(kind).set(order)
    }

    fun setLastUsedCategoryAtTop(
        kind: MediaKind,
        isAtTop: Boolean,
    ) {
        lastCategoryAtTopPreference(kind).set(isAtTop)
    }

    fun setGrouping(
        kind: MediaKind,
        grouping: LibraryGrouping,
    ) {
        groupingPreference(kind).set(groupingToStored(grouping))
    }

    fun setFilter(filter: LibraryFilter) {
        library.filterUnread().set(filter.unread.ordinal)
        library.filterDownloaded().set(filter.downloaded.ordinal)
        library.filterCompleted().set(filter.completed.ordinal)
        library.filterTracked().set(filter.tracked.ordinal)
        library.filterBookmarked().set(filter.bookmarked.ordinal)
        library.filterMangaType().set(seriesTypeToStored(filter.seriesType))
    }

    fun setFilterOrder(order: List<LibraryFilterItem>) {
        preferences.filterOrder().set(filterOrderToStored(order))
    }

    fun setFilterTutorialShown(isShown: Boolean) {
        preferences.shownFilterTutorial().set(isShown)
    }

    fun setSorting(sorting: LibrarySorting) {
        library.librarySortingMode().set(sortingToStored(sorting.sort))
        library.librarySortingAscending().set(sorting.isAscending)
        preferences.removeArticles().set(sorting.isTitleArticlesRemoved)
    }

    /** J2K's `default_manga_order`: a category sort letter, or the dragged works' ids joined by slashes. */
    fun setDefaultCategoryOrder(stored: String) {
        preferences.defaultMangaOrder().set(stored)
    }

    fun setSearchSuggestion(suggestion: String?) {
        library.librarySearchSuggestion().set(suggestion.orEmpty())
    }

    /** Whether J2K would pick a new search hint now: hints are on and the last is two hours old. */
    fun isSearchSuggestionDue(nowMillis: Long): Boolean =
        library.showLibrarySearchSuggestions().get() &&
            nowMillis >= library.lastLibrarySuggestion().get() + SEARCH_SUGGESTION_INTERVAL_MILLIS

    fun saveSearchSuggestion(
        suggestion: String,
        nowMillis: Long,
    ) {
        library.librarySearchSuggestion().set(suggestion)
        library.lastLibrarySuggestion().set(nowMillis)
    }

    fun setBadgeSettings(settings: LibraryBadgeSettings) {
        library.unreadBadgeType().set(settings.unreadMode.ordinal)
        library.downloadBadge().set(settings.isDownloadBadgeShown)
        library.languageBadge().set(settings.isLanguageBadgeShown)
    }

    fun setDisplay(settings: LibraryDisplaySettings) {
        library.libraryLayout().set(settings.layout.storedValue)
        library.gridSize().set(settings.gridSize)
        library.uniformGrid().set(settings.isUniformGrid)
        preferences.useStaggeredGrid().set(settings.isStaggeredGrid)
        library.outlineOnCovers().set(settings.isOutlineOnCovers)
        library.compactGridAuthors().set(settings.isCompactGridAuthors)
        library.categoryNumberOfItems().set(settings.isCategoryItemCountShown)
        library.hideCategoryUpdateButton().set(settings.isCategoryUpdateButtonHidden)
        library.layoutPerCategory().set(settings.isLayoutPerCategory)
        preferences.showAllCategories().set(settings.isAllCategoriesShown)
        preferences.showAllCategoriesWhenSearchingSingleCategory().set(settings.isSearchAcrossCategories)
        preferences.showCategoryInTitle().set(settings.isCurrentCategoryShown)
        library.hideStartReadingButton().set(settings.isStartReadingHidden)
        library.categoryLayouts().set(encodeCategoryLayouts(settings.categoryLayouts))
        library.sourceBadge().set(settings.isSourceBadgeShown)
        library.showEmptyCategoriesWhileFiltering().set(settings.isShowingEmptyCategoriesWhileFiltering)
        library.showLibrarySearchSuggestions().set(settings.isShowingSearchSuggestions)
        library.collapsedDynamicAtBottom().set(settings.isCollapsedDynamicAtBottom)
        preferences.hideHopper().set(settings.hopperHiding == HopperHiding.ALWAYS)
        preferences.autohideHopper().set(settings.hopperHiding == HopperHiding.WHILE_SCROLLING)
        preferences.hopperLongPressAction().set(settings.hopperLongPress.ordinal)
        preferences.hopperGravity().set(settings.hopperGravity)
        preferences.shownHopperSwipeTutorial().set(!settings.isHopperTipPending)
        preferences.shownLongPressCategoryTutorial().set(!settings.isLongPressTipPending)
    }

    // J2K stores it as two flags: hidden for good wins, then hidden while scrolling, else never hidden.
    private fun readHopperHiding(): HopperHiding =
        when {
            preferences.hideHopper().get() -> HopperHiding.ALWAYS
            preferences.autohideHopper().get() -> HopperHiding.WHILE_SCROLLING
            else -> HopperHiding.NEVER
        }

    fun setCollapsedCategories(ids: Set<Long>) {
        library.collapsedCategories().set(ids.mapTo(mutableSetOf()) { id -> id.toString() })
    }

    fun setCollapsedDynamicGroups(keys: Set<String>) {
        library.collapsedDynamicCategories().set(keys.toMutableSet())
    }

    fun setCoverRatios(ratios: Map<Long, Float>) {
        library.coverRatios().set(
            ratios
                .filterValues(::isValidCoverRatio)
                .mapTo(mutableSetOf()) { (id, ratio) -> "$id|$ratio" },
        )
    }

    fun setCoverColors(colors: Map<Long, LibraryCoverColors>) {
        library.coverColors().set(
            colors.mapTo(mutableSetOf()) { (id, value) -> "$id|${value.dominant}|${value.text}" },
        )
    }

    private fun readFilter(): LibraryFilter =
        LibraryFilter(
            unread = UnreadFilter.entries.getOrNull(library.filterUnread().get()) ?: UnreadFilter.IGNORE,
            downloaded = filterState(library.filterDownloaded().get()),
            completed = filterState(library.filterCompleted().get()),
            tracked = filterState(library.filterTracked().get()),
            bookmarked = filterState(library.filterBookmarked().get()),
            seriesType = seriesTypeFromStored(library.filterMangaType().get()),
        )

    private fun readSorting(): LibrarySorting =
        LibrarySorting(
            sort = sortFromStored(library.librarySortingMode().get()),
            isAscending = library.librarySortingAscending().get(),
            isTitleArticlesRemoved = preferences.removeArticles().get(),
        )

    private fun readBadgeSettings(): LibraryBadgeSettings =
        LibraryBadgeSettings(
            unreadMode = UnreadBadgeMode.entries.getOrNull(library.unreadBadgeType().get()) ?: UnreadBadgeMode.COUNT,
            isDownloadBadgeShown = library.downloadBadge().get(),
            isLanguageBadgeShown = library.languageBadge().get(),
        )

    private fun groupingPreference(kind: MediaKind) =
        if (kind == MediaKind.NOVEL) {
            preferences.novelGroupLibraryBy()
        } else {
            preferences.groupLibraryBy()
        }

    private fun lastCategoryPreference(kind: MediaKind) =
        if (kind == MediaKind.NOVEL) {
            preferences.novelLastUsedCategory()
        } else {
            preferences.lastUsedCategory()
        }

    private fun lastCategoryAtTopPreference(kind: MediaKind) =
        if (kind == MediaKind.NOVEL) {
            preferences.novelLastUsedCategoryAtTop()
        } else {
            preferences.lastUsedCategoryAtTop()
        }
}

internal fun groupingFromStored(value: Int): LibraryGrouping =
    when (value) {
        0 -> LibraryGrouping.CATEGORY
        1 -> LibraryGrouping.TAG
        2 -> LibraryGrouping.SOURCE
        3 -> LibraryGrouping.STATUS
        4 -> LibraryGrouping.TRACKING_STATUS
        5 -> LibraryGrouping.UNGROUPED
        6 -> LibraryGrouping.AUTHOR
        7 -> LibraryGrouping.LANGUAGE
        else -> LibraryGrouping.CATEGORY
    }

internal fun groupingToStored(grouping: LibraryGrouping): Int =
    when (grouping) {
        LibraryGrouping.CATEGORY -> 0
        LibraryGrouping.TAG -> 1
        LibraryGrouping.SOURCE -> 2
        LibraryGrouping.STATUS -> 3
        LibraryGrouping.TRACKING_STATUS -> 4
        LibraryGrouping.UNGROUPED -> 5
        LibraryGrouping.AUTHOR -> 6
        LibraryGrouping.LANGUAGE -> 7
    }

private fun sortFromStored(value: Int): LibrarySort =
    when (value) {
        0 -> LibrarySort.TITLE
        1 -> LibrarySort.LAST_READ
        2 -> LibrarySort.LATEST_CHAPTER
        3 -> LibrarySort.UNREAD
        4 -> LibrarySort.TOTAL_CHAPTERS
        5 -> LibrarySort.DATE_ADDED
        6 -> LibrarySort.DATE_FETCHED
        7 -> LibrarySort.DRAG_AND_DROP
        8 -> LibrarySort.RANDOM
        9 -> LibrarySort.AUTHOR
        10 -> LibrarySort.ARTIST
        11 -> LibrarySort.SOURCE
        else -> LibrarySort.TITLE
    }

private fun sortingToStored(sort: LibrarySort): Int =
    when (sort) {
        LibrarySort.TITLE -> 0
        LibrarySort.LAST_READ -> 1
        LibrarySort.LATEST_CHAPTER -> 2
        LibrarySort.UNREAD -> 3
        LibrarySort.TOTAL_CHAPTERS -> 4
        LibrarySort.DATE_ADDED -> 5
        LibrarySort.DATE_FETCHED -> 6
        LibrarySort.DRAG_AND_DROP -> 7
        LibrarySort.RANDOM -> 8
        LibrarySort.AUTHOR -> 9
        LibrarySort.ARTIST -> 10
        LibrarySort.SOURCE -> 11
    }

private fun filterState(value: Int): FilterState = FilterState.entries.getOrNull(value) ?: FilterState.IGNORE

private fun seriesTypeFromStored(value: Int): SeriesType? =
    when (value) {
        1 -> SeriesType.MANGA
        2 -> SeriesType.MANHWA
        3 -> SeriesType.MANHUA
        4 -> SeriesType.COMIC
        5 -> SeriesType.WEBTOON
        else -> null
    }

private fun seriesTypeToStored(seriesType: SeriesType?): Int =
    when (seriesType) {
        null -> 0
        SeriesType.MANGA -> 1
        SeriesType.MANHWA -> 2
        SeriesType.MANHUA -> 3
        SeriesType.COMIC -> 4
        SeriesType.WEBTOON -> 5
    }

private fun parseCollapsedCategories(values: Set<String>): Set<Long> =
    values.mapNotNullTo(mutableSetOf()) { value -> value.toLongOrNull() }

private fun parseCoverRatios(values: Set<String>): Map<Long, Float> =
    buildMap {
        for (value in values) {
            val parts = value.split("|")
            val id = parts.firstOrNull()?.toLongOrNull()
            val ratio = parts.lastOrNull()?.toFloatOrNull()

            if (id != null && ratio != null && isValidCoverRatio(ratio)) {
                put(id, ratio)
            }
        }
    }

internal fun isValidCoverRatio(ratio: Float): Boolean = ratio.isFinite() && ratio > 0f

private fun parseCoverColors(values: Set<String>): Map<Long, LibraryCoverColors> =
    buildMap {
        for (value in values) {
            val parts = value.split("|")
            val id = parts.firstOrNull()?.toLongOrNull()
            val color = parts.getOrNull(1)?.toIntOrNull()
            val text = parts.getOrNull(2)?.toIntOrNull() ?: 0

            if (id != null && color != null) {
                put(id, LibraryCoverColors(dominant = color, text = text))
            }
        }
    }
