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
        assertEquals("Tom & Jerry Second line", description.collapsed)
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
}
