package eu.kanade.tachiyomi.domain.library

import eu.kanade.tachiyomi.core.domain.WorkKey

internal fun compareTitle(
    sorting: LibrarySorting,
    first: LibraryEntry,
    second: LibraryEntry,
    isAscending: Boolean,
): Int =
    directed(
        compare =
            NaturalOrderComparator.compare(
                first = titleForSort(sorting, first),
                second = titleForSort(sorting, second),
            ),
        isAscending = isAscending,
    )

private fun titleForSort(
    sorting: LibrarySorting,
    entry: LibraryEntry,
): String =
    if (sorting.isTitleArticlesRemoved) {
        LibraryText.stripLeadingArticle(entry.title)
    } else {
        entry.title
    }

internal fun compareOptionalText(
    first: String?,
    second: String?,
    isAscending: Boolean,
): Int {
    val compare =
        when {
            first == null && second == null -> 0
            first == null -> 1
            second == null -> -1
            else -> NaturalOrderComparator.compare(first = first, second = second)
        }

    return directed(compare = compare, isAscending = isAscending)
}

internal fun compareRecency(
    firstValue: Long?,
    secondValue: Long?,
    isAscending: Boolean,
): Int {
    val compare =
        when {
            firstValue == secondValue -> 0
            firstValue == null -> 1
            secondValue == null -> -1
            else -> secondValue.compareTo(firstValue)
        }

    return directed(compare = compare, isAscending = isAscending)
}

internal fun compareManual(
    first: LibraryEntry,
    second: LibraryEntry,
    manualOrder: Map<WorkKey, Int>,
    isAscending: Boolean,
): Int {
    val firstRank = manualOrder[first.key]
    val secondRank = manualOrder[second.key]

    return when {
        firstRank == secondRank -> 0
        firstRank == null -> 1
        secondRank == null -> -1
        isAscending -> firstRank.compareTo(secondRank)
        else -> secondRank.compareTo(firstRank)
    }
}

internal fun directed(
    compare: Int,
    isAscending: Boolean,
): Int = if (isAscending) compare else -compare
