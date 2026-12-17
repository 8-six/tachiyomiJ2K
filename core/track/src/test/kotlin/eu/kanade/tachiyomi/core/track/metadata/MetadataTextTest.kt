package eu.kanade.tachiyomi.core.track.metadata

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class MetadataTextTest {
    @Test
    fun `descriptions lose their markup`() {
        assertEquals("One\nTwo", MetadataText.cleanDescription("One<br>Two"))
        assertEquals("One\nTwo", MetadataText.cleanDescription("One< BR />Two"))
        assertEquals("A\n\nB", MetadataText.cleanDescription("<p>A</p><p>B</p>"))
        assertEquals("Bold text", MetadataText.cleanDescription("[b]Bold[/b] [url=http://x]text[/url]"))
        assertEquals("A\n\nB", MetadataText.cleanDescription("A" + "\n".repeat(5) + "B"))
        assertNull(MetadataText.cleanDescription("  <br>  "))
        assertNull(MetadataText.cleanDescription(null))
    }

    @Test
    fun `entities are decoded once`() {
        assertEquals(
            "Tom & \"Jerry\" <3 it's",
            MetadataText.cleanDescription("Tom &amp; &quot;Jerry&quot; &lt;3 it&#039;s"),
        )
        // An escaped entity stays the text of that entity.
        assertEquals("&lt;b&gt;", MetadataText.cleanDescription("&amp;lt;b&amp;gt;"))
    }

    @Test
    fun `names and tags have no blanks or duplicates`() {
        // The first spelling of a duplicate is kept.
        assertEquals("A, b", MetadataText.names("A, b", " ", "B", null, "a"))
        assertEquals("A, b", MetadataText.names(listOf("A, b", "B")))
        assertNull(MetadataText.names(null, " "))
        assertEquals(listOf("Action", "Drama"), MetadataText.tags(listOf("Action", " ", null, "action", "Drama")))
        assertNull(MetadataText.tags(listOf(null, " ")))
    }

    @Test
    fun `alternative titles leave out the title`() {
        assertEquals(
            listOf("Other", "Native"),
            MetadataText.alternativeTitles(title = " Main ", values = listOf("main", "Other", null, "other", "Native")),
        )
        assertNull(MetadataText.alternativeTitles(title = "Main", values = listOf("MAIN", " ")))
        assertEquals(listOf("Other"), MetadataText.alternativeTitles(title = null, values = listOf("Other")))
    }

    @Test
    fun `credits are split by what each person did`() {
        val credits = MetadataText.Credits()

        credits.add(name = "W", role = "Original Story")
        credits.add(name = "A", role = "Illustration")
        credits.add(name = "B", role = "Story & Art")
        credits.add(name = "U", role = null)
        credits.add(name = "X", role = "Translator")
        credits.add(name = null, role = "Story")
        credits.add(name = "w", role = "Writer")

        assertEquals("W, B, U", credits.authors())
        assertEquals("A, B", credits.artists())
        assertNull(MetadataText.Credits().authors())
    }

    @Test
    fun `statuses of the services`() {
        assertEquals(WorkPublishingStatus.ONGOING, MetadataText.status("RELEASING"))
        assertEquals(WorkPublishingStatus.ONGOING, MetadataText.status("currently_publishing"))
        assertEquals(WorkPublishingStatus.ONGOING, MetadataText.status("Currently Publishing"))
        assertEquals(WorkPublishingStatus.COMPLETED, MetadataText.status(" Finished "))
        assertEquals(WorkPublishingStatus.ON_HIATUS, MetadataText.status("on hiatus"))
        assertEquals(WorkPublishingStatus.CANCELLED, MetadataText.status("discontinued"))
        assertNull(MetadataText.status("not_yet_released"))
        assertNull(MetadataText.status(null))
    }

    @Test
    fun `title style falls back through the other names`() {
        assertEquals("En", MetadataText.pickTitle(style = "auto", english = "En", romaji = "Ro", native = "Na"))
        assertEquals("Ro", MetadataText.pickTitle(style = "auto", english = null, romaji = "Ro", native = "Na"))
        assertEquals("Ro", MetadataText.pickTitle(style = "romaji", english = "En", romaji = "Ro", native = "Na"))
        assertEquals("Na", MetadataText.pickTitle(style = "native", english = "En", romaji = "Ro", native = "Na"))
        assertEquals("En", MetadataText.pickTitle(style = "native", english = " En ", romaji = null, native = null))
        assertNull(MetadataText.pickTitle(style = "auto", english = " ", romaji = null, native = null))
    }

    @Test
    fun `an order of title styles is tried first to last, then any title`() {
        val order = listOf(MetadataOptions.TITLE_NATIVE)

        assertEquals("Na", MetadataText.pickTitle(order = order, english = "En", romaji = "Ro", native = "Na"))
        assertEquals("En", MetadataText.pickTitle(order = order, english = "En", romaji = "Ro", native = null))
        assertEquals("Ro", MetadataText.pickTitle(order = emptyList(), english = null, romaji = "Ro", native = "Na"))
    }

    @Test
    fun `options default to the order of their style`() {
        assertEquals(
            listOf(MetadataOptions.TITLE_ROMAJI, MetadataOptions.TITLE_ENGLISH, MetadataOptions.TITLE_NATIVE),
            MetadataOptions(titleStyle = MetadataOptions.TITLE_ROMAJI).titleOrder,
        )
        assertEquals(
            listOf(MetadataOptions.TITLE_ENGLISH, MetadataOptions.TITLE_ROMAJI, MetadataOptions.TITLE_NATIVE),
            MetadataOptions().titleOrder,
        )
        assertEquals(MetadataOptions.DEFAULT_MIN_TAG_RANK, MetadataOptions().minTagRank)
    }
}
