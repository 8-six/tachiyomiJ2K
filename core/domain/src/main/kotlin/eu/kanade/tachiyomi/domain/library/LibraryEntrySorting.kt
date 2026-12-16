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
        LibrarySort.AUTHOR,
        LibrarySort.ARTIST,
        LibrarySort.SOURCE,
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
    val primary =
        comparePrimary(
            sorting = sorting,
            first = first,
            second = second,
            manualOrder = manualOrder,
        )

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
): Int =
    when (sorting.sort) {
        LibrarySort.TITLE -> {
            compareTitle(
                sorting = sorting,
                first = first,
                second = second,
                isAscending = sorting.isAscending,
            )
        }

        LibrarySort.LAST_READ -> {
            compareActivity(sorting = sorting, first = first, second = second) { activity -> activity.lastReadAt }
        }

        LibrarySort.LATEST_CHAPTER -> {
            compareActivity(sorting = sorting, first = first, second = second) { activity -> activity.lastUpdatedAt }
        }

        LibrarySort.UNREAD -> {
            compareUnread(sorting, first, second)
        }

        LibrarySort.TOTAL_CHAPTERS -> {
            directed(compare = first.totalChapters.compareTo(second.totalChapters), isAscending = sorting.isAscending)
        }

        LibrarySort.DATE_ADDED -> {
            compareActivity(sorting = sorting, first = first, second = second) { activity -> activity.dateAdded }
        }

        LibrarySort.DATE_FETCHED -> {
            compareActivity(sorting = sorting, first = first, second = second) { activity -> activity.lastFetchedAt }
        }

        LibrarySort.DRAG_AND_DROP,
        LibrarySort.RANDOM,
        LibrarySort.AUTHOR,
        LibrarySort.ARTIST,
        LibrarySort.SOURCE,
        -> {
            compareOther(
                sorting = sorting,
                first = first,
                second = second,
                manualOrder = manualOrder,
            )
        }
    }

private fun compareActivity(
    sorting: LibrarySorting,
    first: LibraryEntry,
    second: LibraryEntry,
    value: (LibraryActivity) -> Long?,
): Int =
    compareRecency(
        firstValue = value(first.details.activity),
        secondValue = value(second.details.activity),
        isAscending = sorting.isAscending,
    )

private fun compareOther(
    sorting: LibrarySorting,
    first: LibraryEntry,
    second: LibraryEntry,
    manualOrder: Map<WorkKey, Int>,
): Int =
    when (sorting.sort) {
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

        LibrarySort.AUTHOR -> {
            compareOptionalText(
                first = first.details.credits.author,
                second = second.details.credits.author,
                isAscending = sorting.isAscending,
            )
        }

        LibrarySort.ARTIST -> {
            compareOptionalText(
                first = first.details.credits.artist,
                second = second.details.credits.artist,
                isAscending = sorting.isAscending,
            )
        }

        LibrarySort.SOURCE -> {
            compareOptionalText(
                first =
                    first.details.source.name
                        .ifBlank { null },
                second =
                    second.details.source.name
                        .ifBlank { null },
                isAscending = sorting.isAscending,
            )
        }

        LibrarySort.TITLE,
        LibrarySort.LAST_READ,
        LibrarySort.LATEST_CHAPTER,
        LibrarySort.UNREAD,
        LibrarySort.TOTAL_CHAPTERS,
        LibrarySort.DATE_ADDED,
        LibrarySort.DATE_FETCHED,
        -> {
            0
        }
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
