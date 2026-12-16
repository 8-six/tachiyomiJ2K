package eu.kanade.tachiyomi.domain.library

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class LibrarySortExtendedTest {
    @Test
    fun `author artist and source sorts compare metadata and reverse direction`() {
        val zeta =
            entry(
                key = workKey("/zeta"),
                title = "Title A",
                details =
                    LibraryDetails(
                        credits = LibraryCredits(author = "Zoe", artist = "Zed"),
                        source = LibrarySource(name = "Zeta"),
                    ),
            )
        val alpha =
            entry(
                key = workKey("/alpha"),
                title = "Title B",
                details =
                    LibraryDetails(
                        credits = LibraryCredits(author = "Ana", artist = "Abe"),
                        source = LibrarySource(name = "Alpha"),
                    ),
            )
        val missing = entry(workKey("/missing"), "Title C")
        val entries = listOf(zeta, missing, alpha)

        assertEquals(
            listOf("Title B", "Title A", "Title C"),
            LibrarySorting(sort = LibrarySort.AUTHOR).sorted(entries).map { entry -> entry.title },
        )
        assertEquals(
            listOf("Title C", "Title A", "Title B"),
            LibrarySorting(sort = LibrarySort.AUTHOR, isAscending = false).sorted(entries).map { entry -> entry.title },
        )
        assertEquals(
            listOf("Title B", "Title A", "Title C"),
            LibrarySorting(sort = LibrarySort.ARTIST).sorted(entries).map { entry -> entry.title },
        )
        assertEquals(
            listOf("Title B", "Title A", "Title C"),
            LibrarySorting(sort = LibrarySort.SOURCE).sorted(entries).map { entry -> entry.title },
        )
        assertEquals(
            listOf("Title C", "Title A", "Title B"),
            LibrarySorting(sort = LibrarySort.SOURCE, isAscending = false).sorted(entries).map { entry -> entry.title },
        )
    }

    @Test
    fun `author ties fall back to ascending title`() {
        val beta = entry(workKey("/beta"), "Beta", details = LibraryDetails(credits = LibraryCredits(author = "Ana")))
        val alpha =
            entry(workKey("/alpha"), "Alpha", details = LibraryDetails(credits = LibraryCredits(author = "Ana")))

        assertEquals(
            listOf("Alpha", "Beta"),
            LibrarySorting(sort = LibrarySort.AUTHOR, isAscending = false).sorted(listOf(beta, alpha)).map { entry ->
                entry.title
            },
        )
    }
}
