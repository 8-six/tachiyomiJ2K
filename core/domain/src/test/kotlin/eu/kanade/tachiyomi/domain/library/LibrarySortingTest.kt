package eu.kanade.tachiyomi.domain.library

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.random.Random

class LibrarySortingTest {
    @Test
    fun `title sort is natural, case-insensitive and accent-insensitive`() {
        val entries =
            listOf(
                entry(workKey("/10"), "Capítulo 10"),
                entry(workKey("/z"), "Zebra"),
                entry(workKey("/2"), "capitulo 2"),
                entry(workKey("/e"), "Éclair"),
            )

        val sorted = LibrarySorting(sort = LibrarySort.TITLE).sorted(entries)

        assertEquals(listOf("capitulo 2", "Capítulo 10", "Éclair", "Zebra"), sorted.map { it.title })
    }

    @Test
    fun `title sort can be reversed`() {
        val entries =
            listOf(
                entry(workKey("/a"), "Alpha"),
                entry(workKey("/b"), "Beta"),
                entry(workKey("/c"), "Gamma"),
            )

        val sorted = LibrarySorting(sort = LibrarySort.TITLE, isAscending = false).sorted(entries)

        assertEquals(listOf("Gamma", "Beta", "Alpha"), sorted.map { it.title })
    }

    @Test
    fun `title sort can ignore leading articles`() {
        val entries =
            listOf(
                entry(workKey("/the"), "The Alpha"),
                entry(workKey("/a"), "A Gamma"),
                entry(workKey("/b"), "Beta"),
            )

        val sorted =
            LibrarySorting(sort = LibrarySort.TITLE, isTitleArticlesRemoved = true).sorted(entries)

        assertEquals(listOf("The Alpha", "Beta", "A Gamma"), sorted.map { it.title })
    }

    @Test
    fun `recency sorts put the newest first when ascending and nulls last`() {
        val old =
            entry(
                key = workKey("/old"),
                title = "Old",
                details =
                    LibraryDetails(
                        activity = LibraryActivity(lastReadAt = 100L, lastUpdatedAt = 100L, lastFetchedAt = 100L),
                    ),
            )
        val recent =
            entry(
                key = workKey("/recent"),
                title = "Recent",
                details =
                    LibraryDetails(
                        activity = LibraryActivity(lastReadAt = 300L, lastUpdatedAt = 300L, lastFetchedAt = 300L),
                    ),
            )
        val never = entry(workKey("/never"), "Never")
        val entries = listOf(old, recent, never)

        for (sort in listOf(LibrarySort.LAST_READ, LibrarySort.LATEST_CHAPTER, LibrarySort.DATE_FETCHED)) {
            val sorted = LibrarySorting(sort = sort).sorted(entries)

            assertEquals(listOf("Recent", "Old", "Never"), sorted.map { it.title })
        }
    }

    @Test
    fun `recency sorts put nulls first and oldest first when descending`() {
        val old =
            entry(
                key = workKey("/old"),
                title = "Old",
                details = LibraryDetails(activity = LibraryActivity(lastReadAt = 100L)),
            )
        val recent =
            entry(
                key = workKey("/recent"),
                title = "Recent",
                details = LibraryDetails(activity = LibraryActivity(lastReadAt = 300L)),
            )
        val never = entry(workKey("/never"), "Never")
        val entries = listOf(old, recent, never)

        val sorted = LibrarySorting(sort = LibrarySort.LAST_READ, isAscending = false).sorted(entries)

        assertEquals(listOf("Never", "Old", "Recent"), sorted.map { it.title })
    }

    @Test
    fun `date added sort puts the newest first when ascending`() {
        val older =
            entry(
                key = workKey("/older"),
                title = "Older",
                details = LibraryDetails(activity = LibraryActivity(dateAdded = 100L)),
            )
        val newer =
            entry(
                key = workKey("/newer"),
                title = "Newer",
                details = LibraryDetails(activity = LibraryActivity(dateAdded = 200L)),
            )
        val entries = listOf(older, newer)

        assertEquals(
            listOf("Newer", "Older"),
            LibrarySorting(sort = LibrarySort.DATE_ADDED).sorted(entries).map { it.title },
        )
        assertEquals(
            listOf("Older", "Newer"),
            LibrarySorting(sort = LibrarySort.DATE_ADDED, isAscending = false).sorted(entries).map { it.title },
        )
    }

