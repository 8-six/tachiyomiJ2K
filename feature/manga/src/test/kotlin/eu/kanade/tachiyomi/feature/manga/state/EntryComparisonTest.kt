package eu.kanade.tachiyomi.feature.manga.state

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class EntryComparisonTest {
    private val current =
        WorkEditFields(title = "Blue Period", author = "Yamaguchi", status = 1, genres = listOf("Art"))
    private val baka =
        EntryLookupOffer(service = "MangaBaka", fields = EntryLookupFields(title = "Blue Period", status = 2))
    private val aniList =
        EntryLookupOffer(
            service = "AniList",
            fields = EntryLookupFields(title = "Ao no Period", genres = listOf("Art")),
        )

    @Test
    fun `only details a service has another value for are compared`() {
        assertEquals(
            listOf(
                EntryCompareRow(field = EntryCompareField.TITLE, offers = listOf(aniList)),
                EntryCompareRow(field = EntryCompareField.STATUS, offers = listOf(baka)),
            ),
            EntryLookup(offers = listOf(baka, aniList)).comparedTo(current),
        )
        assertTrue(EntryLookup().comparedTo(current).isEmpty())
    }

    @Test
    fun `taking one detail leaves the others and filling takes every one given`() {
        val offered = EntryLookupFields(title = "Ao no Period", author = "Someone", genres = listOf("Drama"))

        assertEquals(current.copy(title = "Ao no Period"), current.taking(EntryCompareField.TITLE, offered))
        assertEquals(
            current.copy(title = "Ao no Period", author = "Someone", genres = listOf("Drama")),
            current.filledFrom(offered),
        )
        assertEquals(current, current.filledFrom(EntryLookupFields()))
    }

    @Test
    fun `filling the empty fields leaves the written ones`() {
        val offered =
            EntryLookupFields(title = "Ao no Period", artist = "Someone", status = 2, genres = listOf("Drama"))

        assertEquals(current.copy(artist = "Someone"), current.filledWhereEmpty(offered))
        assertEquals(
            WorkEditFields(title = "Ao no Period", artist = "Someone", status = 2, genres = listOf("Drama")),
            WorkEditFields().filledWhereEmpty(offered),
        )
    }
}
