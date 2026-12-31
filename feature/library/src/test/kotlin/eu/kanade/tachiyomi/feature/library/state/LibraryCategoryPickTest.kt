package eu.kanade.tachiyomi.feature.library.state

import androidx.compose.ui.state.ToggleableState
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.LibraryCategory
import eu.kanade.tachiyomi.domain.library.LibraryDetails
import eu.kanade.tachiyomi.domain.library.LibraryEntry
import eu.kanade.tachiyomi.domain.library.LibraryGrouping
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class LibraryCategoryPickTest {
    private val reading = LibraryCategory(id = 1L, name = "Reading")
    private val later = LibraryCategory(id = 2L, name = "Later")
    private val done = LibraryCategory(id = 3L, name = "Done")
    private val alpha = WorkKey(sourceId = 1L, path = "/alpha")
    private val beta = WorkKey(sourceId = 1L, path = "/beta")
    private val novel = WorkKey(sourceId = 2L, path = "/novel")

    private val state =
        LibraryUiState(
            isLoading = false,
            content =
                LibraryContentData(
                    entries =
                        listOf(
                            entry(alpha, MediaKind.MANGA, reading),
                            entry(alpha, MediaKind.MANGA, later),
                            entry(beta, MediaKind.MANGA, reading),
                            entry(novel, MediaKind.NOVEL, null),
                        ),
                    categories = listOf(reading, later, done),
                ),
        )

    @Test
    fun `uncategorized works still show when categories exist and grouping is not by category`() {
        for (grouping in LibraryGrouping.entries) {
            // J2K's `last_used_category` 0 selects the first category while every category shows.
            val current = LibraryUiState(isLoading = false, grouping = grouping, selectedCategoryId = reading.id)
            val content =
                LibraryContentData(
                    entries = listOf(entry(alpha, MediaKind.MANGA, null), entry(beta, MediaKind.MANGA, null)),
                    categories = listOf(reading, later),
                )

            val built = buildLibraryUiState(current = current.copy(content = content), content = content)

            assertTrue(built.hasEntries, grouping.name)
        }
    }

    @Test
    fun `a hidden category leaves the library until a search`() {
        val content = checkNotNull(state.content)
        val hidden = state.copy(hiddenCategoryIds = setOf(reading.id))
        val built = buildLibraryUiState(current = hidden, content = content)
        val searched = buildLibraryUiState(current = hidden.copy(searchQuery = "beta"), content = content)

        assertEquals(setOf(alpha, novel), built.shownKeys())
        assertEquals(3, built.categories.size)
        assertEquals(setOf(beta), searched.shownKeys())
    }

    @Test
    fun `deleting categories strands only the works with no other`() {
        assertEquals(1, state.strandedBy(setOf(reading.id)))
        assertEquals(0, state.strandedBy(setOf(later.id)))
        assertEquals(2, state.strandedBy(setOf(reading.id, later.id)))
    }

    @Test
    fun `each category is checked, partly checked or unchecked`() {
        val picks = state.copy(selectedKeys = setOf(alpha, beta)).categoryPicks()

        assertEquals(
            listOf(
                LibraryCategoryPick(name = "Reading", state = ToggleableState.On, count = 2),
                LibraryCategoryPick(name = "Later", state = ToggleableState.Indeterminate, count = 1),
                LibraryCategoryPick(name = "Done", state = ToggleableState.Off),
            ),
            picks,
        )
    }

    @Test
    fun `a manga and a novel share the rows`() {
        val picks = state.copy(selectedKeys = setOf(beta, novel)).categoryPicks()

        assertEquals(listOf("Reading", "Later", "Done"), picks.map { pick -> pick.name })
        assertEquals(ToggleableState.Indeterminate, picks.first().state)
    }

    @Test
    fun `a partly checked row cycles through checked and unchecked back to partly`() {
        val initial = ToggleableState.Indeterminate
        val cycle =
            generateSequence(initial) { current -> nextPickState(current = current, initial = initial) }
                .take(4)
                .toList()

        assertEquals(
            listOf(initial, ToggleableState.On, ToggleableState.Off, ToggleableState.Indeterminate),
            cycle,
        )
        assertEquals(ToggleableState.On, nextPickState(current = ToggleableState.Off, initial = ToggleableState.Off))
    }

    @Test
    fun `only the rows that changed become additions or removals`() {
        val picks = state.copy(selectedKeys = setOf(alpha, beta)).categoryPicks()
        val change =
            categoryChange(
                initial = picks,
                states =
                    mapOf(
                        picks[0].name to ToggleableState.Off,
                        picks[1].name to ToggleableState.Indeterminate,
                        picks[2].name to ToggleableState.On,
                    ),
            )

        assertEquals(
            LibraryCategoryChange(added = setOf(picks[2].name), removed = setOf(picks[0].name)),
            change,
        )
        assertTrue(categoryChange(initial = picks, states = picks.associate { it.name to it.state }).isEmpty)
    }

    private fun LibraryUiState.shownKeys(): Set<WorkKey> =
        sections.flatMap { section -> section.entries }.mapTo(mutableSetOf()) { entry -> entry.key }

    private fun entry(
        key: WorkKey,
        kind: MediaKind,
        category: LibraryCategory?,
    ) = LibraryEntry(
        work = Work(key = key, title = key.path, kind = kind, isFavorite = true),
        chapters = emptyList(),
        details = LibraryDetails(category = category),
    )
}
