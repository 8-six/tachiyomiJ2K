@file:Suppress("TooManyFunctions") // Pure section, tab and ordering helpers for the library derivation.

package eu.kanade.tachiyomi.feature.library.state

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.LibraryBadges
import eu.kanade.tachiyomi.domain.library.LibraryCategory
import eu.kanade.tachiyomi.domain.library.LibraryDefaultOrder
import eu.kanade.tachiyomi.domain.library.LibraryEntry
import eu.kanade.tachiyomi.domain.library.LibraryFilter
import eu.kanade.tachiyomi.domain.library.LibraryGroup
import eu.kanade.tachiyomi.domain.library.LibraryGroupKey
import eu.kanade.tachiyomi.domain.library.LibraryGrouping
import eu.kanade.tachiyomi.domain.library.LibraryQuery
import eu.kanade.tachiyomi.domain.library.LibrarySearch
import eu.kanade.tachiyomi.domain.library.LibrarySmartMergeSettings
import eu.kanade.tachiyomi.domain.library.LibrarySort
import eu.kanade.tachiyomi.domain.library.LibrarySorting
import eu.kanade.tachiyomi.domain.library.NaturalOrderComparator
import eu.kanade.tachiyomi.domain.library.SeriesType
import eu.kanade.tachiyomi.domain.library.applySmartMerge
import eu.kanade.tachiyomi.domain.library.arrange
import eu.kanade.tachiyomi.domain.library.filtered
import eu.kanade.tachiyomi.domain.library.matches
import eu.kanade.tachiyomi.domain.library.matching
import eu.kanade.tachiyomi.domain.library.sorting

private const val DYNAMIC_CATEGORY_SPLITTER = "▄╪\t▄╪\t▄"

internal fun buildLibraryUiState(
    current: LibraryUiState,
    content: LibraryContentData,
): LibraryUiState {
    val matched = matchedEntries(current, content)

    if (current.scope == null) return withSections(current = current, content = content, matched = matched)

    val counts =
        matched
            .distinctBy { entry -> entry.key }
            .groupingBy { entry -> entry.kind }
            .eachCount()
    // A scope can hold only novels, which must not open on an empty manga page.
    val kind = if (current.selectedKind in counts) current.selectedKind else counts.keys.firstOrNull()
    val scoped = current.copy(selectedKind = kind ?: current.selectedKind, scopeCounts = counts)

    return withSections(current = scoped, content = content, matched = matched)
}

private fun matchedEntries(
    current: LibraryUiState,
    content: LibraryContentData,
): List<LibraryEntry> {
    val settings = LibrarySmartMergeSettings(isEnabledGlobally = content.isSmartMergeEnabled)
    val scope = current.scope
    val scoped = if (scope == null) content.entries else content.entries.filter { entry -> scope.matches(entry) }
    val filter = if (scope == null) current.filter.copy(mediaKind = null) else LibraryFilter()
    val search = LibrarySearch.parse(current.searchQuery)

    return search.matching(filter.filtered(scoped.map { entry -> entry.applySmartMerge(settings) }))
}

