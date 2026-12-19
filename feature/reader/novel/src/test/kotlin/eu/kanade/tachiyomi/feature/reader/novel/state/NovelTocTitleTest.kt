package eu.kanade.tachiyomi.feature.reader.novel.state

import eu.kanade.tachiyomi.core.novel.text.NovelChapterParser
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test

class NovelTocTitleTest {
    private fun entry(
        title: String,
        heading: String? = null,
        path: String = "book.epub#OEBPS/Text/ch01.xhtml",
    ) = NovelTocEntry(chapterPath = path, title = title, heading = heading)

    private fun chapter(
        path: String,
        html: String,
    ): NovelChapterText {
        val document = NovelChapterParser.parse(html = html, baseUrl = "https://example.org$path")

        return NovelChapterText(path = path, title = path, text = document.text, document = document)
    }

    @Test
    fun `a file name, a path or a link gives way to the heading`() {
        assertEquals(
            NovelTocTitle(title = "The Gate"),
            NovelTocTitle.resolve(entry(title = "ch01.xhtml", heading = "The Gate")),
        )
        assertEquals(
            NovelTocTitle(title = "The Gate"),
            NovelTocTitle.resolve(entry(title = "OEBPS/Text/ch01.xhtml", heading = "The Gate")),
        )
        assertEquals(
            NovelTocTitle(title = "The Gate"),
            NovelTocTitle.resolve(entry(title = "/novel/12/chapter-3", heading = "The Gate")),
        )
        assertEquals(NovelTocTitle(title = "The Gate"), NovelTocTitle.resolve(entry(title = " ", heading = "The Gate")))
    }

    @Test
    fun `a path with no heading read yet is numbered by the contents`() {
        assertEquals(NovelTocTitle(title = null), NovelTocTitle.resolve(entry(title = "ch01.xhtml")))
        assertEquals(
            NovelTocTitle(title = null),
            NovelTocTitle.resolve(entry(title = "book.epub#OEBPS/Text/ch01.xhtml")),
        )
    }

    @Test
    fun `a name that only counts keeps its number under the heading`() {
        assertEquals(
            NovelTocTitle(title = "The Storm", supporting = "Section 3"),
            NovelTocTitle.resolve(entry(title = "Section 3", heading = "The Storm")),
        )
        assertEquals(
            NovelTocTitle(title = "The Storm", supporting = "12"),
            NovelTocTitle.resolve(entry(title = "12", heading = "The Storm")),
        )
        assertEquals(
            NovelTocTitle(title = "The Storm", supporting = "Capítulo 4:"),
            NovelTocTitle.resolve(entry(title = "Capítulo 4:", heading = "The Storm")),
        )
    }

    @Test
    fun `real names stay, and a heading that repeats the name replaces it`() {
        assertEquals(
            NovelTocTitle(title = "Vol. 1/Chapter 2"),
            NovelTocTitle.resolve(entry(title = "Vol. 1/Chapter 2")),
        )
        assertEquals(
            NovelTocTitle(title = "The Long Road"),
            NovelTocTitle.resolve(entry(title = "The Long Road", heading = "Prologue")),
        )
        assertEquals(
            NovelTocTitle(title = "Chapter 3: The Storm"),
            NovelTocTitle.resolve(entry(title = "Chapter 3", heading = "Chapter 3: The Storm")),
        )
        assertEquals(NovelTocTitle(title = "Section 3"), NovelTocTitle.resolve(entry(title = "Section 3")))
    }

    @Test
    fun `the heading that opens a chapter is its title, prose or plain text gives none`() {
        assertEquals("The Gate", chapter(path = "/c1", html = "<h1>The\n  Gate</h1><p>Text.</p>").leadingHeading())
        assertEquals("Part One", chapter(path = "/c2", html = "<p> </p><h2>Part One</h2><p>Text.</p>").leadingHeading())
        assertNull(chapter(path = "/c3", html = "<p>One.</p><p>Two.</p><p>Three.</p><h2>Late</h2>").leadingHeading())
        assertNull(chapter(path = "/c4", html = "<h1>${"Long ".repeat(40)}</h1>").leadingHeading())
        assertNull(NovelChapterText(path = "/c5", title = "Five", text = "Plain").leadingHeading())
    }

    @Test
    fun `loading a chapter puts its heading on its contents entry, which keeps it after the window moves`() {
        val first = chapter(path = "/c1", html = "<h1>The Gate</h1><p>Text.</p>")
        val second = chapter(path = "/c2", html = "<p>No heading here.</p>")
        val contents = listOf(entry(title = "Section 1", path = "/c1"), entry(title = "Section 2", path = "/c2"))
        val opened =
            NovelReaderUiState()
                .reduce(NovelReaderToolEvent.ContentsLoaded(contents))
                .reduce(loaded(first))

        assertEquals("The Gate", opened.tools.contents[0].heading)
        assertNull(opened.tools.contents[1].heading)

        val moved = opened.reduce(loaded(second))

        assertEquals("The Gate", moved.tools.contents[0].heading)
        assertSame(moved.tools.contents, moved.reduce(NovelReaderEvent.MenuToggled).tools.contents)
    }

    private fun loaded(chapter: NovelChapterText) =
        NovelReaderEvent.ChapterLoaded(
            title = "Book",
            chapter = chapter,
            initialOffset = 0L,
            hasPreviousChapter = false,
            hasNextChapter = false,
        )
}
