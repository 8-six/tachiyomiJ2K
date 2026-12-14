package eu.kanade.tachiyomi.domain.library

import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlin.random.Random

fun LibrarySorting.sorted(
    entries: List<LibraryEntry>,
    manualOrder: Map<WorkKey, Int> = emptyMap(),
    random: Random = Random.Default,
): List<LibraryEntry> =
    when (sort) {
        LibrarySort.RANDOM -> {
            entries.shuffled(random)
        }

        LibrarySort.DRAG_AND_DROP -> {
            if (manualOrder.isEmpty()) {
                entries
                    .sortedWith(
                        Comparator { first, second ->
                            compareTitle(sorting = this, first = first, second = second, isAscending = isAscending)
                        },
                    )
            } else {
                entries
                    .sortedWith(
                        Comparator { first, second ->
                            compareWithTie(sorting = this, first = first, second = second, manualOrder = manualOrder)
                        },
                    )
            }
        }

        LibrarySort.TITLE,
        LibrarySort.LAST_READ,
        LibrarySort.LATEST_CHAPTER,
        LibrarySort.UNREAD,
        LibrarySort.TOTAL_CHAPTERS,
        LibrarySort.DATE_ADDED,
        LibrarySort.DATE_FETCHED,
        -> {
            entries.sortedWith(
                Comparator { first, second ->
                    compareWithTie(sorting = this, first = first, second = second, manualOrder = manualOrder)
                },
            )
        }
    }

private fun compareWithTie(
    sorting: LibrarySorting,
    first: LibraryEntry,
    second: LibraryEntry,
    manualOrder: Map<WorkKey, Int>,
): Int {
    val primary = comparePrimary(sorting = sorting, first = first, second = second, manualOrder = manualOrder)

    return if (primary != 0) {
        primary
    } else {
        compareTitle(sorting = sorting, first = first, second = second, isAscending = true)
    }
}

private fun comparePrimary(
    sorting: LibrarySorting,
    first: LibraryEntry,
    second: LibraryEntry,
    manualOrder: Map<WorkKey, Int>,
): Int {
    val firstActivity = first.details.activity
    val secondActivity = second.details.activity

    return when (sorting.sort) {
        LibrarySort.TITLE -> {
            compareTitle(
                sorting = sorting,
                first = first,
                second = second,
                isAscending = sorting.isAscending,
            )
        }

        LibrarySort.LAST_READ -> {
            compareRecency(
                firstValue = firstActivity.lastReadAt,
                secondValue = secondActivity.lastReadAt,
                isAscending = sorting.isAscending,
            )
        }

        LibrarySort.LATEST_CHAPTER -> {
            compareRecency(
                firstValue = firstActivity.lastUpdatedAt,
                secondValue = secondActivity.lastUpdatedAt,
                isAscending = sorting.isAscending,
            )
        }

        LibrarySort.UNREAD -> {
            compareUnread(sorting, first, second)
        }

        LibrarySort.TOTAL_CHAPTERS -> {
            directed(compare = first.totalChapters.compareTo(second.totalChapters), isAscending = sorting.isAscending)
        }

        LibrarySort.DATE_ADDED -> {
            compareRecency(
                firstValue = firstActivity.dateAdded,
                secondValue = secondActivity.dateAdded,
                isAscending = sorting.isAscending,
            )
        }

        LibrarySort.DATE_FETCHED -> {
            compareRecency(
                firstValue = firstActivity.lastFetchedAt,
                secondValue = secondActivity.lastFetchedAt,
                isAscending = sorting.isAscending,
            )
        }

        LibrarySort.DRAG_AND_DROP -> {
            compareManual(
                first = first,
                second = second,
                manualOrder = manualOrder,
                isAscending = sorting.isAscending,
            )
        }

        LibrarySort.RANDOM -> {
            0
        }
    }
}

private fun compareTitle(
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

private fun compareUnread(
    sorting: LibrarySorting,
    first: LibraryEntry,
    second: LibraryEntry,
): Int {
    val firstUnread = first.unreadCount
    val secondUnread = second.unreadCount

    return when {
        firstUnread == secondUnread -> 0
        firstUnread == 0 -> 1
        secondUnread == 0 -> -1
        sorting.isAscending -> firstUnread.compareTo(secondUnread)
        else -> secondUnread.compareTo(firstUnread)
    }
}

private fun compareRecency(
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

private fun compareManual(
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

private fun directed(
    compare: Int,
    isAscending: Boolean,
): Int = if (isAscending) compare else -compare
