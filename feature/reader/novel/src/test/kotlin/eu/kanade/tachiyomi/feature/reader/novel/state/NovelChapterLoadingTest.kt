package eu.kanade.tachiyomi.feature.reader.novel.state

import eu.kanade.tachiyomi.core.data.HighlightRecord
import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.novel.text.NovelImageBlock
import eu.kanade.tachiyomi.feature.reader.shared.NovelChapterContent
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class NovelChapterLoadingTest {
    private val key = WorkKey(sourceId = 7L, path = "/novel")
    private val html =
        """<h1>Title</h1><p>One <b>two</b>   three.</p><img src="/art.png" alt="Art"><p>Four, five.</p>"""

    // What the app's loaders flatten the same HTML to.
    private val flat = listOf("Title", "One two three.", "Four, five.").joinToString(separator = "\n\n")

    @Test
    fun `html is parsed into a document whose text the reader shows`() {
        val shown = chapter().toNovelText(content = content(), key = key)

        assertNotNull(shown.document)
        assertEquals(shown.document?.text, shown.text)
        assertTrue("two" in shown.text)
    }

    @Test
    fun `relative images resolve against the chapter url`() {
        val shown = chapter().toNovelText(content = content(), key = key)
        val image =
            shown.document!!
                .blocks
                .filterIsInstance<NovelImageBlock>()
                .single()

        assertEquals("https://example.org/art.png", shown.imageSources[image.resource])
    }

    @Test
    fun `images of a downloaded or epub chapter load from their local copy`() {
        val content =
            NovelChapterContent(
                text = "Text",
                html = """<p>Text</p><img src="../Images/a.png"><img src="https://example.org/b.png">""",
                localImages = mapOf("../Images/a.png" to "file:///cache/a.png"),
            )
        val shown = chapter().toNovelText(content = content, key = key)
        val sources =
            shown.document!!
                .blocks
                .filterIsInstance<NovelImageBlock>()
                .map { image -> shown.imageSources[image.resource] }

        assertEquals(listOf("file:///cache/a.png", "https://example.org/b.png"), sources)
    }

    @Test
    fun `a chapter without html, or whose html has no text, keeps the plain text`() {
        val plain = chapter().toNovelText(content = NovelChapterContent(text = flat), key = key)
        val empty =
            chapter().toNovelText(content = NovelChapterContent(text = flat, html = "<script>x()</script>"), key = key)

        assertNull(plain.document)
        assertEquals(flat, plain.text)
        assertNull(empty.document)
        assertEquals(flat, empty.text)
    }

    @Test
    fun `progress is stored as a flat text offset and shown back at the same place`() {
        val shown = chapter().toNovelText(content = content(), key = key)
        val four = shown.text.indexOf("Four").toLong()

        assertEquals(flat.indexOf("Four").toLong(), shown.storedOffset(four))
        assertEquals(four, shown.shownOffset(shown.storedOffset(four)))
        assertEquals(flat.length.toLong(), shown.storedOffset(shown.text.length.toLong()))
        assertEquals(0L, shown.storedOffset(0L))
    }

    @Test
    fun `a plain chapter keeps its offsets`() {
        val plain = chapter().toNovelText(content = NovelChapterContent(text = flat), key = key)

        assertEquals(12L, plain.storedOffset(12L))
        assertEquals(12L, plain.shownOffset(12L))
    }

    @Test
    fun `a highlight saved on the flat text moves onto its passage`() {
        val shown = chapter().toNovelText(content = content(), key = key)
        val start = flat.indexOf("Four")
        val record = highlight(start = start, end = start + "Four".length, text = "Four")
        val moved = record.shownIn(shown.document)

        assertEquals("Four", shown.text.substring(startIndex = moved.start, endIndex = moved.end))
    }

    @Test
    fun `a highlight whose passage is gone keeps its offsets and is not lost`() {
        val shown = chapter().toNovelText(content = content(), key = key)
        val record = highlight(start = 0, end = 5, text = "Nowhere in this chapter")
        val kept = record.shownIn(shown.document)

        assertEquals(record.copy(start = kept.start, end = kept.end), kept)
        assertEquals(0, kept.start)
        assertEquals(record, record.shownIn(document = null))
    }

    private fun content() = NovelChapterContent(text = flat, html = html, baseUrl = "https://example.org/chapter/1")

    private fun highlight(
        start: Int,
        end: Int,
        text: String,
    ) = HighlightRecord(workKey = key, chapterPath = "/chapter/1", start = start, end = end, text = text)

    private fun chapter() =
        Chapter(
            path = "/chapter/1",
            title = "Chapter 1",
            sourceOrder = 0L,
            position = ReadingPosition.Text(0L),
            isRead = false,
            isBookmarked = false,
        )
}
