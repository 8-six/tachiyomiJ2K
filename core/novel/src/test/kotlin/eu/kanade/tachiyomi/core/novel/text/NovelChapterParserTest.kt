package eu.kanade.tachiyomi.core.novel.text

import eu.kanade.tachiyomi.core.novel.document.InlinePayload
import eu.kanade.tachiyomi.core.novel.document.LinkTarget
import eu.kanade.tachiyomi.core.novel.document.ResourceKey
import eu.kanade.tachiyomi.core.novel.document.StyleOrigin
import eu.kanade.tachiyomi.core.novel.document.TextDirection
import eu.kanade.tachiyomi.core.novel.document.blockIndexAt
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class NovelChapterParserTest {
    private fun texts(html: String) =
        NovelChapterParser.parse(html).blocks.map { (it as? NovelTextBlock)?.text ?: it.javaClass.simpleName }

    @Test
    fun `paragraphs with collapsed whitespace`() {
        val content = NovelChapterParser.parse("<p>  One\n   two  three </p>\n<p></p><p>&nbsp;</p><div>Four</div>")

        assertEquals(listOf("One two  three", "Four"), content.blocks.map { (it as NovelTextBlock).text })
        assertEquals("One two  three\nFour", content.text)
        assertEquals(15, content.blocks[1].start)
    }

    @Test
    fun `double line breaks split paragraphs, single ones stay`() {
        assertEquals(listOf("a\nb", "c"), texts("a<br>b<br><br>c"))
        assertEquals(listOf("x", "y"), texts("<div>x<br/> <br/>y<br></div>"))
    }

    @Test
    fun `plain text is split by lines`() {
        assertEquals(
            listOf("First line.", "Second line."),
            texts(listOf("First line.", "", "  Second line.  ", "").joinToString("\n")),
        )
    }

    @Test
    fun `inline styles become spans relative to the block`() {
        val html = """<p>Hi <b>bold <i>both</i></b> <span style="font-style: italic">it</span></p>"""
        val block = NovelChapterParser.parse(html).blocks.single()

        block as NovelTextBlock
        assertEquals("Hi bold both it", block.text)
        assertTrue(NovelSpan(start = 8, end = 12, style = NovelStyle.ITALIC) in block.spans)
        assertTrue(NovelSpan(start = 3, end = 12, style = NovelStyle.BOLD) in block.spans)
        assertTrue(
            NovelSpan(start = 13, end = 15, style = NovelStyle.ITALIC, origin = StyleOrigin.AUTHOR) in block.spans,
        )
    }

    @Test
    fun `scripts, hidden elements, ads and site navigation are dropped`() {
        val html =
            listOf(
                """<script>var a = 1;</script><style>p{}</style>""",
                """<div class="ads-box">Buy now</div><div id="adsbygoogle">x</div>""",
                """<p style="display: none">hidden</p>""",
                """<p><a href="/c/1">Previous Chapter</a> | <a href="/c/3">Next Chapter</a></p>""",
                """<p>Story <a href="https://x.org/n1">note</a></p>""",
                """<div class="headline">Kept</div>""",
            ).joinToString("\n")

        assertEquals(listOf("Story note", "Kept"), texts(html))
    }

    @Test
    fun `headings, quotes, lists, rules and alignment`() {
        val content =
            NovelChapterParser.parse(
                "<h2>Chapter 1</h2><blockquote><p>Said</p></blockquote><ol><li>a</li><li>b</li></ol><hr>" +
                    "<p style=\"text-align:center\">mid</p><p>* * *</p>",
            )
        val blocks = content.blocks

        assertEquals(NovelTextKind.HEADING, (blocks[0] as NovelTextBlock).kind)
        assertEquals(2, (blocks[0] as NovelTextBlock).level)
        assertEquals(NovelTextKind.QUOTE, (blocks[1] as NovelTextBlock).kind)
        assertEquals(
            listOf("1. a", "2. b"),
            blocks.subList(fromIndex = 2, toIndex = 4).map { (it as NovelTextBlock).text },
        )
        assertTrue(blocks[4] is NovelRuleBlock)
        assertEquals(NovelAlign.CENTER, (blocks[5] as NovelTextBlock).align)
        assertEquals(NovelAlign.CENTER, (blocks[6] as NovelTextBlock).align)
    }

    @Test
    fun `images resolve against the chapter url and take one character`() {
        val references = mutableMapOf<ResourceKey, String>()
        val content =
            NovelChapterParser.parse(
                html =
                    """<p>Before</p><p><img data-src="/i/1.jpg" src="data:image/gif;base64,R0" alt="Map"></p>""" +
                        """<img src="t.gif" width="1"><p>After</p>""",
                baseUrl = "https://site.org/novel/c1",
            ) { key, uri -> references[key] = uri }

        val image = content.blocks[1] as NovelImageBlock

        assertEquals("https://site.org/i/1.jpg", references[image.resource])
        assertEquals("Map", image.alt)
        assertEquals(3, content.blocks.size)
        assertEquals("Before\n￼\nAfter", content.text)
    }

    @Test
    fun `ruby keeps the base text and the annotation`() {
        val html = "<p><ruby>漢<rp>(</rp><rt>かん</rt><rp>)</rp>字<rt>じ</rt></ruby>です</p>"
        val block = NovelChapterParser.parse(html).blocks.single() as NovelTextBlock

        assertEquals("漢字です", block.text)
        assertEquals(
            NovelSpan(
                start = 0,
                end = 2,
                style = NovelStyle.RUBY,
                value = "かんじ",
                payload = InlinePayload.Ruby("かんじ"),
            ),
            block.spans.single(),
        )
    }

    @Test
    fun `preformatted text keeps its whitespace`() {
        val block = NovelChapterParser.parse("<pre>a  b\n  c</pre>").blocks.single() as NovelTextBlock

        assertEquals("a  b\n  c", block.text)
        assertEquals(NovelTextKind.PREFORMATTED, block.kind)
    }

    @Test
    fun `tables keep their cells, with offsets into the chapter text`() {
        val content =
            NovelChapterParser.parse(
                "<p>Intro</p><table><caption>Stats</caption><thead><tr><th>Name</th><th>Age</th></tr></thead>" +
                    "<tbody><tr><td>Ana <b>B</b></td><td align=\"right\">3</td></tr>" +
                    "<tr><td></td><td></td></tr></tbody></table><p>End</p>",
            )

        assertEquals(
            listOf("Intro", "Stats", "NovelTableBlock", "End"),
            content.blocks.map { block ->
                (block as? NovelTextBlock)?.text
                    ?: block.javaClass.simpleName
            },
        )
        val table = content.blocks[2] as NovelTableBlock

        // The empty row is left out
        assertEquals(listOf("Name\tAge", "Ana B\t3").joinToString("\n"), table.text)
        assertEquals(table.text, content.text.substring(startIndex = table.start, endIndex = table.end))
        assertEquals(2, table.columnCount)
        val (name, age) = table.rows[0]

        assertTrue(name.isHeader && age.isHeader)
        assertEquals(NovelSpan(start = 0, end = 4, style = NovelStyle.BOLD), name.block.spans.single())
        val ana = table.rows[1][0].block
        val three = table.rows[1][1].block

        assertEquals(9, ana.start)
        assertEquals("Ana B", table.text.substring(startIndex = ana.start, endIndex = ana.start + ana.length))
        assertEquals(NovelSpan(start = 4, end = 5, style = NovelStyle.BOLD), ana.spans.single())
        assertEquals(NovelAlign.END, three.align)
        assertEquals("3", table.text.substring(startIndex = three.start, endIndex = three.end))
    }

    @Test
    fun `one column and nested tables are read as lines`() {
        assertEquals(listOf("Only", "cell"), texts("<table><tr><td>Only</td></tr><tr><td>cell</td></tr></table>"))
        val html = "<table><tr><td><table><tr><td>a</td><td>b</td></tr></table></td><td>c</td></tr></table>"
        val outer = NovelChapterParser.parse(html).blocks.single() as NovelTableBlock

        assertEquals("a │ b\tc", outer.text)
    }

    @Test
    fun `block styles from CSS reach all their text`() {
        val content =
            NovelChapterParser.parse(
                """<div style="font-weight:bold;"><p>One <i>two</i></p></div>""" +
                    """<p style="font-size:0.8em;font-family:monospace;" data-novel-font="file:///f.ttf">Small</p>""" +
                    """<p><span style="vertical-align:super">2</span></p>""",
                localResources = setOf("file:///f.ttf"),
            )
        val (first, second, third) = content.blocks.map { it as NovelTextBlock }

        assertTrue(first.spans.any { it.style == NovelStyle.BOLD && it.start == 0 && it.end == 7 })
        assertTrue(first.spans.any { it.style == NovelStyle.ITALIC && it.start == 4 && it.end == 7 })
        assertEquals(
            setOf(NovelStyle.SIZE to "0.8", NovelStyle.MONOSPACE to null, NovelStyle.FONT to null),
            second.spans.map { it.style to it.value }.toSet(),
        )
        assertEquals(NovelStyle.SUPERSCRIPT, third.spans.single().style)
        // A style on an inline element applies once
        val inlineHtml = "<p><span style=\"font-size:1.5em\">x</span></p>"
        val inline = NovelChapterParser.parse(inlineHtml).blocks.single() as NovelTextBlock

        assertEquals(1, inline.spans.size)
    }

    @Test
    fun `inherited styles survive breaks and an explicit reset`() {
        val content =
            NovelChapterParser.parse(
                "<div dir='rtl' lang='ar'><b>أ<br><br><em>ب</em><br><br>" +
                    "<span style='font-weight: normal !important; font-weight: bold'>ج</span></b></div>",
            )
        val (one, two, three) = content.blocks.filterIsInstance<NovelTextBlock>()

        assertEquals(listOf(NovelStyle.BOLD), one.spans.map { it.style })
        assertEquals(setOf(NovelStyle.BOLD, NovelStyle.ITALIC), two.spans.map { it.style }.toSet())
        assertTrue(three.spans.none { it.style == NovelStyle.BOLD })
        assertEquals(TextDirection.RTL, two.style.flow.direction)
        assertEquals("ar", three.style.flow.language)
    }

    @Test
    fun `anchors links significant whitespace and table spans stay typed`() {
        val html =
            "<div class='advert-new'><p id='intro'>A <a href='#end'>note</a></p></div>" +
                "<pre id='end'>  x\u00a0\n  </pre>" +
                "<table><tr><th rowspan='2'>N</th><th>M</th></tr><tr><td colspan='2'>O</td><td>P</td></tr></table>"
        val content = NovelChapterParser.parse(html.replace(oldValue = "x\u00a0\n  ", newValue = "x&nbsp;\n  "))
        val first = content.blocks[0] as NovelTextBlock

        assertEquals(InlinePayload.Link(LinkTarget.Anchor("end")), first.runs.single().payload)
        assertEquals(0, content.anchors["intro"])
        val code = content.blocks[1] as NovelTextBlock

        assertEquals("  x\u00a0\n  ", code.text)
        assertEquals(code.start, content.anchors["end"])
        val table = content.blocks[2] as NovelTableBlock

        assertEquals(2, table.rows[0][0].rowSpan)
        assertEquals(1, table.rows[1][0].column)
        assertEquals(2, table.rows[1][0].columnSpan)
    }

    @Test
    fun `links to other documents of the book keep their href, other schemes are dropped`() {
        fun linkOf(
            html: String,
            baseUrl: String? = null,
        ) = (NovelChapterParser.parse(html = html, baseUrl = baseUrl).blocks.single() as NovelTextBlock)
            .runs
            .firstNotNullOfOrNull { run -> run.payload }

        assertEquals(
            InlinePayload.Link(LinkTarget.Relative("../Text/s2.xhtml#n1")),
            linkOf("<p><a href='../Text/s2.xhtml#n1'>the second part</a></p>"),
        )
        assertEquals(
            InlinePayload.Link(LinkTarget.External("https://example.org/novel/c2")),
            linkOf(html = "<p><a href='c2'>the second part</a></p>", baseUrl = "https://example.org/novel/c1"),
        )
        assertEquals(null, linkOf("<p><a href='mailto:a@b.c'>mail</a></p>"))
    }

    @Test
    fun `vertical writing is detected from the CSS`() {
        assertTrue(NovelChapterParser.parse("<div style=\"writing-mode:vertical-rl;\"><p>縦書き</p></div>").isVertical)
        assertTrue(!NovelChapterParser.parse("<p>横書き</p>").isVertical)
    }

    @Test
    fun `offsets map back to blocks`() {
        val content = NovelChapterParser.parse("<p>abc</p><p>de</p><p>f</p>")

        assertEquals("abc\nde\nf", content.text)
        assertEquals(0, content.blockIndexAt(0))
        assertEquals(0, content.blockIndexAt(3))
        assertEquals(1, content.blockIndexAt(4))
        assertEquals(2, content.blockIndexAt(7))
        assertEquals(2, content.blockIndexAt(100))
        content.blocks.forEach { block ->
            if (block is NovelTextBlock) {
                assertEquals(
                    block.text,
                    content.text.substring(startIndex = block.start, endIndex = block.end),
                )
            }
        }
    }

    @Test
    fun `a 30 thousand character chapter parses quickly`() {
        val html = (1..300).joinToString("") { "<p>Paragraph $it with <i>some</i> text, ${"word ".repeat(18)}</p>" }

        NovelChapterParser.parse(html)
        val start = System.nanoTime()
        val content = NovelChapterParser.parse(html)
        val millis = (System.nanoTime() - start) / 1_000_000

        assertTrue(content.length > 30_000)
        assertTrue(millis < 150, "took $millis ms")
    }
}
