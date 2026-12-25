package eu.kanade.tachiyomi.core.ui.markup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// The expected texts spell their line breaks out, which reads better than raw strings across lines.
@Suppress("StringShouldBeRawString")
class MarkupParserTest {
    @Test
    fun `a blank description is empty`() {
        assertEquals(MarkupText(), MarkupParser.parse(raw = null, withImages = true))
        assertTrue(MarkupParser.parse(raw = "  \n ", withImages = true).isBlank)
    }

    @Test
    fun `plain text keeps its line breaks and decodes entities`() {
        val description = MarkupParser.parse(raw = "  Tom &amp; Jerry\n\n\n\nSecond line  ", withImages = false)

        assertEquals("Tom & Jerry\n\nSecond line", description.text)
    }

    @Test
    fun `html becomes text with paragraphs, breaks and list items`() {
        val description =
            MarkupParser.parse(
                raw = "<p>First &quot;one&quot;</p>\n<p>Two<br>lines</p><ul><li>A</li><li>B</li></ul>",
                withImages = false,
            )

        assertEquals("First \"one\"\n\nTwo\nlines\n\n• A\n• B", description.text)
    }

    @Test
    fun `html links and pictures are kept apart from the text`() {
        val raw = """<p>Read <a href="https://example.org/raw">the raws</a>.</p><img src="https://example.org/a.png">"""

        val description = MarkupParser.parse(raw = raw, withImages = true)

        assertEquals("Read the raws.", description.text)
        assertEquals(listOf(MarkupLink(start = 5, end = 13, url = "https://example.org/raw")), description.links)
        assertEquals(listOf("https://example.org/a.png"), description.images)
    }

    @Test
    fun `markdown pictures and links follow J2K's markdown rendering`() {
        val raw = "![cover](https://example.org/c.jpg)\nSee [the site](https://example.org) or https://x.org/p."

        val withImages = MarkupParser.parse(raw = raw, withImages = true)
        val withoutImages = MarkupParser.parse(raw = raw, withImages = false)

        assertEquals("See the site or https://x.org/p.", withImages.text)
        assertEquals(
            listOf(
                MarkupLink(start = 4, end = 12, url = "https://example.org"),
                MarkupLink(start = 16, end = 31, url = "https://x.org/p"),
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
                "a **b** c" to MarkupMark.BOLD,
                "a __b__ c" to MarkupMark.BOLD,
                "a *b* c" to MarkupMark.ITALIC,
                "a _b_ c" to MarkupMark.ITALIC,
                "a ~~b~~ c" to MarkupMark.STRIKE,
                "a `b` c" to MarkupMark.CODE,
                "a <b>b</b> c" to MarkupMark.BOLD,
            )

        marks.forEach { (raw, mark) ->
            val description = MarkupParser.parse(raw = raw, withImages = false)

            assertEquals(raw, "a b c", description.text)
            assertEquals(raw, listOf(MarkupStyle(start = 2, end = 3, mark = mark)), description.styles)
        }
    }

    @Test
    fun `headings, lists, quotes and rules are drawn`() {
        val description =
            MarkupParser.parse(raw = "### Title\nText\n- one\n* two\n> said\n***\nend", withImages = false)

        assertEquals("Title\n\nText\n• one\n• two\nsaid\n———\nend", description.text)
        assertEquals(
            listOf(
                MarkupStyle(start = 0, end = 5, mark = MarkupMark.HEADING),
                MarkupStyle(start = 24, end = 28, mark = MarkupMark.ITALIC),
            ),
            description.styles,
        )
    }

    @Test
    fun `stars stay open over a blank line as in J2K`() {
        val description = MarkupParser.parse(raw = "**a  \n\n\nb**\nc", withImages = false)

        assertEquals("a\n\nb\nc", description.text)
        assertEquals(listOf(MarkupStyle(start = 0, end = 4, mark = MarkupMark.BOLD)), description.styles)
    }

    @Test
    fun `marks that are not markdown stay as written`() {
        listOf("5 * 3 * 2", "2*3*4", "snake_case_name", "a < b, c > d", "I <3 you", "* ", "**", "\\u").forEach { raw ->
            val description = MarkupParser.parse(raw = raw, withImages = false)

            assertEquals(raw.trim(), description.text)
            assertEquals(raw, emptyList<MarkupStyle>(), description.styles)
        }

        assertEquals("*a*", MarkupParser.parse(raw = "\\*a\\*", withImages = false).text)
    }

    @Test
    fun `a name in angle brackets is text, not a tag`() {
        mapOf(
            "codenamed \\<Crow\\> has" to "codenamed <Crow> has",
            "codenamed \\<Old Crow\\> has" to "codenamed <Old Crow> has",
            "codenamed <Crow> has" to "codenamed <Crow> has",
            "codenamed \\&lt;Crow\\&gt; has" to "codenamed <Crow> has",
        ).forEach { (raw, shown) ->
            val text = MarkupParser.parse(raw = "$raw <i>spent</i>", withImages = false).text

            assertEquals("$shown spent", text)
        }
    }

    @Test
    fun `an address keeps its marks and a link its style`() {
        val raw = "[**Raw**](https://x.org/a_b_(c)_d \"t\") https://x.org/e_f_g <https://x.org/h>"
        val description = MarkupParser.parse(raw = raw, withImages = false)

        assertEquals("Raw https://x.org/e_f_g https://x.org/h", description.text)
        assertEquals(
            listOf("https://x.org/a_b_(c)_d", "https://x.org/e_f_g", "https://x.org/h"),
            description.links.map(MarkupLink::url),
        )
        assertEquals(listOf(MarkupStyle(start = 0, end = 3, mark = MarkupMark.BOLD)), description.styles)
    }

    @Test
    fun `text with a few tags keeps its own line breaks`() {
        val description = MarkupParser.parse(raw = "One\n\n<i>Two</i>\nThree", withImages = false)

        assertEquals("One\n\nTwo\nThree", description.text)
    }

    @Test
    fun `markdown is read inside html breaks too`() {
        val description = MarkupParser.parse(raw = "**A**<br>\nb\n\nc", withImages = false)

        assertEquals("A\nb\n\nc", description.text)
        assertEquals(listOf(MarkupStyle(start = 0, end = 1, mark = MarkupMark.BOLD)), description.styles)
    }
}
