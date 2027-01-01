package eu.kanade.tachiyomi.domain.library

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class LibraryCategorySortingTest {
    @Test
    fun `category sort chars follow the J2K category values`() {
        assertEquals('a', LibrarySort.TITLE.categoryValue(true))
        assertEquals('b', LibrarySort.TITLE.categoryValue(false))
        assertEquals('c', LibrarySort.LATEST_CHAPTER.categoryValue(true))
        assertEquals('d', LibrarySort.LATEST_CHAPTER.categoryValue(false))
        assertEquals('e', LibrarySort.UNREAD.categoryValue(true))
        assertEquals('f', LibrarySort.UNREAD.categoryValue(false))
        assertEquals('g', LibrarySort.LAST_READ.categoryValue(true))
        assertEquals('h', LibrarySort.LAST_READ.categoryValue(false))
        assertEquals('i', LibrarySort.TOTAL_CHAPTERS.categoryValue(true))
        assertEquals('j', LibrarySort.TOTAL_CHAPTERS.categoryValue(false))
        assertEquals('k', LibrarySort.DATE_ADDED.categoryValue(true))
        assertEquals('l', LibrarySort.DATE_ADDED.categoryValue(false))
        assertEquals('m', LibrarySort.DATE_FETCHED.categoryValue(true))
        assertEquals('n', LibrarySort.DATE_FETCHED.categoryValue(false))
        assertEquals('D', LibrarySort.DRAG_AND_DROP.categoryValue(true))
        assertEquals('D', LibrarySort.DRAG_AND_DROP.categoryValue(false))
        assertCategoryRoundTrip(LibrarySort.AUTHOR, ascending = 'o', descending = 'p')
        assertCategoryRoundTrip(LibrarySort.ARTIST, ascending = 'q', descending = 'r')
        assertCategoryRoundTrip(LibrarySort.SOURCE, ascending = 's', descending = 't')
        assertCategoryRoundTrip(LibrarySort.RANDOM, ascending = 'u', descending = 'v')
        assertNull(LibrarySort.fromCategoryValue('z'))
        assertNull(LibrarySort.fromCategoryValue(null))
    }

    private fun assertCategoryRoundTrip(
        sort: LibrarySort,
        ascending: Char,
        descending: Char,
    ) {
        assertEquals(ascending, sort.categoryValue(isAscending = true))
        assertEquals(descending, sort.categoryValue(isAscending = false))
        assertEquals(sort to true, LibrarySort.fromCategoryValue(ascending))
        assertEquals(sort to false, LibrarySort.fromCategoryValue(descending))
    }

    @Test
    fun `category sorting overrides sort and direction but keeps article setting`() {
        val default = LibrarySorting(sort = LibrarySort.TITLE, isAscending = false, isTitleArticlesRemoved = true)
        val lastRead =
            LibraryCategory(id = 1L, name = "Reading", mangaSort = 'g')
                .sorting(default)
        val drag =
            LibraryCategory(id = 2L, name = "Manual", mangaSort = 'D')
                .sorting(default)

        assertEquals(
            LibrarySorting(sort = LibrarySort.LAST_READ, isAscending = true, isTitleArticlesRemoved = true),
            lastRead,
        )
        assertEquals(
            LibrarySorting(sort = LibrarySort.DRAG_AND_DROP, isAscending = true, isTitleArticlesRemoved = true),
            drag,
        )
        assertEquals(default, (null as LibraryCategory?).sorting(default))
        assertEquals(default, LibraryCategory(id = 3L, name = "Bad", mangaSort = '?').sorting(default))
    }

    @Test
    fun `arrange sorts each category with its own mongo sort and category order`() {
        val firstBeta =
            categorizedEntry(
                path = "/first-beta",
                title = "Beta",
                category = LibraryCategory(id = 1L, name = "First", order = 1, mangaSort = 'b'),
            )
        val firstAlpha =
            categorizedEntry(
                path = "/first-alpha",
                title = "Alpha",
                category = LibraryCategory(id = 1L, name = "First", order = 1, mangaSort = 'b'),
            )
        val secondGamma =
            categorizedEntry(
                path = "/second-gamma",
                title = "Gamma",
                category = LibraryCategory(id = 2L, name = "Second", order = 2, mangaSort = 'a'),
            )
        val secondDelta =
            categorizedEntry(
                path = "/second-delta",
                title = "Delta",
                category = LibraryCategory(id = 2L, name = "Second", order = 2, mangaSort = 'a'),
            )
        val entries = listOf(secondDelta, firstAlpha, secondGamma, firstBeta)
        val query =
            LibraryQuery(
                sorting = LibrarySorting(sort = LibrarySort.TITLE, isAscending = true),
                grouping = LibraryGrouping.CATEGORY,
            )

        val groups = query.arrange(entries)

        assertEquals(
            listOf("First", "Second"),
            groups.map { group -> (group.key as LibraryGroupKey.Category).category?.name },
        )
        assertEquals(listOf("/first-beta", "/first-alpha"), groups[0].entries.map { entry -> entry.key.path })
        assertEquals(listOf("/second-delta", "/second-gamma"), groups[1].entries.map { entry -> entry.key.path })
    }

    @Test
    fun `arrange uses category manual order when manga sort is unset`() {
        val alpha =
            categorizedEntry(
                path = "/alpha",
                title = "Alpha",
                category = LibraryCategory(id = 1L, name = "Manual", order = 1),
            )
        val beta =
            categorizedEntry(
                path = "/beta",
                title = "Beta",
                category = LibraryCategory(id = 1L, name = "Manual", order = 1),
            )
        val query =
            LibraryQuery(
                sorting = LibrarySorting(sort = LibrarySort.TITLE, isAscending = true),
                grouping = LibraryGrouping.CATEGORY,
            )
        val categoryOrder =
            mapOf(
                workKey("/alpha") to 1,
                workKey("/beta") to 0,
            )

        val sortedGroup =
            query.arrange(
                entries = listOf(alpha, beta),
                categoryManualOrder = mapOf(1L to categoryOrder),
            )
        val sorted = sortedGroup.single().entries

        assertEquals(listOf("/beta", "/alpha"), sorted.map { entry -> entry.key.path })
    }

    @Test
    fun `arrange uses category manual order before global manual order`() {
        val alpha =
            categorizedEntry(
                path = "/alpha",
                title = "Alpha",
                category = LibraryCategory(id = 1L, name = "Manual", order = 1, mangaSort = 'D'),
            )
        val beta =
            categorizedEntry(
                path = "/beta",
                title = "Beta",
                category = LibraryCategory(id = 1L, name = "Manual", order = 1, mangaSort = 'D'),
            )
        val query =
            LibraryQuery(
                sorting = LibrarySorting(sort = LibrarySort.DRAG_AND_DROP),
                grouping = LibraryGrouping.CATEGORY,
            )

        val categoryOrder =
            mapOf(
                workKey("/alpha") to 1,
                workKey("/beta") to 0,
            )
        val globalOrder =
            mapOf(
                workKey("/alpha") to 0,
                workKey("/beta") to 1,
            )
        val categorySorted =
            query
                .arrange(
                    listOf(alpha, beta),
                    manualOrder = globalOrder,
                    categoryManualOrder = mapOf(1L to categoryOrder),
                )
        val globalSorted = query.arrange(listOf(alpha, beta), manualOrder = globalOrder)

        assertEquals(listOf("/beta", "/alpha"), categorySorted.single().entries.map { entry -> entry.key.path })
        assertEquals(listOf("/alpha", "/beta"), globalSorted.single().entries.map { entry -> entry.key.path })
    }

    @Test
    fun `groups of another kind follow the sort of the library over those of the categories`() {
        val works =
            listOf(
                categorizedEntry(
                    path = "/b",
                    title = "B",
                    category = LibraryCategory(id = 2L, name = "Two", order = 2),
                ),
                categorizedEntry(
                    path = "/c",
                    title = "C",
                    category = LibraryCategory(id = 1L, name = "One", order = 1, mangaSort = 'b'),
                ),
                categorizedEntry(
                    path = "/a",
                    title = "A",
                    category = LibraryCategory(id = 1L, name = "One", order = 1, mangaSort = 'b'),
                ),
            )

        fun paths(sort: LibrarySort) =
            listOf(LibraryGrouping.UNGROUPED, LibraryGrouping.STATUS).map { grouping ->
                LibraryQuery(sorting = LibrarySorting(sort = sort), grouping = grouping)
                    .arrange(works, manualOrder = mapOf(workKey("/b") to 0, workKey("/c") to 1, workKey("/a") to 2))
                    .single()
                    .entries
                    .map { entry -> entry.key.path }
            }

        assertEquals(List(2) { listOf("/a", "/b", "/c") }, paths(LibrarySort.TITLE))
        // By hand is by category there.
        assertEquals(List(2) { listOf("/a", "/c", "/b") }, paths(LibrarySort.DRAG_AND_DROP))
    }

    private fun categorizedEntry(
        path: String,
        title: String,
        category: LibraryCategory,
    ): LibraryEntry =
        entry(
            key = workKey(path),
            title = title,
            details = LibraryDetails(category = category),
        )
}
