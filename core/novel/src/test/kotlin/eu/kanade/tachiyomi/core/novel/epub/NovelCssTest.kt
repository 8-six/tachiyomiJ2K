package eu.kanade.tachiyomi.core.novel.epub

import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class NovelCssTest {
    private fun styled(
        html: String,
        css: String,
        fonts: Map<String, String> = emptyMap(),
    ): Document {
        val document = Jsoup.parse(html)

        NovelCss.parse(css).apply(document, fonts)

        return document
    }

    private fun styleOf(
        document: Document,
        selector: String,
    ): String = checkNotNull(document.selectFirst(selector)).attr("style")

    private fun fontSizeStyle(value: String): String {
        val document = Jsoup.parse("<p>x</p>")

        NovelCss.parse("p { font-size: $value; }").apply(document, emptyMap())

        return styleOf(document, "p")
    }

    @Test
    fun `class beats tag regardless of order`() {
        val document =
            styled(html = """<p class="x">t</p>""", css = ".x { text-align: center; } p { text-align: left; }")

        assertTrue(styleOf(document, "p").contains("text-align:center;"))
    }

    @Test
    fun `id beats class regardless of order`() {
        val document =
            styled(html = """<p id="i" class="x">t</p>""", css = "#i { text-align: center; } .x { text-align: right; }")

        assertTrue(styleOf(document, "p").contains("text-align:center;"))
    }

    @Test
    fun `later rule wins at equal specificity`() {
        val document = styled(html = "<p>t</p>", css = "p { text-align: left; } p { text-align: right; }")

        assertTrue(styleOf(document, "p").contains("text-align:right;"))
    }

    @Test
    fun `plus makes the later sheet win at equal specificity`() {
        val document = Jsoup.parse("<p>t</p>")

        NovelCss
            .parse("p { font-weight: bold; }")
            .plus(NovelCss.parse("p { font-weight: normal; font-style: italic; }"))
            .apply(document, emptyMap())
        assertFalse(styleOf(document, "p").contains("font-weight"))
        assertTrue(styleOf(document, "p").contains("font-style:italic;"))
    }

    @Test
    fun `inline style beats a stylesheet id rule`() {
        val document = styled(html = """<p id="i" style="text-align:right">t</p>""", css = "#i { text-align: center; }")

        assertEquals("text-align:right;", styleOf(document, "p"))
    }

    @Test
    fun `descendant selector matches only inside`() {
        val document =
            styled(
                html = """<div class="x"><p id="inside">a</p></div><p id="outside">b</p>""",
                css = "div.x p { font-weight: bold; }",
            )

        assertTrue(styleOf(document, "#inside").contains("font-weight:bold;"))
        assertFalse(styleOf(document, "#outside").contains("font-weight"))
    }

    @Test
    fun `child combinator matches only a direct child`() {
        val document =
            styled(
                html = """<div id="d"><p id="direct">a</p><span><p id="nested">b</p></span></div>""",
                css = "div > p { font-weight: bold; }",
            )

        assertTrue(styleOf(document, "#direct").contains("font-weight:bold;"))
        assertFalse(styleOf(document, "#nested").contains("font-weight"))
    }

    @Test
    fun `pseudo selectors are skipped`() {
        val document =
            styled(
                html = "<p>t</p>",
                css = "p:first-child { font-weight: bold; } p::first-letter { font-style: italic; }",
            )

        assertEquals("", styleOf(document, "p"))
    }

    @Test
    fun `media print is dropped and media screen is kept`() {
        val document =
            styled(
                html = "<p>t</p>",
                css = "@media print { p { font-weight: bold; } } @media screen { p { font-style: italic; } }",
            )

        assertFalse(styleOf(document, "p").contains("font-weight"))
        assertTrue(styleOf(document, "p").contains("font-style:italic;"))
    }

    @Test
    fun `font size conversions`() {
        assertEquals("font-size:1.2em;", fontSizeStyle("1.2em"))
        assertEquals("font-size:0.8em;", fontSizeStyle("80%"))
        assertEquals("font-size:0.85em;", fontSizeStyle("small"))
        assertEquals("font-size:1.5em;", fontSizeStyle("24px"))
        assertEquals("font-size:1.5em;", fontSizeStyle("18pt"))
        assertEquals("font-size:2.5em;", fontSizeStyle("5em"))
        assertEquals("font-size:0.5em;", fontSizeStyle("0.1em"))
        assertEquals("", fontSizeStyle("medium"))
        assertEquals("", fontSizeStyle("16px"))
    }

    @Test
    fun `normal weight overrides an earlier bold`() {
        val document =
            styled(html = """<p class="x">t</p>""", css = "p { font-weight: bold; } .x { font-weight: normal; }")

        assertFalse(styleOf(document, "p").contains("font-weight"))
    }

    @Test
    fun `text decoration underline and line-through`() {
        val both = styled(html = "<p>t</p>", css = "p { text-decoration: underline line-through; }")

        assertTrue(styleOf(both, "p").contains("text-decoration:underline line-through;"))
        val strike = styled(html = "<p>t</p>", css = "p { text-decoration-line: line-through; }")

        assertTrue(styleOf(strike, "p").contains("text-decoration:line-through;"))
    }

    @Test
    fun `display none is emitted and a later display overrides it`() {
        val hidden = styled(html = """<p class="h">t</p>""", css = ".h { display: none; }")

        assertTrue(styleOf(hidden, "p").contains("display:none;"))
        val shown = styled(html = """<p class="h">t</p>""", css = ".h { display: none; } .h { display: block; }")

        assertFalse(styleOf(shown, "p").contains("display"))
    }

    @Test
    fun `font face family resolves to the embedded font`() {
        val css =
            """@font-face { font-family: "My Font"; src: url(fonts/my.woff2) format("woff2"); }""" +
                """ p { font-family: "My Font", serif; }"""
        val parsed = NovelCss.parse(css)

        assertEquals(1, parsed.fontFaces.size)
        assertEquals("My Font", parsed.fontFaces[0].family)
        assertEquals("fonts/my.woff2", parsed.fontFaces[0].src)
        val document = Jsoup.parse("<p>t</p>")

        parsed.apply(document, mapOf("my font" to "file:///cache/my.woff2"))
        assertEquals("file:///cache/my.woff2", checkNotNull(document.selectFirst("p")).attr("data-novel-font"))
        assertFalse(styleOf(document, "p").contains("font-family"))
    }

    @Test
    fun `generic monospace is the first family that resolves`() {
        val document = styled(html = "<p>t</p>", css = "p { font-family: \"Missing\", monospace, serif; }")

        assertTrue(styleOf(document, "p").contains("font-family:monospace;"))
        assertEquals("", checkNotNull(document.selectFirst("p")).attr("data-novel-font"))
    }

    @Test
    fun `writing mode on html lands on body`() {
        val document = styled(html = "<p>t</p>", css = "html { -epub-writing-mode: vertical-rl; }")

        assertTrue(document.body().attr("style").contains("writing-mode:vertical-rl;"))
    }
}
