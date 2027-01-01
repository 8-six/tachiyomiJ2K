package eu.kanade.tachiyomi.feature.reader.novel.state

import eu.kanade.tachiyomi.core.novel.document.LinkTarget
import eu.kanade.tachiyomi.core.novel.document.NovelChapterDocument
import eu.kanade.tachiyomi.core.novel.document.ResourceKey
import eu.kanade.tachiyomi.core.novel.text.NovelChapterParser
import eu.kanade.tachiyomi.core.novel.text.NovelImageBlock
import eu.kanade.tachiyomi.core.novel.text.NovelStyle
import eu.kanade.tachiyomi.feature.reader.novel.components.tapEvent
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class NovelRichContentTest {
    private val html =
        "<p>Read <a href='#n'>note</a> and <a href='https://example.org/x'>site</a>.</p>" +
            "<p><img src='https://example.org/i.png' alt='Map'></p>" +
            "<table><tr><th>Name</th><td><b>Bold</b></td></tr></table>" +
            "<p><ruby>漢<rt>かん</rt></ruby>字</p>" +
            "<p id='n' role='doc-footnote'>The note</p>"
    private val sources = mutableMapOf<ResourceKey, String>()
    private val document: NovelChapterDocument =
        NovelChapterParser.parse(
            html = html,
            baseUrl = "https://example.org/c/1",
            registerResource = { key, uri -> sources[key] = uri },
        )
    private val chapter =
        NovelChapterText(path = "/c1", title = "One", text = document.text, document = document, imageSources = sources)
    private val state = NovelReaderUiState(isLoading = false, chapters = listOf(chapter), currentChapterPath = "/c1")

    private fun spanText(style: NovelStyle): List<String> =
        document
            .chapterSpans()
            .filter { span -> span.style == style }
            .map { span -> document.text.substring(startIndex = span.start, endIndex = span.end) }

    @Test
    fun `spans of paragraphs and table cells point into the chapter text`() {
        assertEquals(listOf("note", "site"), spanText(NovelStyle.LINK))
        assertEquals(listOf("Name", "Bold"), spanText(NovelStyle.BOLD))
        assertEquals(listOf("漢"), spanText(NovelStyle.RUBY))
        assertEquals("かん", document.chapterSpans().single { span -> span.style == NovelStyle.RUBY }.value)
    }

    @Test
    fun `an image stands for its object character and a tap beside it finds it`() {
        val offset = document.text.indexOf(NovelImageBlock.OBJECT)
        val image = document.imagesByOffset().getValue(offset)

        assertEquals("Map", image.alt)
        assertEquals("https://example.org/i.png", sources[image.resource])
        assertEquals(image, document.imageAt(offset + 1))
        assertNull(document.imageAt(0))
    }

    @Test
    fun `a rule is the object character between its paragraphs`() {
        val parsed = NovelChapterParser.parse(html = "<p>One</p><hr><p>Two</p>", baseUrl = "https://example.org/c/2")

        assertEquals(listOf(parsed.text.indexOf(NovelImageBlock.OBJECT)), parsed.ruleOffsets())
        assertEquals(emptyMap<Int, NovelImageBlock>(), parsed.imagesByOffset())
    }

    @Test
    fun `taps follow links and open images, and plain text toggles the menu`() {
        val text = document.text

        assertEquals(
            NovelReaderToolEvent.LinkTapped(chapterPath = "/c1", target = LinkTarget.Anchor("n")),
            tapEvent(state = state, chapter = chapter, offset = text.indexOf("note")),
        )
        assertEquals(
            NovelReaderToolEvent.ImageTapped(source = "https://example.org/i.png", description = "Map"),
            tapEvent(state = state, chapter = chapter, offset = text.indexOf(NovelImageBlock.OBJECT)),
        )
        assertEquals(NovelReaderEvent.MenuToggled, tapEvent(state = state, chapter = chapter, offset = 0))
    }

    @Test
    fun `a document for other text is ignored`() {
        val stale = chapter.copy(text = "Other text entirely, long enough")

        assertEquals(NovelReaderEvent.MenuToggled, tapEvent(state = state, chapter = stale, offset = 5))
    }

    @Test
    fun `a note link shows its footnote and dismissing closes it`() {
        val opened = state.reduce(NovelReaderToolEvent.LinkTapped(chapterPath = "/c1", target = LinkTarget.Anchor("n")))

        assertEquals(NovelPopup.Footnote("The note"), opened.tools.popup)
        assertNull(opened.reduce(NovelReaderToolEvent.PopupDismissed).tools.popup)
    }

    @Test
    fun `an external link asks first`() {
        val target = LinkTarget.External("https://example.org/x")

        assertEquals(
            NovelPopup.ExternalLink("https://example.org/x"),
            state.reduce(NovelReaderToolEvent.LinkTapped(chapterPath = "/c1", target = target)).tools.popup,
        )
    }

    @Test
    fun `an anchor jumps in the loaded chapter that holds it, and an unknown one does nothing`() {
        val other = NovelChapterParser.parse(html = "<p>Intro</p><h2 id='end'>End</h2>")
        val second = NovelChapterText(path = "/c2", title = "Two", text = other.text, document = other)
        val window = state.copy(chapters = listOf(chapter, second))

        val jumped =
            window.reduce(NovelReaderToolEvent.LinkTapped(chapterPath = "/c1", target = LinkTarget.Anchor("end")))

        assertEquals("/c2", jumped.jump?.chapterPath)
        assertEquals(other.anchors.getValue("end").toLong(), jumped.jump?.offset)
        assertEquals(
            window,
            window.reduce(NovelReaderToolEvent.LinkTapped(chapterPath = "/c1", target = LinkTarget.Anchor("missing"))),
        )
    }

    @Test
    fun `a link to another chapter jumps there when it is loaded and leaves an unloaded one to the view model`() {
        val other = NovelChapterParser.parse(html = "<p>Intro</p><h2 id='end'>End</h2>")
        val second = NovelChapterText(path = "/c2", title = "Two", text = other.text, document = other)
        val window = state.copy(chapters = listOf(chapter, second))
        val toSecond = LinkTarget.Relative("c2#end")

        val jumped = window.reduce(NovelReaderToolEvent.LinkTapped(chapterPath = "/c1", target = toSecond))

        assertEquals("/c2", jumped.jump?.chapterPath)
        assertEquals(other.anchors.getValue("end").toLong(), jumped.jump?.offset)

        val contents =
            state.reduce(NovelReaderToolEvent.ContentsLoaded(listOf(NovelTocEntry(chapterPath = "/c2", title = "Two"))))

        assertEquals(contents, contents.reduce(NovelReaderToolEvent.LinkTapped(chapterPath = "/c1", target = toSecond)))
        assertEquals(
            NovelLinkDestination(chapterPath = "/c2", anchor = "end"),
            contents.linkDestination(chapterPath = "/c1", target = toSecond),
        )
    }

    @Test
    fun `a web link to a chapter of the book opens it instead of the browser`() {
        val other = NovelChapterParser.parse(html = "<p>Two</p>")
        val window =
            state
                .copy(
                    chapters =
                        listOf(
                            chapter,
                            NovelChapterText(path = "/c2", title = "Two", text = other.text, document = other),
                        ),
                )
        val target = LinkTarget.External("https://example.org/c2")

        val opened = window.reduce(NovelReaderToolEvent.LinkTapped(chapterPath = "/c1", target = target))

        assertNull(opened.tools.popup)
        assertEquals("/c2", opened.jump?.chapterPath)
        assertEquals(0L, opened.jump?.offset)
    }

    @Test
    fun `an image tap opens it full screen`() {
        val opened = state.reduce(NovelReaderToolEvent.ImageTapped(source = "s", description = null))

        assertEquals(NovelPopup.Image(source = "s", description = null), opened.tools.popup)
    }
}
