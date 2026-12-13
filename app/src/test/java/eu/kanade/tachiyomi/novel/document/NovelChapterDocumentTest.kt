package eu.kanade.tachiyomi.novel.document

import eu.kanade.tachiyomi.novel.text.NovelChapterParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NovelChapterDocumentTest {
    private val key = ChapterKey(19, "book", "chapter")

    @Test
    fun `chapter ranges use UTF-16 and preserve separators`() {
        val document = NovelChapterParser.parse("<p>🌙 A</p><hr><p id='scene'>B</p>", key = key)
        assertEquals("🌙 A\n￼\nB", document.text)
        assertEquals(listOf(TextRange(0, 4), TextRange(5, 6), TextRange(7, 8)), document.blocks.map { it.range })
        assertEquals(7, document.anchors["scene"])
        assertEquals(0, document.location(1).offset)
        assertEquals(1, document.blockIndexAt(6))
        assertEquals(0, document.resolve(NovelLocation(key.copy(chapterPath = "elsewhere"), 3)))
    }

    @Test
    fun `context restores a position after chapter revision changes`() {
        val html = "<p>The second opening. A distinctive line follows. The end of this chapter.</p>"
        val old = NovelChapterParser.parse(html, key = key)
        val new = NovelChapterParser.parse("<p>A new section.</p>$html", key = key)
        val location = old.location(old.text.indexOf("distinctive"))
        assertNotEquals(old.revision, new.revision)
        assertEquals(new.text.indexOf("distinctive"), new.resolve(location))
        assertEquals(location.offset, old.resolve(location))
    }

    @Test
    fun `legacy offsets and saved excerpts survive whitespace normalization`() {
        val document = NovelChapterParser.parse("<p>Start&nbsp;&nbsp;here and keep reading.</p>", key = key)
        val old = "Start here and keep reading."
        val offset = old.indexOf("keep")
        val normalized = document.text.indexOf("keep")
        assertEquals(normalized, document.resolve(NovelLocation(key, offset)))
        assertEquals(offset, document.offsets.toLegacy(normalized))
        assertEquals(TextRange(normalized, normalized + 4), document.highlightRange(offset, offset + 4, "keep"))
        assertEquals(TextRange(0, 11), document.highlightRange(0, 10, "Start here"))
        assertNull(
            NovelChapterParser
                .parse("<p>A repeated phrase.</p><p>A repeated phrase.</p>")
                .highlightRange(3, 9, "phrase"),
        )
    }
}
