package eu.kanade.tachiyomi.source.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class FilterTest {
    private class SortFilter : Filter.Sort("Sort", arrayOf("Alpha", "Beta"))

    private class SelectFilter : Filter.Select<String>("Select", arrayOf("One", "Two"))

    private class TextFilter : Filter.Text("Text")

    private class CheckBoxFilter : Filter.CheckBox("Check")

    private class TriStateFilter : Filter.TriState("Tri")

    private class GroupFilter : Filter.Group<String>("Group", listOf("A", "B"))

    @Test
    fun `header and separator expose their names`() {
        val header = Filter.Header("Header")
        val separator = Filter.Separator()

        assertEquals("Header", header.name)
        assertEquals("", separator.name)
    }

    @Test
    fun `select keeps values and selected index`() {
        val filter = SelectFilter()

        assertEquals("Select", filter.name)
        assertEquals(listOf("One", "Two"), filter.values.toList())
        assertEquals(0, filter.state)
        filter.state = 1
        assertEquals(1, filter.state)
    }

    @Test
    fun `text checkbox and group use their defaults and accept updates`() {
        val text = TextFilter()
        val checkBox = CheckBoxFilter()
        val group = GroupFilter()

        assertEquals("", text.state)
        text.state = "hello"
        assertEquals("hello", text.state)
        assertFalse(checkBox.state)
        checkBox.state = true
        assertTrue(checkBox.state)
        assertEquals(listOf("A", "B"), group.state)
    }

    @Test
    fun `tristate reports ignored included and excluded`() {
        val filter = TriStateFilter()

        assertTrue(filter.isIgnored())
        assertFalse(filter.isIncluded())
        assertFalse(filter.isExcluded())
        filter.state = Filter.TriState.STATE_INCLUDE
        assertTrue(filter.isIncluded())
        filter.state = Filter.TriState.STATE_EXCLUDE
        assertTrue(filter.isExcluded())
    }

    @Test
    fun `sort starts without selection and holds a selection value`() {
        val filter = SortFilter()

        assertNull(filter.state)
        val selection = Filter.Sort.Selection(index = 1, ascending = false)

        filter.state = selection
        assertEquals(selection, filter.state)
        assertEquals(1, selection.index)
        assertFalse(selection.ascending)
    }

    @Test
    fun `filters compare by name and state`() {
        val first = TextFilter().apply { state = "same" }
        val second = TextFilter().apply { state = "same" }
        val third = TextFilter().apply { state = "other" }

        assertEquals(first, second)
        assertEquals(first.hashCode(), second.hashCode())
        assertNotEquals(first, third)
    }

    @Test
    fun `filter list wraps a list and varargs and iterates in order`() {
        val filters = listOf(Filter.Header("One"), Filter.Separator("Two"))
        val fromList = FilterList(filters)
        val fromVarargs = FilterList(Filter.Header("One"), Filter.Separator("Two"))
        val empty = FilterList()
        val varargsEmpty = FilterList(*emptyArray<Filter<*>>())

        assertEquals(filters, fromList.list)
        assertEquals(filters, fromVarargs.list)
        assertEquals(2, fromList.size)
        assertEquals(listOf("One", "Two"), fromList.map { it.name })
        assertEquals(fromList, fromVarargs)
        assertTrue(empty.isEmpty())
        assertEquals(empty, varargsEmpty)
    }
}
