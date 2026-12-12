package eu.kanade.tachiyomi.data.preference

import eu.kanade.tachiyomi.data.track.metadata.MetadataOptions
import eu.kanade.tachiyomi.data.track.metadata.MetadataText
import org.junit.Assert.assertEquals
import org.junit.Test

// 8SIX -->
class OrderedSelectionTest {
    private val all = listOf("a", "b", "c", "d")
    private val defaults = OrderedSelection.Defaults(order = listOf("c", "a"), enabled = setOf("c", "a"))

    private fun List<OrderedSelection.Item>.text() = joinToString(",") { if (it.enabled) it.key else "!${it.key}" }

    @Test
    fun `an empty value uses the defaults, then the rest off`() {
        assertEquals("c,a,!b,!d", OrderedSelection.decode("", all, defaults).text())
    }

    @Test
    fun `a saved value keeps its order, drops unknown entries and appends new ones off`() {
        assertEquals("d,!b,a,!c", OrderedSelection.decode("d,!b,gone,a", all, defaults).text())
    }

    @Test
    fun `encode and decode round trip`() {
        val items = OrderedSelection.decode("b,!a,d,!c", all, defaults)
        assertEquals("b,!a,d,!c", OrderedSelection.encode(items))
        assertEquals(listOf("b", "d"), OrderedSelection.enabled("b,!a,d,!c", all, defaults))
    }

    @Test
    fun `title order falls back to the next style, then any title`() {
        val order = listOf(MetadataOptions.TITLE_NATIVE, MetadataOptions.TITLE_ROMAJI)
        assertEquals("Na", MetadataText.pickTitle(order, "En", "Ro", "Na"))
        assertEquals("Ro", MetadataText.pickTitle(order, "En", "Ro", null))
        assertEquals("En", MetadataText.pickTitle(order, "En", null, null))
    }
}
// 8SIX <--
