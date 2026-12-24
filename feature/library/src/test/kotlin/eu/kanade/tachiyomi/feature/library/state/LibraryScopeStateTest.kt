package eu.kanade.tachiyomi.feature.library.state

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.LibraryCategory
import eu.kanade.tachiyomi.domain.library.LibraryContent
import eu.kanade.tachiyomi.domain.library.LibraryDetails
import eu.kanade.tachiyomi.domain.library.LibraryEntry
import eu.kanade.tachiyomi.domain.library.LibraryFilter
import eu.kanade.tachiyomi.domain.library.LibraryGrouping
import eu.kanade.tachiyomi.domain.library.LibraryScope
import eu.kanade.tachiyomi.domain.library.UnreadFilter
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class LibraryScopeStateTest {
    private val reading = LibraryCategory(id = 1L, name = "Reading", order = 0)
    private val later = LibraryCategory(id = 2L, name = "Later", order = 1)
    private val content =
        LibraryContentData(
            entries =
                listOf(
                    entry(title = "Vagabond", tag = "Drama", category = reading),
                    entry(title = "Monster", tag = "Drama", category = later),
                    entry(title = "Gintama", tag = "Comedy", category = reading),
                    entry(title = "Overlord", tag = "Fantasy", kind = MediaKind.NOVEL),
                ),
            mangaCategories = listOf(reading, later),
            novelCategories = emptyList(),
        )
    private val library = LibraryUiState(isLoading = false, content = content)

    @Test
    fun `a scope takes the place of the saved filter and shows every section unfolded`() {
        val saved =
            library.copy(
                filter = LibraryFilter(unread = UnreadFilter.INCLUDE),
                collapsedCategoryIds = setOf(1L),
                display = library.display.copy(isAllCategoriesShown = false),
                selectedMangaCategoryId = 2L,
            )
        val state = saved.reduce(LibraryEvent.ScopeOpened(scope = drama(), query = ""))

        assertEquals(listOf("Vagabond", "Monster"), state.titles())
        assertTrue(state.sections.none { section -> section.isCollapsed })
        assertTrue(state.isFilterActive)
    }

    @Test
    fun `the query of the scope searches inside it`() {
        val state = library.reduce(LibraryEvent.ScopeOpened(scope = drama(), query = "monst"))

        assertEquals(listOf("Monster"), state.titles())
    }

    @Test
    fun `a scope with novels only opens on them`() {
        val state =
            library.reduce(LibraryEvent.ScopeOpened(scope = LibraryScope(tags = listOf("Fantasy")), query = ""))

        assertEquals(MediaKind.NOVEL, state.selectedKind)
        assertEquals(mapOf(MediaKind.NOVEL to 1), state.scopeCounts)
        assertEquals(listOf("Overlord"), state.titles())
    }

    @Test
    fun `a scope with both kinds counts each and switches between them`() {
        val both = library.reduce(LibraryEvent.ScopeOpened(scope = LibraryScope(), query = ""))
        val novels = both.reduce(LibraryEvent.KindSelected(MediaKind.NOVEL))

        assertEquals(mapOf(MediaKind.MANGA to 3, MediaKind.NOVEL to 1), both.scopeCounts)
        assertEquals(MediaKind.MANGA, both.selectedKind)
        assertEquals(listOf("Overlord"), novels.titles())
    }

    @Test
    fun `opening the same scope again keeps the view`() {
        val state =
            library
                .reduce(LibraryEvent.ScopeOpened(scope = drama(), query = ""))
                .reduce(LibraryEvent.GroupingChanged(LibraryGrouping.UNGROUPED))

        assertEquals(state, state.reduce(LibraryEvent.ScopeOpened(scope = drama(), query = "")))
    }

    private fun drama(): LibraryScope = LibraryScope(tags = listOf("Drama"))

    @Test
    fun `a search drops the categories without a match even when filtering shows empty ones`() {
        val folded =
            library.copy(
                display = library.display.copy(isShowingEmptyCategoriesWhileFiltering = true),
                collapsedCategoryIds = setOf(2L),
            )
        val searched = folded.reduce(LibraryEvent.SearchQueryChanged("Gintama"))

        assertEquals(listOf("Reading"), searched.sections.map { section -> section.title })
    }

    private fun entry(
        title: String,
        tag: String,
        kind: MediaKind = MediaKind.MANGA,
        category: LibraryCategory? = null,
    ): LibraryEntry =
        LibraryEntry(
            work = Work(key = WorkKey(sourceId = 1L, path = "/$title"), title = title, kind = kind, isFavorite = true),
            chapters = emptyList(),
            details = LibraryDetails(content = LibraryContent(tags = listOf(tag)), category = category),
        )
}
