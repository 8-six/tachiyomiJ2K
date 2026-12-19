package eu.kanade.tachiyomi.feature.browse.state

import eu.kanade.tachiyomi.feature.browse.state.SourceFilter.SortSelection
import eu.kanade.tachiyomi.feature.browse.state.TriStateValue.EXCLUDE
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SavedFiltersTest {
    @Test
    fun `only the filters that differ from the defaults are kept, by name`() {
        val completed =
            DEFAULTS.replaced(SourceFilterPath(index = 1), SourceFilter.CheckBox("Completed", isChecked = true))
        val excluded =
            completed.replaced(SourceFilterPath(index = 2, child = 0), SourceFilter.TriState("Action", EXCLUDE))
        val changed = excluded.replaced(SourceFilterPath(index = 3), SORT.copy(selection = SortSelection(1, true)))

        assertEquals(
            listOf(
                SavedFilter.CheckBox(name = "Completed", isChecked = true),
                SavedFilter.Group(name = "Genres", children = listOf(SavedFilter.TriState(name = "Action", state = 2))),
                SavedFilter.Sort(name = "Sort", value = "Latest", isAscending = true),
            ),
            changed.diffFrom(DEFAULTS),
        )
    }

    @Test
    fun `saved filters go back onto the filters they came from`() {
        val saved =
            listOf(
                SavedFilter.CheckBox(name = "Completed", isChecked = true),
                SavedFilter.Select(name = "Type", value = "Manhwa"),
            )
        val (filters, result) = saved.applyTo(DEFAULTS, isStrict = true)

        assertEquals(FilterApplyResult.ALL, result)
        assertEquals(SourceFilter.CheckBox(name = "Completed", isChecked = true), filters[1])
        assertEquals(1, (filters[4] as SourceFilter.Select).selected)
    }

    @Test
    fun `on its own source a missing filter is not guessed and the rest still apply`() {
        val saved =
            listOf(
                SavedFilter.CheckBox(name = "Completed", isChecked = true),
                SavedFilter.Text(name = "Author", text = "Oda"),
            )
        val (filters, result) = saved.applyTo(DEFAULTS, isStrict = true)

        assertEquals(FilterApplyResult.SOME, result)
        assertEquals(SourceFilter.CheckBox(name = "Completed", isChecked = true), filters[1])
    }

    @Test
    fun `on another source a genre is found by its value`() {
        val saved = listOf(SavedFilter.TriState(name = "Tags", state = 1))
        val other = listOf(SourceFilter.Group("Genres", listOf(SourceFilter.TriState("Action"))))
        val (_, none) = saved.applyTo(other, isStrict = true)
        val (filters, result) =
            listOf(SavedFilter.Group("Tags", listOf(SavedFilter.TriState("Action", state = 1))))
                .applyTo(other, isStrict = false)

        assertEquals(FilterApplyResult.NONE, none)
        assertEquals(FilterApplyResult.ALL, result)
        assertEquals(
            SourceFilter.TriState("Action", TriStateValue.INCLUDE),
            (filters.single() as SourceFilter.Group).children.single(),
        )
    }

    private companion object {
        val SORT = SourceFilter.Sort(name = "Sort", options = listOf("Popular", "Latest"))
        val DEFAULTS =
            listOf(
                SourceFilter.Header(name = "Status"),
                SourceFilter.CheckBox(name = "Completed"),
                SourceFilter.Group(name = "Genres", children = listOf(SourceFilter.TriState(name = "Action"))),
                SORT,
                SourceFilter.Select(name = "Type", options = listOf("Manga", "Manhwa")),
            )
    }
}
