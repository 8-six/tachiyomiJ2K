package eu.kanade.tachiyomi.feature.library.state

import androidx.compose.ui.state.ToggleableState
import eu.kanade.tachiyomi.core.data.CategoryKey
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
    private val novels = LibraryCategory(id = 4L, name = "Novels")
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
                    mangaCategories = listOf(reading, later, done),
                    novelCategories = listOf(novels),
                ),
        )

    @Test
    fun `uncategorized works still show when categories exist and grouping is not by category`() {
        for (grouping in LibraryGrouping.entries) {
            // J2K's `last_used_category` 0 selects the first category while every category shows.
            val current = LibraryUiState(isLoading = false, grouping = grouping, selectedMangaCategoryId = reading.id)
            val content =
                LibraryContentData(
                    entries = listOf(entry(alpha, MediaKind.MANGA, null), entry(beta, MediaKind.MANGA, null)),
                    mangaCategories = listOf(reading, later),
                )

            val built = buildLibraryUiState(current = current.copy(content = content), content = content)

            assertTrue(built.hasEntries, grouping.name)
        }
    }

    @Test
    fun `each category of the picked kinds is checked, partly checked or unchecked`() {
        val picks = state.copy(selectedKeys = setOf(alpha, beta)).categoryPicks()

        assertEquals(
            listOf(
                LibraryCategoryPick(CategoryKey(MediaKind.MANGA, "Reading"), ToggleableState.On),
                LibraryCategoryPick(CategoryKey(MediaKind.MANGA, "Later"), ToggleableState.Indeterminate),
                LibraryCategoryPick(CategoryKey(MediaKind.MANGA, "Done"), ToggleableState.Off),
            ),
            picks.items,
        )
    }

    @Test
    fun `picks of both kinds list the categories of both`() {
        val picks = state.copy(selectedKeys = setOf(beta, novel)).categoryPicks()

        assertEquals(listOf("Reading", "Later", "Done", "Novels"), picks.items.map { pick -> pick.key.name })
        assertEquals(listOf(MediaKind.NOVEL), picks.items.drop(n = 3).map { pick -> pick.key.kind })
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
                        picks.items[0].key to ToggleableState.Off,
                        picks.items[1].key to ToggleableState.Indeterminate,
                        picks.items[2].key to ToggleableState.On,
                    ),
            )

        assertEquals(
            LibraryCategoryChange(added = setOf(picks.items[2].key), removed = setOf(picks.items[0].key)),
            change,
        )
        assertTrue(categoryChange(initial = picks, states = picks.items.associate { it.key to it.state }).isEmpty)
    }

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
