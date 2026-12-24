package eu.kanade.tachiyomi.feature.library.state

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.LibraryCategory
import eu.kanade.tachiyomi.domain.library.LibraryDetails
import eu.kanade.tachiyomi.domain.library.LibraryEntry
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateRequest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** "Show all categories" off: one category on screen, the selector's choices and what a search widens. */
class LibrarySingleCategoryStateTest {
    private val reading = LibraryCategory(id = 1L, name = "Reading", order = 0)
    private val later = LibraryCategory(id = 2L, name = "Later", order = 1)
    private val empty = LibraryCategory(id = 3L, name = "Empty", order = 2)
    private val entries =
        listOf(
            entry(title = "Vagabond", category = reading),
            entry(title = "Monster", category = later),
            entry(title = "Gintama", category = reading),
        )
    private val library = library()

    @Test
    fun `the first category shows while none was picked and the selector lists them all`() {
        val state = library.derived()

        assertEquals(listOf("Gintama", "Vagabond"), state.titles())
        val switcher = checkNotNull(state.categorySwitcher)

        assertEquals(listOf("Reading", "Later", "Empty"), switcher.choices.map { choice -> choice.name })
        assertEquals(listOf(2, 1, 0), switcher.choices.map { choice -> choice.count })
        assertEquals(0, switcher.current)
    }

    @Test
    fun `a pick swaps the category`() {
        val state = library.derived().reduce(LibraryEvent.CategorySelected(later.id))

        assertEquals(listOf("Monster"), state.titles())
        assertEquals(1, state.categorySwitcher?.current)
    }

    @Test
    fun `an empty category keeps its header and is not an empty library`() {
        val state = library.derived().reduce(LibraryEvent.CategorySelected(empty.id))

        assertEquals(listOf("Empty"), state.sections.map { section -> section.title })
        assertEquals(emptyList<String>(), state.titles())
        assertTrue(state.hasEntries)
        assertFalse(state.isEmpty)
    }

    @Test
    fun `the default category is a choice when a work has no category`() {
        val state = library(entries + entry(title = "Loose")).derived()
        val switcher = checkNotNull(state.categorySwitcher)

        // J2K falls back to the default category before the first one.
        assertEquals(listOf("Loose"), state.titles())
        assertNull(switcher.choices.last().name)
        assertEquals(3, switcher.current)
    }

    @Test
    fun `a search stays in the shown category while search all categories is off`() {
        val state = library.derived().reduce(LibraryEvent.SearchQueryChanged("monster"))

        assertEquals(emptyList<String>(), state.titles())
        assertEquals(listOf("Reading"), state.sections.map { section -> section.title })
        assertEquals(listOf(0, 1, 0), checkNotNull(state.categorySwitcher).choices.map { choice -> choice.count })
    }

    @Test
    fun `search all categories widens a search to every category, unfolded`() {
        val across =
            library.copy(
                display = library.display.copy(isSearchAcrossCategories = true),
                collapsedCategoryIds = setOf(later.id),
            )

        val state = across.derived().reduce(LibraryEvent.SearchQueryChanged("m"))

        assertEquals(listOf("Gintama", "Monster"), state.titles().filter { title -> "m" in title.lowercase() })
        assertEquals(listOf("Reading", "Later"), state.sections.map { section -> section.title })
        assertTrue(state.sections.none { section -> section.isCollapsed })
        assertNull(state.categorySwitcher)

        val cleared = state.reduce(LibraryEvent.SearchQueryChanged(""))

        assertEquals(listOf("Gintama", "Vagabond"), cleared.titles())
    }

    @Test
    fun `one category holds everything with nothing to switch`() {
        val single = library(entries = listOf(entry(title = "Vagabond", category = reading)), listOf(reading))

        assertNull(single.derived().categorySwitcher)
    }

    @Test
    fun `a pull updates the shown category`() {
        val state = library.derived()

        assertEquals("Reading", state.pulledUpdate().name)
        assertEquals(reading.id, state.pulledUpdate().request.categoryId)
    }

    @Test
    fun `a pull updates the whole library while every category shows`() {
        // J2K's `last_used_category` starts as 0, the first category, and follows the scroll.
        val every = library.copy(display = library.display.copy(isAllCategoriesShown = true))
        val state = every.copy(selectedMangaCategoryId = reading.id).derived()

        assertEquals(LibraryUpdatePick(request = LibraryUpdateRequest(), name = null), state.pulledUpdate())
    }

    private fun library(
        entries: List<LibraryEntry> = this.entries,
        categories: List<LibraryCategory> = listOf(reading, later, empty),
    ): LibraryUiState {
        val state =
            LibraryUiState(
                isLoading = false,
                content =
                    LibraryContentData(
                        entries = entries,
                        mangaCategories = categories,
                        novelCategories = emptyList(),
                    ),
            )

        return state.copy(display = state.display.copy(isAllCategoriesShown = false))
    }

    // Any reduce derives the sections from the content.
    private fun LibraryUiState.derived(): LibraryUiState = reduce(LibraryEvent.KindSelected(MediaKind.MANGA))

    private fun LibraryUiState.titles(): List<String> =
        sections.flatMap { section -> section.entries }.map { item -> item.title }

    private fun entry(
        title: String,
        category: LibraryCategory? = null,
    ): LibraryEntry =
        LibraryEntry(
            work =
                Work(
                    key = WorkKey(sourceId = 1L, path = "/$title"),
                    title = title,
                    kind = MediaKind.MANGA,
                    isFavorite = true,
                ),
            chapters = emptyList(),
            details = LibraryDetails(category = category),
        )
}
