// J2K stores these integer codes; the mapping tables mirror the legacy values.
@file:Suppress("MagicNumber", "TooManyFunctions")

package eu.kanade.tachiyomi.feature.library.state

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.preferences.LibraryPreferences
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.domain.library.FilterState
import eu.kanade.tachiyomi.domain.library.LibraryBadgeSettings
import eu.kanade.tachiyomi.domain.library.LibraryCategory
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
 * J2K stores the active category as category order instead of id. It kept a grouping and a category for the novels
 * apart; the library that holds both follows the manga ones.
 */
@Suppress("TooManyFunctions") // One accessor per J2K preference key.
internal class LibraryPreferencesAdapter(
    private val preferences: Preferences,
) {
    private val library: LibraryPreferences
        get() = preferences

    fun read(): LibraryPreferenceSnapshot {
        val display =
            LibraryDisplaySettings(
                layout = LibraryLayout.fromStored(library.libraryLayout().get()),
                gridSize = library.gridSize().get(),
                isUniformGrid = library.uniformGrid().get(),
                isStaggeredGrid = preferences.useStaggeredGrid().get(),
                isOutlineOnCovers = library.outlineOnCovers().get(),
                isCompactGridAuthors = library.compactGridAuthors().get(),
                isLayoutPerCategory = library.layoutPerCategory().get(),
                isAllCategoriesShown = preferences.showAllCategories().get(),
                isSearchAcrossCategories = preferences.showAllCategoriesWhenSearchingSingleCategory().get(),
                categoryLayouts = decodeCategoryLayouts(library.categoryLayouts().get()),
                isSourceBadgeShown = library.sourceBadge().get(),
                isShowingEmptyCategoriesWhileFiltering = library.showEmptyCategoriesWhileFiltering().get(),
                isShowingSearchSuggestions = library.showLibrarySearchSuggestions().get(),
                isCollapsedDynamicAtBottom = library.collapsedDynamicAtBottom().get(),
                isLargeToolbar = preferences.useLargeToolbar().get(),
                categoryJump = LibraryCategoryJump.fromStored(library.libraryCategoryJump().get()),
                isCollapsedAsRow = library.collapsedCategoriesAsRow().get(),
            )

        return LibraryPreferenceSnapshot(
            filter = readFilter(),
            sorting = readSorting(),
            defaultCategoryOrder = preferences.defaultMangaOrder().get(),
            grouping = groupingFromStored(preferences.groupLibraryBy().get()),
            badgeSettings = readBadgeSettings(),
            display = display,
            collapsedCategoryIds = parseCategoryIds(library.collapsedCategories().get()),
            hiddenCategoryIds = parseCategoryIds(library.hiddenLibraryCategories().get()),
            collapsedDynamicGroups =
                library
                    .collapsedDynamicCategories()
                    .get()
                    .filter { it.isNotBlank() }
                    .toSet(),
            lastUsedCategoryOrder = preferences.lastUsedCategory().get(),
            isLastUsedCategoryAtTop = preferences.lastUsedCategoryAtTop().get(),
            coverRatios = parseCoverRatios(library.coverRatios().get()),
            coverColors = parseCoverColors(library.coverColors().get()),
            searchSuggestion = library.librarySearchSuggestion().get().takeIf { it.isNotBlank() },
            isSmartMergeEnabled = library.smartScanlatorMerge().get(),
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
            preferences.lastUsedCategory(),
            preferences.lastUsedCategoryAtTop(),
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
            preferences.layoutPerCategory(),
            preferences.showAllCategories(),
            preferences.showAllCategoriesWhenSearchingSingleCategory(),
            preferences.categoryLayouts(),
            preferences.showEmptyCategoriesWhileFiltering(),
            preferences.showLibrarySearchSuggestions(),
            preferences.librarySearchSuggestion(),
            preferences.collapsedCategories(),
            preferences.collapsedDynamicCategories(),
            preferences.hiddenLibraryCategories(),
            preferences.collapsedDynamicAtBottom(),
            preferences.coverRatios(),
            preferences.coverColors(),
            preferences.filterDownloaded(),
            preferences.filterUnread(),
            preferences.filterCompleted(),
            preferences.filterBookmarked(),
            preferences.filterTracked(),
            preferences.filterMangaType(),
            preferences.filterMediaKind(),
            preferences.librarySortingMode(),
            preferences.librarySortingAscending(),
            preferences.removeArticles(),
            preferences.defaultMangaOrder(),
            preferences.smartScanlatorMerge(),
            preferences.useLargeToolbar(),
            preferences.libraryCategoryJump(),
            preferences.collapsedCategoriesAsRow(),
        ).map { preference -> preference.changes().map { } }

    /** Makes the category that the reader chose to open the library on the one last seen. */
    fun openOnChosen(categories: List<LibraryCategory>) {
        val hidden = parseCategoryIds(library.hiddenLibraryCategories().get())
        val id = library.libraryOpeningCategory().get().toLong()
        val chosen = categories.firstOrNull { category -> category.id == id && category.id !in hidden } ?: return

        setLastUsedCategory(chosen.order)
        setLastUsedCategoryAtTop(chosen.id == categories.firstOrNull { category -> category.id !in hidden }?.id)
    }

    fun setLastUsedCategory(order: Int) {
        preferences.lastUsedCategory().set(order)
    }

    fun setLastUsedCategoryAtTop(isAtTop: Boolean) {
        preferences.lastUsedCategoryAtTop().set(isAtTop)
    }

    fun setGrouping(grouping: LibraryGrouping) {
        preferences.groupLibraryBy().set(groupingToStored(grouping))
    }

    fun setFilter(filter: LibraryFilter) {
        library.filterUnread().set(filter.unread.ordinal)
        library.filterDownloaded().set(filter.downloaded.ordinal)
        library.filterCompleted().set(filter.completed.ordinal)
        library.filterTracked().set(filter.tracked.ordinal)
        library.filterBookmarked().set(filter.bookmarked.ordinal)
        library.filterMangaType().set(seriesTypeToStored(filter.seriesType))
        library.filterMediaKind().set(mediaKindToStored(filter.mediaKind))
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
        library.layoutPerCategory().set(settings.isLayoutPerCategory)
        preferences.showAllCategories().set(settings.isAllCategoriesShown)
        preferences.showAllCategoriesWhenSearchingSingleCategory().set(settings.isSearchAcrossCategories)
        library.categoryLayouts().set(encodeCategoryLayouts(settings.categoryLayouts))
        library.sourceBadge().set(settings.isSourceBadgeShown)
        library.showEmptyCategoriesWhileFiltering().set(settings.isShowingEmptyCategoriesWhileFiltering)
        library.showLibrarySearchSuggestions().set(settings.isShowingSearchSuggestions)
        library.collapsedDynamicAtBottom().set(settings.isCollapsedDynamicAtBottom)
        library.libraryCategoryJump().set(settings.categoryJump.ordinal)
        library.collapsedCategoriesAsRow().set(settings.isCollapsedAsRow)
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
            mediaKind = mediaKindFromStored(library.filterMediaKind().get()),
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
        8 -> LibraryGrouping.MEDIA_KIND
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
        LibraryGrouping.MEDIA_KIND -> 8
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

private fun mediaKindFromStored(value: Int): MediaKind? =
    when (value) {
        1 -> MediaKind.MANGA
        2 -> MediaKind.NOVEL
        else -> null
    }

private fun mediaKindToStored(kind: MediaKind?): Int =
    when (kind) {
        null -> 0
        MediaKind.MANGA -> 1
        MediaKind.NOVEL -> 2
    }

private fun parseCategoryIds(values: Set<String>): Set<Long> =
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