private fun withSections(
    current: LibraryUiState,
    content: LibraryContentData,
    matched: List<LibraryEntry>,
): LibraryUiState {
    val settings = LibrarySmartMergeSettings(isEnabledGlobally = content.isSmartMergeEnabled)
    val mangaTabs = tabs(content.mangaCategories, matched.filter { entry -> entry.kind == MediaKind.MANGA }, current)
    val novelTabs = tabs(content.novelCategories, matched.filter { entry -> entry.kind == MediaKind.NOVEL }, current)
    val currentTabs = if (current.selectedKind == MediaKind.MANGA) mangaTabs else novelTabs

    val selectedManga = current.selectedMangaCategoryId?.takeIf { id -> mangaTabs.holds(id) }
    val selectedNovel = current.selectedNovelCategoryId?.takeIf { id -> novelTabs.holds(id) }
    val selectedCategoryId =
        when (current.selectedKind) {
            MediaKind.MANGA -> selectedManga
            MediaKind.NOVEL -> selectedNovel
        }

    val matching = matched.filter { entry -> entry.kind == current.selectedKind }
    // J2K narrows to one category only with every category hidden and grouped by category; a search looks in all of
    // them when the reader asked for it.
    val isByCategory = current.isOneCategoryShown()
    val isSearchingAll = isByCategory && current.searchQuery.isNotBlank() && current.display.isSearchAcrossCategories
    val switcher =
        categorySwitcher(
            tabs = currentTabs,
            matching = matching,
            hasUncategorized = content.hasUncategorized(current),
            selectedId = selectedCategoryId,
        ).takeIf { isByCategory && !isSearchingAll }

    val arranged =
        arrangeSections(
            current = current,
            matchingEntries = matching,
            selectedCategoryId = switcher?.currentId,
            visibleTabs = currentTabs,
            smartMergeSettings = settings,
        )
    val sections =
        when {
            // J2K unfolds everything for a search that looks in every category.
            isSearchingAll -> {
                arranged.unfolded()
            }

            switcher != null -> {
                shownCategory(
                    current = current,
                    tabs = currentTabs,
                    switcher = switcher,
                    arranged = arranged,
                )
            }

            else -> {
                arranged
            }
        }

    return current.copy(
        mangaCategories = mangaTabs,
        novelCategories = novelTabs,
        selectedMangaCategoryId = selectedManga,
        selectedNovelCategoryId = selectedNovel,
        sections = sections,
        categorySwitcher = switcher,
        filterOptions = filterOptions(content.entries.filter { entry -> entry.kind == current.selectedKind }),
    )
}

/** J2K's one category at a time: "show all categories" off and grouped by category. */
internal fun LibraryUiState.isOneCategoryShown(): Boolean =
    scope == null && !display.isAllCategoriesShown && grouping == LibraryGrouping.CATEGORY

private fun List<LibraryCategoryTab>.holds(id: Long): Boolean =
    id == UNCATEGORIZED_CATEGORY_ID || any { tab -> tab.id == id }

private fun LibraryEntry.categoryId(): Long = details.category?.id ?: UNCATEGORIZED_CATEGORY_ID

private fun LibraryContentData.hasUncategorized(current: LibraryUiState): Boolean =
    entries.any { entry -> entry.kind == current.selectedKind && entry.details.category == null }

// J2K keeps the picked category, else the default one, else the first. With one there is nothing to switch.
private fun categorySwitcher(
    tabs: List<LibraryCategoryTab>,
    matching: List<LibraryEntry>,
    hasUncategorized: Boolean,
    selectedId: Long?,
): LibraryCategorySwitcher? {
    val default =
        LibraryCategoryChoice(
            id = UNCATEGORIZED_CATEGORY_ID,
            name = null,
            count = matching.count { entry -> entry.details.category == null },
        )
    val choices =
        tabs.map { tab -> LibraryCategoryChoice(id = tab.id, name = tab.displayName, count = tab.itemCount) } +
            listOfNotNull(default.takeIf { hasUncategorized })

    if (choices.size <= 1) return null

    val picked = choices.indexOfFirst { choice -> choice.id == selectedId }
    val fallback = choices.indexOfFirst { choice -> choice.id == UNCATEGORIZED_CATEGORY_ID && choice.count > 0 }
    val current = picked.takeIf { it >= 0 } ?: fallback.coerceAtLeast(0)

    return LibraryCategorySwitcher(choices = choices, current = current)
}

private fun List<LibrarySection>.unfolded(): List<LibrarySection> = map { section -> section.copy(isCollapsed = false) }

// A header here picks a category instead of folding it, so the one shown is never left folded, nor without a header.
private fun shownCategory(
    current: LibraryUiState,
    tabs: List<LibraryCategoryTab>,
    switcher: LibraryCategorySwitcher,
    arranged: List<LibrarySection>,
): List<LibrarySection> = arranged.ifEmpty { listOf(emptyCategorySection(current, tabs, switcher)) }.unfolded()