    @Test
    fun `total chapters sort orders by count and reverses`() {
        val small = entry(workKey("/small"), "Small", chapters = listOf(chapter("a")))
        val large =
            entry(
                key = workKey("/large"),
                title = "Large",
                chapters = listOf(chapter("a"), chapter("b"), chapter("c")),
            )
        val entries = listOf(large, small)

        assertEquals(
            listOf("Small", "Large"),
            LibrarySorting(sort = LibrarySort.TOTAL_CHAPTERS).sorted(entries).map { it.title },
        )
        assertEquals(
            listOf("Large", "Small"),
            LibrarySorting(sort = LibrarySort.TOTAL_CHAPTERS, isAscending = false).sorted(entries).map { it.title },
        )
    }

    @Test
    fun `unread sort keeps zero unread at the end in both directions`() {
        val three =
            entry(workKey("/three"), "Three", chapters = listOf(chapter("a"), chapter("b"), chapter("c")))
        val one = entry(workKey("/one"), "One", chapters = listOf(chapter("a")))
        val zero = entry(workKey("/zero"), "Zero", chapters = listOf(chapter("a", isRead = true)))
        val entries = listOf(zero, three, one)

        assertEquals(
            listOf("One", "Three", "Zero"),
            LibrarySorting(sort = LibrarySort.UNREAD).sorted(entries).map { it.title },
        )
        assertEquals(
            listOf("Three", "One", "Zero"),
            LibrarySorting(sort = LibrarySort.UNREAD, isAscending = false).sorted(entries).map { it.title },
        )
    }

    @Test
    fun `ties fall back to ascending title even when primary sort is descending`() {
        val alpha = entry(workKey("/alpha"), "Alpha", chapters = listOf(chapter("a")))
        val beta = entry(workKey("/beta"), "Beta", chapters = listOf(chapter("a")))
        val entries = listOf(beta, alpha)

        val sorted = LibrarySorting(sort = LibrarySort.TOTAL_CHAPTERS, isAscending = false).sorted(entries)

        assertEquals(listOf("Alpha", "Beta"), sorted.map { it.title })
    }

    @Test
    fun `entries with the same title keep the input order`() {
        val first = entry(workKey("/first"), "Same", chapters = listOf(chapter("a")))
        val second = entry(workKey("/second"), "Same", chapters = listOf(chapter("a")))
        val entries = listOf(first, second)

        val sorted = LibrarySorting(sort = LibrarySort.UNREAD).sorted(entries)

        assertEquals(listOf("/first", "/second"), sorted.map { it.key.path })
    }

    @Test
    fun `drag and drop uses manual order and puts missing entries last`() {
        val alpha = entry(workKey("/alpha"), "Alpha")
        val beta = entry(workKey("/beta"), "Beta")
        val gamma = entry(workKey("/gamma"), "Gamma")
        val missing = entry(workKey("/missing"), "Missing")
        val entries = listOf(alpha, beta, gamma, missing)
        val manualOrder =
            mapOf(
                workKey("/alpha") to 2,
                workKey("/beta") to 0,
                workKey("/gamma") to 1,
            )

        assertEquals(
            listOf("/beta", "/gamma", "/alpha", "/missing"),
            LibrarySorting(sort = LibrarySort.DRAG_AND_DROP).sorted(entries, manualOrder).map { it.key.path },
        )
        assertEquals(
            listOf("/alpha", "/gamma", "/beta", "/missing"),
            LibrarySorting(sort = LibrarySort.DRAG_AND_DROP, isAscending = false).sorted(entries, manualOrder).map {
                it.key.path
            },
        )
    }

    @Test
    fun `drag and drop without manual order falls back to title`() {
        val alpha = entry(workKey("/alpha"), "Alpha")
        val beta = entry(workKey("/beta"), "Beta")
        val entries = listOf(alpha, beta)

        assertEquals(
            listOf("/beta", "/alpha"),
            LibrarySorting(sort = LibrarySort.DRAG_AND_DROP, isAscending = false).sorted(entries).map { it.key.path },
        )
    }

    @Test
    fun `random sort is deterministic for a seeded random and returns a permutation`() {
        val entries = (1..5).map { index -> entry(workKey("/$index"), "Title $index") }
        val first = LibrarySorting(sort = LibrarySort.RANDOM).sorted(entries, random = Random(42))
        val second = LibrarySorting(sort = LibrarySort.RANDOM).sorted(entries, random = Random(42))

        assertEquals(first, second)
        assertEquals(entries.map { it.key }.toSet(), first.map { it.key }.toSet())
        assertEquals(entries.size, first.size)
    }

    @Test
    fun `empty list sorts to empty for every sort`() {
        for (sort in LibrarySort.entries) {
            assertTrue(LibrarySorting(sort = sort).sorted(emptyList()).isEmpty())
            assertTrue(LibrarySorting(sort = sort, isAscending = false).sorted(emptyList()).isEmpty())
        }
    }
}
