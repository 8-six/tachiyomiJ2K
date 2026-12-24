package eu.kanade.tachiyomi.feature.manga.state

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

// The expected texts spell their line breaks out, which reads better than raw strings across lines.
@Suppress("StringShouldBeRawString")
class DescriptionParserTest {
    @Test
    fun `a blank description is empty`() {
        assertEquals(EntryDescription(), DescriptionParser.parse(raw = null, withImages = true))
        assertTrue(DescriptionParser.parse(raw = "  \n ", withImages = true).isBlank)
    }

    @Test
    fun `plain text keeps its line breaks and decodes entities`() {
        val description = DescriptionParser.parse(raw = "  Tom &amp; Jerry\n\n\n\nSecond line  ", withImages = false)

        assertEquals("Tom & Jerry\n\nSecond line", description.text)
    }

    @Test
    fun `html becomes text with paragraphs, breaks and list items`() {
        val description =
            DescriptionParser.parse(
                raw = "<p>First &quot;one&quot;</p>\n<p>Two<br>lines</p><ul><li>A</li><li>B</li></ul>",
                withImages = false,
            )

        assertEquals("First \"one\"\n\nTwo\nlines\n\n• A\n• B", description.text)
    }

    @Test
    fun `html links and pictures are kept apart from the text`() {
        val raw = """<p>Read <a href="https://example.org/raw">the raws</a>.</p><img src="https://example.org/a.png">"""

        val description = DescriptionParser.parse(raw = raw, withImages = true)

        assertEquals("Read the raws.", description.text)
        assertEquals(listOf(DescriptionLink(start = 5, end = 13, url = "https://example.org/raw")), description.links)
        assertEquals(listOf("https://example.org/a.png"), description.images)
    }

    @Test
    fun `markdown pictures and links follow J2K's markdown rendering`() {
        val raw = "![cover](https://example.org/c.jpg)\nSee [the site](https://example.org) or https://x.org/p."

        val withImages = DescriptionParser.parse(raw = raw, withImages = true)
        val withoutImages = DescriptionParser.parse(raw = raw, withImages = false)

        assertEquals("See the site or https://x.org/p.", withImages.text)
        assertEquals(
            listOf(
                DescriptionLink(start = 4, end = 12, url = "https://example.org"),
                DescriptionLink(start = 16, end = 31, url = "https://x.org/p"),
            ),
            withImages.links,
        )
        assertEquals(listOf("https://example.org/c.jpg"), withImages.images)
        assertEquals(emptyList<String>(), withoutImages.images)
        assertEquals(withImages.text, withoutImages.text)
    }

    @Test
    fun `markdown marks become styles and leave the text`() {
        val marks =
            mapOf(
                "a **b** c" to DescriptionMark.BOLD,
                "a __b__ c" to DescriptionMark.BOLD,
                "a *b* c" to DescriptionMark.ITALIC,
                "a _b_ c" to DescriptionMark.ITALIC,
                "a ~~b~~ c" to DescriptionMark.STRIKE,
                "a `b` c" to DescriptionMark.CODE,
                "a <b>b</b> c" to DescriptionMark.BOLD,
            )

        marks.forEach { (raw, mark) ->
            val description = DescriptionParser.parse(raw = raw, withImages = false)

            assertEquals("a b c", description.text, raw)
            assertEquals(listOf(DescriptionStyle(start = 2, end = 3, mark = mark)), description.styles, raw)
        }
    }

    @Test
    fun `headings, lists, quotes and rules are drawn`() {
        val description =
            DescriptionParser.parse(raw = "### Title\nText\n- one\n* two\n> said\n***\nend", withImages = false)

        assertEquals("Title\n\nText\n• one\n• two\nsaid\n———\nend", description.text)
        assertEquals(
            listOf(
                DescriptionStyle(start = 0, end = 5, mark = DescriptionMark.HEADING),
                DescriptionStyle(start = 24, end = 28, mark = DescriptionMark.ITALIC),
            ),
            description.styles,
        )
    }

    @Test
    fun `stars stay open over a blank line as in J2K`() {
        val description = DescriptionParser.parse(raw = "**a  \n\n\nb**\nc", withImages = false)

        assertEquals("a\n\nb\nc", description.text)
        assertEquals(listOf(DescriptionStyle(start = 0, end = 4, mark = DescriptionMark.BOLD)), description.styles)
    }

    @Test
    fun `marks that are not markdown stay as written`() {
        listOf("5 * 3 * 2", "2*3*4", "snake_case_name", "a < b, c > d", "I <3 you", "* ", "**", "\\u").forEach { raw ->
            val description = DescriptionParser.parse(raw = raw, withImages = false)

            assertEquals(raw.trim(), description.text)
            assertEquals(emptyList<DescriptionStyle>(), description.styles, raw)
        }

        assertEquals("*a*", DescriptionParser.parse(raw = "\\*a\\*", withImages = false).text)
    }

    @Test
    fun `an address keeps its marks and a link its style`() {
        val raw = "[**Raw**](https://x.org/a_b_(c)_d \"t\") https://x.org/e_f_g <https://x.org/h>"
        val description = DescriptionParser.parse(raw = raw, withImages = false)

        assertEquals("Raw https://x.org/e_f_g https://x.org/h", description.text)
        assertEquals(
            listOf("https://x.org/a_b_(c)_d", "https://x.org/e_f_g", "https://x.org/h"),
            description.links.map(DescriptionLink::url),
        )
        assertEquals(listOf(DescriptionStyle(start = 0, end = 3, mark = DescriptionMark.BOLD)), description.styles)
    }

    @Test
    fun `text with a few tags keeps its own line breaks`() {
        val description = DescriptionParser.parse(raw = "One\n\n<i>Two</i>\nThree", withImages = false)

        assertEquals("One\n\nTwo\nThree", description.text)
    }

    @Test
    fun `markdown is read inside html breaks too`() {
        val description = DescriptionParser.parse(raw = "**A**<br>\nb\n\nc", withImages = false)

        assertEquals("A\nb\n\nc", description.text)
        assertEquals(listOf(DescriptionStyle(start = 0, end = 1, mark = DescriptionMark.BOLD)), description.styles)
    }
}