private fun emptyCategorySection(
    current: LibraryUiState,
    tabs: List<LibraryCategoryTab>,
    switcher: LibraryCategorySwitcher,
): LibrarySection {
    val tab = tabs.firstOrNull { shown -> shown.id == switcher.currentId }
    val category =
        tab?.let { shown ->
            LibraryCategory(
                id = shown.id,
                name = shown.name,
                order = shown.order,
                mangaSort = shown.mangaSort,
                parentName = shown.parentName,
            )
        }

    return LibrarySection(
        key = LibraryGroupKey.Category(category),
        title = category?.name,
        collapseKey = switcher.currentId.toString(),
        sorting = category?.sorting(current.sorting) ?: current.sorting,
    )
}

internal fun dynamicCollapseKey(
    grouping: LibraryGrouping,
    key: LibraryGroupKey,
): String? {
    val prefix = groupingToStored(grouping)
    val value =
        when (key) {
            is LibraryGroupKey.Category,
            LibraryGroupKey.All,
            -> return null

            is LibraryGroupKey.Tag -> key.name.orEmpty()

            is LibraryGroupKey.Source -> key.sourceId.toString()

            is LibraryGroupKey.Publication -> key.status.name

            is LibraryGroupKey.Tracking -> key.status?.name.orEmpty()

            is LibraryGroupKey.Author -> key.name.orEmpty()

            is LibraryGroupKey.Language -> key.languageTag.orEmpty()
        }

    return prefix.toString() + DYNAMIC_CATEGORY_SPLITTER + value
}

private fun arrangeSections(
    current: LibraryUiState,
    matchingEntries: List<LibraryEntry>,
    selectedCategoryId: Long?,
    visibleTabs: List<LibraryCategoryTab>,
    smartMergeSettings: LibrarySmartMergeSettings,
): List<LibrarySection> {
    val scopedEntries =
        if (selectedCategoryId == null) {
            matchingEntries
        } else {
            matchingEntries.filter { entry -> entry.categoryId() == selectedCategoryId }
        }

    val queryEntries =
        if (current.grouping == LibraryGrouping.CATEGORY) {
            scopedEntries
        } else {
            scopedEntries.distinctBy { entry -> entry.key }
        }

    val query =
        LibraryQuery(
            sorting = current.sorting,
            grouping = current.grouping,
            defaultOrder = current.shownDefaultOrder(),
        )
    val groups =
        query.arrange(
            entries = queryEntries,
            categoryManualOrder = categoryManualOrder(queryEntries),
            smartMergeSettings = smartMergeSettings,
        )
    val sections = groups.map { group -> group.toSection(current) }

    return withEmptyCategorySections(
        current = current,
        sections = sections,
        selectedCategoryId = selectedCategoryId,
        visibleTabs = visibleTabs,
    )
}

private fun withEmptyCategorySections(
    current: LibraryUiState,
    sections: List<LibrarySection>,
    selectedCategoryId: Long?,
    visibleTabs: List<LibraryCategoryTab>,
): List<LibrarySection> {
    // A search lists only the categories it found something in, as J2K does; the option is about filters.
    val isShowingEmpty =
        current.grouping == LibraryGrouping.CATEGORY &&
            current.isFilterActive &&
            current.searchQuery.isBlank() &&
            current.display.isShowingEmptyCategoriesWhileFiltering

    if (!isShowingEmpty) {
        return orderSections(current, sections)
    }

    val presentIds =
        sections
            .mapNotNull { section -> (section.key as? LibraryGroupKey.Category)?.category?.id }
            .toSet()
    val emptySections =
        visibleTabs
            .filter { tab -> tab.id !in presentIds && (selectedCategoryId == null || tab.id == selectedCategoryId) }
            .map { tab ->
                val category =
                    LibraryCategory(
                        id = tab.id,
                        name = tab.name,
                        order = tab.order,
                        mangaSort = tab.mangaSort,
                        parentName = tab.parentName,
                    )

                LibrarySection(
                    key = LibraryGroupKey.Category(category),
                    title = tab.name,
                    collapseKey = tab.id.toString(),
                    isCollapsed = tab.id in current.collapsedCategoryIds,
                    sorting = category.sorting(current.sorting),
                )
            }

    return orderSections(current, sections + emptySections)
}

