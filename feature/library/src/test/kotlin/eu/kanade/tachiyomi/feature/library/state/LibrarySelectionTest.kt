package eu.kanade.tachiyomi.feature.library.state

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.LibraryCategory
import eu.kanade.tachiyomi.domain.library.LibraryGroupKey
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class LibrarySelectionTest {
    private val first = LibraryCategory(id = 1L, name = "First")
    private val second = LibraryCategory(id = 2L, name = "Second")
    private val entries = (1..5).map { index -> item(index) }
    private val keys = entries.map { entry -> entry.key }

    private val state =
        LibraryUiState(
            isLoading = false,
            sections =
                listOf(
                    LibrarySection(key = LibraryGroupKey.Category(first), entries = entries.take(3)),
                    LibrarySection(key = LibraryGroupKey.Category(second), entries = entries.drop(2)),
                ),
        )

    @Test
    fun `a toggle picks an entry and a second toggle drops it`() {
        val picked = state.reduce(LibraryEvent.EntrySelectionToggled(keys[0]))
        val dropped = picked.reduce(LibraryEvent.EntrySelectionToggled(keys[0]))

        assertEquals(setOf(keys[0]), picked.selectedKeys)
        assertTrue(picked.isSelecting)
        assertFalse(dropped.isSelecting)
    }

    @Test
    fun `a range picks every visible entry between the last pick and the new one`() {
        val ranged =
            state
                .reduce(LibraryEvent.EntrySelectionToggled(keys[3]))
                .reduce(LibraryEvent.EntryRangeSelected(keys[1]))

        assertEquals(setOf(keys[1], keys[2], keys[3]), ranged.selectedKeys)
    }

    @Test
    fun `a range with no anchor picks only that entry`() {
        val ranged = state.reduce(LibraryEvent.EntryRangeSelected(keys[4]))

        assertEquals(setOf(keys[4]), ranged.selectedKeys)
    }

    @Test
    fun `a range between works of several groups is the shortest one and skips folded groups`() {
        val works = state.sections.flatMap { section -> section.entries }

        fun group(
            name: String,
            vararg indexes: Int,
        ) = LibrarySection(key = LibraryGroupKey.Tag(name), entries = indexes.map(works::get))

        val grouped =
            state.copy(
                sections =
                    listOf(group("A", 0, 1), group("B", 4).copy(isCollapsed = true), group("C", 2, 3, 0)),
            )
        val ranged =
            grouped
                .reduce(LibraryEvent.EntrySelectionToggled(keys[0]))
                .reduce(LibraryEvent.EntryRangeSelected(keys[3]))
        val across =
            grouped
                .reduce(LibraryEvent.EntrySelectionToggled(keys[1]))
                .reduce(LibraryEvent.EntryRangeSelected(keys[2]))

        assertEquals(setOf(keys[0], keys[3]), ranged.selectedKeys)
        assertEquals(setOf(keys[1], keys[2]), across.selectedKeys)
    }

    @Test
    fun `the section circle picks the whole section and then drops it`() {
        val section = LibraryGroupKey.Category(first)
        val picked = state.reduce(LibraryEvent.SectionSelectionToggled(section))
        val dropped = picked.reduce(LibraryEvent.SectionSelectionToggled(section))

        assertEquals(keys.take(3).toSet(), picked.selectedKeys)
        assertTrue(picked.isSectionSelected(picked.sections.first()))
        assertFalse(picked.isSectionSelected(picked.sections.last()))
        assertTrue(dropped.selectedKeys.isEmpty())
    }

    @Test
    fun `select all, invert and clear work on the visible entries`() {
        val all = state.reduce(LibraryEvent.AllSelected)
        val inverted =
            state
                .reduce(LibraryEvent.EntrySelectionToggled(keys[0]))
                .reduce(LibraryEvent.SelectionInverted)

        assertEquals(keys.toSet(), all.selectedKeys)
        assertEquals(keys.drop(1).toSet(), inverted.selectedKeys)
        assertTrue(all.reduce(LibraryEvent.SelectionCleared).selectedKeys.isEmpty())
    }

    @Test
    fun `picks of works that left the library are dropped`() {
        val picked = state.copy(content = LibraryContentData()).reduce(LibraryEvent.AllSelected)

        val reloaded = picked.reduce(LibraryEvent.Resumed)

        assertTrue(reloaded.selectedKeys.isEmpty())
    }

    @Test
    fun `picks stay while the library has not loaded`() {
        val picked = state.reduce(LibraryEvent.AllSelected)

        assertEquals(picked.selectedKeys, picked.reduce(LibraryEvent.Resumed).selectedKeys)
    }

    private fun item(index: Int): LibraryEntryItem =
        LibraryEntryItem(
            id = index.toLong(),
            key = WorkKey(sourceId = 1L, path = "/$index"),
            title = "Work $index",
            kind = MediaKind.MANGA,
            readCount = 0,
            totalCount = 1,
        )
}
