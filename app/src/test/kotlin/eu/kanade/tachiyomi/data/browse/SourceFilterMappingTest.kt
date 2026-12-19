package eu.kanade.tachiyomi.data.browse

import eu.kanade.tachiyomi.feature.browse.state.SourceFilter
import eu.kanade.tachiyomi.feature.browse.state.TriStateValue
import eu.kanade.tachiyomi.source.model.Filter
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SourceFilterMappingTest {
    @Test
    fun `every filter kind reads as a value with its default state`() {
        assertEquals(DEFAULTS, testFilterList().toSourceFilters())
    }

    @Test
    fun `edited values are written back onto a fresh list by position`() {
        val edited =
            DEFAULTS
                .toMutableList()
                .apply {
                    set(TEXT, SourceFilter.Text(name = "Author", text = "Oda"))
                    set(CHECK, SourceFilter.CheckBox(name = "Completed", isChecked = true))
                    set(TRI_STATE, SourceFilter.TriState(name = "Adult", state = TriStateValue.EXCLUDE))
                    set(SELECT, SourceFilter.Select(name = "Year", options = listOf("2024", "2025"), selected = 0))
                    set(SORT, SourceFilter.Sort(name = "Order", options = SORTS, selection = null))
                    set(
                        GROUP,
                        SourceFilter.Group(
                            name = "Genres",
                            children =
                                listOf(
                                    SourceFilter.TriState(name = "Action", state = TriStateValue.INCLUDE),
                                    SourceFilter.CheckBox(name = "Drama", isChecked = true),
                                ),
                        ),
                    )
                }

        val applied = testFilterList().applied(edited)

        assertEquals(edited, applied.toSourceFilters())
        assertEquals(Filter.TriState.STATE_EXCLUDE, applied[TRI_STATE].state)
    }

    @Test
    fun `a filter whose kind changed keeps the source's default`() {
        val shifted =
            DEFAULTS.toMutableList().apply { set(TEXT, SourceFilter.CheckBox(name = "Author", isChecked = true)) }

        assertEquals(DEFAULTS, testFilterList().applied(shifted).toSourceFilters())
    }

    @Test
    fun `no values leave the source's defaults`() {
        assertEquals(DEFAULTS, testFilterList().applied(emptyList()).toSourceFilters())
    }

    private companion object {
        const val TEXT = 2
        const val CHECK = 3
        const val TRI_STATE = 4
        const val SELECT = 5
        const val SORT = 6
        const val GROUP = 7
        val SORTS = listOf("Name", "Date")
        val DEFAULTS =
            listOf(
                SourceFilter.Header("Note"),
                SourceFilter.Separator(),
                SourceFilter.Text(name = "Author"),
                SourceFilter.CheckBox(name = "Completed"),
                SourceFilter.TriState(name = "Adult"),
                SourceFilter.Select(name = "Year", options = listOf("2024", "2025"), selected = 1),
                SourceFilter.Sort(
                    name = "Order",
                    options = SORTS,
                    selection = SourceFilter.SortSelection(index = 1, isAscending = false),
                ),
                SourceFilter.Group(
                    name = "Genres",
                    children = listOf(SourceFilter.TriState(name = "Action"), SourceFilter.CheckBox(name = "Drama")),
                ),
            )
    }
}
