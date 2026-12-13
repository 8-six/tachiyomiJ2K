package eu.kanade.tachiyomi.novel.text

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// 8SIX: novel support, phase 4
class NovelChapterParserTest {
    private fun texts(html: String) = NovelChapterParser.parse(html).blocks.map { (it as? NovelTextBlock)?.text ?: it.javaClass.simpleName }

    @Test
    fun `paragraphs with collapsed whitespace`() {
        val content = NovelChapterParser.parse("<p>  One\n   two  three </p>\n<p></p><p>&nbsp;</p><div>Four</div>")
        assertEquals(listOf("One two three", "Four"), content.blocks.map { (it as NovelTextBlock).text })
        assertEquals("One two three\nFour", content.text)
        assertEquals(14, content.blocks[1].start)
    }

    @Test
    fun `double line breaks split paragraphs, single ones stay`() {
        assertEquals(listOf("a\nb", "c"), texts("a<br>b<br><br>c"))
        assertEquals(listOf("x", "y"), texts("<div>x<br/> <br/>y<br></div>"))
    }

    @Test
    fun `plain text is split by lines`() {
        assertEquals(listOf("First line.", "Second line."), texts("First line.\n\n  Second line.  \n"))
    }

    @Test
    fun `inline styles become spans relative to the block`() {
        val block =
            NovelChapterParser
                .parse(
                    "<p>Hi <b>bold <i>both</i></b> <span style=\"font-style: italic\">it</span></p>",
                ).blocks
                .single()
        block as NovelTextBlock
        assertEquals("Hi bold both it", block.text)
        assertTrue(NovelSpan(8, 12, NovelStyle.ITALIC) in block.spans)
        assertTrue(NovelSpan(3, 12, NovelStyle.BOLD) in block.spans)
        assertTrue(NovelSpan(13, 15, NovelStyle.ITALIC) in block.spans)
    }

    @Test
    fun `scripts, hidden elements, ads and site navigation are dropped`() {
        val html =
            """
            <script>var a = 1;</script><style>p{}</style>
            <div class="ads-box">Buy now</div><div id="adsbygoogle">x</div>
            <p style="display: none">hidden</p>
            <p><a href="/c/1">Previous Chapter</a> | <a href="/c/3">Next Chapter</a></p>
            <p>Story <a href="https://x.org/n1">note</a></p>
            <div class="headline">Kept</div>
            """.trimIndent()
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
        assertEquals(listOf("1. a", "2. b"), blocks.subList(2, 4).map { (it as NovelTextBlock).text })
        assertTrue(blocks[4] is NovelRuleBlock)
        assertEquals(NovelAlign.CENTER, (blocks[5] as NovelTextBlock).align)
        assertEquals(NovelAlign.CENTER, (blocks[6] as NovelTextBlock).align)
    }

    @Test
    fun `images resolve against the chapter url and take one character`() {
        val content =
            NovelChapterParser.parse(
                "<p>Before</p><p><img data-src=\"/i/1.jpg\" src=\"data:image/gif;base64,R0\" alt=\"Map\"></p><img src=\"t.gif\" width=\"1\"><p>After</p>",
                "https://site.org/novel/c1",
            )
        val image = content.blocks[1] as NovelImageBlock
        assertEquals("https://site.org/i/1.jpg", image.url)
        assertEquals("Map", image.alt)
        assertEquals(3, content.blocks.size)
        assertEquals("Before\n￼\nAfter", content.text)
    }

    @Test
    fun `ruby keeps the base text and the annotation`() {
        val block =
            NovelChapterParser
                .parse(
                    "<p><ruby>漢<rp>(</rp><rt>かん</rt><rp>)</rp>字<rt>じ</rt></ruby>です</p>",
                ).blocks
                .single() as NovelTextBlock
        assertEquals("漢字です", block.text)
        assertEquals(NovelSpan(0, 2, NovelStyle.RUBY, "かんじ"), block.spans.single())
    }

    @Test
    fun `preformatted text keeps its whitespace`() {
        val block = NovelChapterParser.parse("<pre>a  b\n  c</pre>").blocks.single() as NovelTextBlock
        assertEquals("a  b\n  c", block.text)
        assertEquals(NovelTextKind.PREFORMATTED, block.kind)
    }

    @Test
    fun `table rows are read as lines`() {
        assertEquals(
            listOf("Name │ Age", "Ana │ 3"),
            texts("<table><tr><th>Name</th><th>Age</th></tr><tr><td>Ana</td><td>3</td></tr></table>"),
        )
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
            if (block is NovelTextBlock) assertEquals(block.text, content.text.substring(block.start, block.end))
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
        assertTrue("took $millis ms", millis < 150)
    }
}
