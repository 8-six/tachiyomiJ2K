package eu.kanade.tachiyomi.domain.library

import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlin.random.Random

fun LibraryQuery.arrange(
    entries: List<LibraryEntry>,
    manualOrder: Map<WorkKey, Int> = emptyMap(),
    random: Random = Random.Default,
    smartMergeSettings: LibrarySmartMergeSettings = LibrarySmartMergeSettings(),
    categoryManualOrder: Map<Long, Map<WorkKey, Int>> = emptyMap(),
): List<LibraryGroup> {
    val merged = entries.map { entry -> entry.applySmartMerge(smartMergeSettings) }
    val filtered = filter.filtered(merged)
    val searched = search.matching(filtered)
    val sorted =
        sortEntries(
            entries = searched,
            manualOrder = manualOrder,
            random = random,
            categoryManualOrder = categoryManualOrder,
        )

    return grouping.grouped(sorted)
}

private fun LibraryQuery.sortEntries(
    entries: List<LibraryEntry>,
    manualOrder: Map<WorkKey, Int>,
    random: Random,
    categoryManualOrder: Map<Long, Map<WorkKey, Int>>,
): List<LibraryEntry> {
    val defaultManualOrder = defaultOrder.manualOrder.ifEmpty { manualOrder }

    return when {
        grouping == LibraryGrouping.CATEGORY -> {
            sortedInCategories(
                entries = entries,
                manualOrder = manualOrder,
                random = random,
                categoryManualOrder = categoryManualOrder,
            )
        }

        sorting.sort == LibrarySort.DRAG_AND_DROP -> {
            entries.sortedByCategory(defaultManualOrder, categoryManualOrder)
        }

        else -> {
            sorting.sorted(entries, manualOrder, random)
        }
    }
}

private fun LibraryQuery.sortedInCategories(
    entries: List<LibraryEntry>,
    manualOrder: Map<WorkKey, Int>,
    random: Random,
    categoryManualOrder: Map<Long, Map<WorkKey, Int>>,
): List<LibraryEntry> {
    val defaultSorting = defaultOrder.sorting(sorting)
    val defaultManualOrder = defaultOrder.manualOrder.ifEmpty { manualOrder }

    if (entries.all { entry -> entry.details.category == null }) {
        return defaultSorting.sorted(entries, defaultManualOrder, random)
    }

    return entries
        .groupBy { entry -> entry.details.category }
        .entries
        .sortedWith { first, second -> compareCategories(first = first.key, second = second.key) }
        .flatMap { (category, categoryEntries) ->
            val categoryOrder =
                category
                    ?.let { value -> categoryManualOrder[value.id] }
                    ?.takeIf { order -> order.isNotEmpty() }

            val effectiveSorting =
                if (category == null) {
                    defaultSorting
                } else if (category.mangaSort == null && categoryOrder != null) {
                    sorting.copy(sort = LibrarySort.DRAG_AND_DROP, isAscending = true)
                } else {
                    category.sorting(sorting)
                }

            val effectiveOrder = categoryOrder ?: if (category == null) defaultManualOrder else manualOrder

            effectiveSorting.sorted(categoryEntries, effectiveOrder, random)
        }
}

// Outside the categories, J2K's sort by hand is the order of the categories, with what was arranged in each.
private fun List<LibraryEntry>.sortedByCategory(
    defaultManualOrder: Map<WorkKey, Int>,
    categoryManualOrder: Map<Long, Map<WorkKey, Int>>,
): List<LibraryEntry> =
    groupBy { entry -> entry.details.category }
        .entries
        .sortedWith { first, second -> compareCategories(first = first.key, second = second.key) }
        .flatMap { (category, entries) ->
            val order = if (category == null) defaultManualOrder else categoryManualOrder[category.id].orEmpty()

            LibrarySorting(sort = LibrarySort.DRAG_AND_DROP).sorted(entries, order)
        }

private fun compareCategories(
    first: LibraryCategory?,
    second: LibraryCategory?,
): Int =
    when {
        first == second -> {
            0
        }

        first == null -> {
            1
        }

        second == null -> {
            -1
        }

        first.order != second.order -> {
            first.order.compareTo(second.order)
        }

        else -> {
            NaturalOrderComparator.compare(first = first.name, second = second.name)
        }
    }