private fun orderSections(
    current: LibraryUiState,
    sections: List<LibrarySection>,
): List<LibrarySection> =
    when {
        current.grouping == LibraryGrouping.CATEGORY -> {
            sections.sortedWith(::compareCategorySections)
        }

        current.display.isCollapsedDynamicAtBottom -> {
            sections.filterNot { section -> section.isCollapsed } + sections.filter { section -> section.isCollapsed }
        }

        else -> {
            sections
        }
    }

private fun compareCategorySections(
    first: LibrarySection,
    second: LibrarySection,
): Int {
    val firstCategory = (first.key as? LibraryGroupKey.Category)?.category
    val secondCategory = (second.key as? LibraryGroupKey.Category)?.category

    return when {
        firstCategory == secondCategory -> 0
        firstCategory == null -> 1
        secondCategory == null -> -1
        firstCategory.order != secondCategory.order -> firstCategory.order.compareTo(secondCategory.order)
        else -> NaturalOrderComparator.compare(first = firstCategory.name, second = secondCategory.name)
    }
}

private fun tabs(
    categories: List<LibraryCategory>,
    matchingEntries: List<LibraryEntry>,
    current: LibraryUiState,
): List<LibraryCategoryTab> {
    val tabs =
        categories
            .sortedWith(compareBy<LibraryCategory> { category -> category.order }.thenBy { category -> category.name })
            .map { category ->
                LibraryCategoryTab(
                    id = category.id,
                    name = category.name,
                    order = category.order,
                    mangaSort = category.mangaSort,
                    itemCount = matchingEntries.count { entry -> entry.details.category?.id == category.id },
                    isCollapsed = category.id in current.collapsedCategoryIds,
                    parentName = category.parentName,
                )
            }

    // A search looks inside the shown category, so it must not take that category off the selector.
    val isSearchingShown = current.isOneCategoryShown() && current.searchQuery.isNotBlank()
    val isHidingEmpty =
        current.isFilterActive && !current.display.isShowingEmptyCategoriesWhileFiltering && !isSearchingShown

    return if (isHidingEmpty) tabs.filter { tab -> tab.itemCount > 0 } else tabs
}

private fun categoryManualOrder(entries: List<LibraryEntry>): Map<Long, Map<WorkKey, Int>> {
    val order = mutableMapOf<Long, MutableMap<WorkKey, Int>>()

    for (entry in entries) {
        val categoryId = entry.details.category?.id
        val position = entry.categoryPosition

        if (categoryId != null && position != null) {
            order.getOrPut(categoryId) { mutableMapOf() }[entry.key] = position
        }
    }

    return order
}

// Only the grouping by category has a default category.
private fun LibraryUiState.shownDefaultOrder(): LibraryDefaultOrder =
    if (grouping == LibraryGrouping.CATEGORY) {
        defaultCategoryOrder(stored = defaultCategoryOrder, entries = content?.entries.orEmpty())
    } else {
        LibraryDefaultOrder()
    }

