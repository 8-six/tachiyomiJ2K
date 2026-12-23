package eu.kanade.tachiyomi.feature.library.state

import eu.kanade.tachiyomi.domain.library.LibrarySearch
import eu.kanade.tachiyomi.domain.library.LibrarySearchComparator
import eu.kanade.tachiyomi.domain.library.LibrarySearchComparisonField
import eu.kanade.tachiyomi.domain.library.LibrarySearchField
import eu.kanade.tachiyomi.domain.library.SeriesType
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate

class LibrarySearchInsertTest {
    private val tag = LibrarySearchInsert.text(LibrarySearchOption.TAG)
    private val day = LocalDate.of(2024, 5, 9)

    @Test
    fun `the first term stands alone with the cursor between its quotes`() {
        assertEquals(LibrarySearchEdit(text = "tag:\"\"", cursor = 5, pendingStart = 0), tag.addedTo(""))
        assertEquals("-tag:\"\"", tag.copy(isExcluded = true).addedTo("  ").text)
    }

    @Test
    fun `a term joins the text as required, excluded or optional`() {
        assertEquals("frieren, tag:\"\"", tag.addedTo("frieren").text)
        assertEquals("frieren -tag:\"\"", tag.copy(isExcluded = true).addedTo("frieren").text)
        assertEquals("frieren || tag:\"\"", tag.copy(isOptional = true).addedTo("frieren").text)
        assertEquals(
            "frieren || -tag:\"\"",
            tag.copy(isExcluded = true, isOptional = true).addedTo("frieren").text,
        )
    }

    @Test
    fun `a separator left at the end gives way`() {
        for (query in listOf("frieren,", "frieren ||", "frieren -", "frieren  ")) {
            assertEquals("frieren, tag:\"\"", tag.addedTo(query).text, query)
        }
    }

    @Test
    fun `a finished value puts the cursor at the end and is not pending`() {
        val edit = LibrarySearchInsert.value(option = LibrarySearchOption.SERIES_TYPE, value = "manhwa").addedTo("a")

        assertEquals(LibrarySearchEdit(text = "a, st:manhwa", cursor = 12, pendingStart = null), edit)
    }

    @Test
    fun `numbers wait for their value and dates carry it`() {
        val unread = LibrarySearchInsert.number(LibrarySearchOption.UNREAD, LibrarySearchComparator.GT)
        val added =
            LibrarySearchInsert.date(
                option = LibrarySearchOption.DATE_ADDED,
                comparator = LibrarySearchComparator.LT,
                day = day,
            )

        assertEquals(LibrarySearchEdit(text = "unread>", cursor = 7, pendingStart = 0), unread.addedTo(""))
        assertEquals("added<2024-05-09", added.addedTo("").text)
    }

    @Test
    fun `a date range is one group`() {
        val range =
            LibrarySearchInsert.dateRange(
                option = LibrarySearchOption.DATE_ADDED,
                start = day,
                end = day.plusDays(3),
            )

        assertEquals("a || (added>=2024-05-09, added<=2024-05-12)", range.copy(isOptional = true).addedTo("a").text)
    }

    @Test
    fun `the search knows every token the builder types`() {
        for (option in LibrarySearchOption.entries) {
            val isComparison =
                option.kind == LibrarySearchOption.Kind.NUMBER || option.kind == LibrarySearchOption.Kind.DATE

            if (isComparison) {
                assertNotNull(LibrarySearchComparisonField.fromAlias(option.token), option.name)
            } else {
                assertNotNull(LibrarySearchField.fromAlias(option.token), option.name)
            }
        }

        assertEquals(
            LibrarySearchField.TAG,
            LibrarySearch
                .parse(tag.addedTo("a").text)
                .terms
                .last()
                .field,
        )
    }

    @Test
    fun `series type and score show only when they can narrow the library`() {
        val plain = LibrarySearchBuilderState(seriesTypes = listOf(SeriesType.MANGA)).options
        val full =
            LibrarySearchBuilderState(
                seriesTypes = listOf(SeriesType.MANGA, SeriesType.COMIC),
                hasScore = true,
            ).options

        assertFalse(LibrarySearchOption.SERIES_TYPE in plain)
        assertFalse(LibrarySearchOption.SCORE in plain)
        assertEquals(LibrarySearchOption.entries, full)
    }

    @Test
    fun `the library tells the builder its types, first date and trackers`() {
        val state = LibraryUiState(searchQuery = "a", trackers = listOf(LibraryTracker(id = 1L, name = "MyAnimeList")))
        val builder = state.searchBuilderState()

        assertTrue(builder.hasScore)
        assertTrue(builder.hasQuery)
        assertNull(builder.earliestDateAdded)
    }
}
