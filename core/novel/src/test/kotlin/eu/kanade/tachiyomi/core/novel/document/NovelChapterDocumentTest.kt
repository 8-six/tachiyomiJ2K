package eu.kanade.tachiyomi.core.novel.document

import eu.kanade.tachiyomi.core.novel.text.NovelChapterParser
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class NovelChapterDocumentTest {
    private val key = ChapterKey(sourceId = 19, novelPath = "book", chapterPath = "chapter")

    @Test
    fun `chapter ranges use UTF-16 and preserve separators`() {
        val document = NovelChapterParser.parse("<p>🌙 A</p><hr><p id='scene'>B</p>", key = key)

        assertEquals("🌙 A\n￼\nB", document.text)
        assertEquals(
            listOf(
                TextRange(start = 0, endExclusive = 4),
                TextRange(start = 5, endExclusive = 6),
                TextRange(start = 7, endExclusive = 8),
            ),
            document.blocks.map { it.range },
        )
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
        assertEquals(
            TextRange(start = normalized, endExclusive = normalized + 4),
            document.highlightRange(start = offset, end = offset + 4, quote = "keep"),
        )
        assertEquals(
            TextRange(start = 0, endExclusive = 11),
            document.highlightRange(start = 0, end = 10, quote = "Start here"),
        )
        assertNull(
            NovelChapterParser
                .parse("<p>A repeated phrase.</p><p>A repeated phrase.</p>")
                .highlightRange(start = 3, end = 9, quote = "phrase"),
        )
    }
}