private fun LibraryGroup.toSection(current: LibraryUiState): LibrarySection {
    val isCategory = key is LibraryGroupKey.Category
    val category = (key as? LibraryGroupKey.Category)?.category
    val categoryId = category?.id ?: UNCATEGORIZED_CATEGORY_ID
    val collapseKey =
        if (isCategory) {
            categoryId.toString()
        } else {
            dynamicCollapseKey(current.grouping, key)
        }

    val isCollapsed =
        when {
            isCategory -> categoryId in current.collapsedCategoryIds
            collapseKey != null -> collapseKey in current.collapsedDynamicGroups
            else -> false
        }

    val librarySorting =
        if (isCategory && category == null) current.shownDefaultOrder().sorting(current.sorting) else current.sorting
    val effectiveSorting = effectiveSorting(category = category, entries = entries, default = librarySorting)
    val items =
        entries.mapIndexed { index, entry ->
            LibraryEntryItem(
                id = entry.id,
                key = entry.key,
                title = entry.title,
                kind = entry.kind,
                author = entry.details.credits.author,
                artist = entry.details.credits.artist,
                coverUrl = entry.details.cover.thumbnailUrl,
                hasCustomCover = entry.details.cover.hasCustomCover,
                customCoverRevision = entry.details.cover.customCoverRevision,
                category = entry.details.category,
                categoryPosition = entry.categoryPosition,
                position = index,
                readCount = entry.readCount,
                totalCount = entry.totalChapters,
                unreadCount = entry.unreadCount,
                bookmarkCount = entry.bookmarkCount,
                sourceName = entry.details.source.name,
                languageTag = entry.details.source.languageTag,
                tags = entry.details.content.tags,
                badge = LibraryBadges.badgeFor(entry, effectiveSorting, current.badgeSettings),
            )
        }

    return LibrarySection(
        key = key,
        title = key.title(),
        collapseKey = collapseKey,
        entries = items,
        itemCount = items.size,
        unreadCount = unreadCount,
        isCollapsed = isCollapsed,
        sorting = effectiveSorting,
    )
}

private fun effectiveSorting(
    category: LibraryCategory?,
    entries: List<LibraryEntry>,
    default: LibrarySorting,
): LibrarySorting {
    if (category != null && category.mangaSort == null && entries.any { entry -> entry.categoryPosition != null }) {
        return default.copy(sort = LibrarySort.DRAG_AND_DROP, isAscending = true)
    }

    return category.sorting(default)
}

private fun LibraryGroupKey.title(): String? =
    when (this) {
        is LibraryGroupKey.Category -> category?.name
        is LibraryGroupKey.Tag -> name
        is LibraryGroupKey.Source -> name
        is LibraryGroupKey.Publication -> status.name
        is LibraryGroupKey.Tracking -> status?.name
        is LibraryGroupKey.Author -> name
        is LibraryGroupKey.Language -> languageTag
        LibraryGroupKey.All -> null
    }

private fun filterOptions(entries: List<LibraryEntry>): LibraryFilterOptions {
    val sources =
        entries
            .asSequence()
            .map { entry -> LibrarySourceOption(id = entry.key.sourceId, name = entry.details.source.name) }
            .distinctBy { option -> option.id }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { option -> option.name })
            .toList()
    val tags =
        entries
            .asSequence()
            .flatMap { entry -> entry.details.content.tags }
            .map { tag -> tag.trim() }
            .filter { tag -> tag.isNotEmpty() }
            .distinctBy { tag -> tag.lowercase() }
            .sortedWith(String.CASE_INSENSITIVE_ORDER)
            .toList()
    val languages =
        entries
            .asSequence()
            .mapNotNull(::entryLanguageTag)
            .distinct()
            .sorted()
            .toList()

    return LibraryFilterOptions(
        sources = sources,
        tags = tags,
        languages = languages,
        seriesTypes = availableSeriesTypes(entries),
        searchTypes =
            SeriesType.entries.filter { type ->
                entries.any { entry -> entry.details.publication.seriesType == type }
            },
        earliestDateAdded =
            entries
                .map { entry -> entry.details.activity.dateAdded }
                .filter { added -> added > 0L }
                .minOrNull(),
    )
}

private fun entryLanguageTag(entry: LibraryEntry): String? =
    entry.details.source.languageTag
        ?.takeIf { tag -> tag.isNotBlank() }
