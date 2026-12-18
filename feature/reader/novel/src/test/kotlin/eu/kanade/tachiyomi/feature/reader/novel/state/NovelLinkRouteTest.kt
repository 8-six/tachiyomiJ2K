package eu.kanade.tachiyomi.feature.reader.novel.state

import eu.kanade.tachiyomi.core.novel.document.LinkTarget
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class NovelLinkRouteTest {
    private val book = "/Books/My #1 Novel/book.epub"
    private val sections = listOf("OEBPS/Text/s1.xhtml", "OEBPS/Text/s2.xhtml", "OEBPS/Notes/n.xhtml")
    private val chapters = sections.map { section -> "$book#$section" }

    private fun destination(
        from: String,
        target: LinkTarget,
        paths: List<String> = chapters,
    ) = linkDestination(fromChapterPath = from, target = target, chapterPaths = paths)

    @Test
    fun `a relative link resolves inside the epub section folder, keeping its anchor`() {
        assertEquals(
            NovelLinkDestination(chapterPath = chapters[1], anchor = "n1"),
            destination(from = chapters[0], target = LinkTarget.Relative("s2.xhtml#n1")),
        )
        assertEquals(
            NovelLinkDestination(chapterPath = chapters[2], anchor = null),
            destination(from = chapters[0], target = LinkTarget.Relative("./../Notes/n.xhtml")),
        )
        assertEquals(
            NovelLinkDestination(chapterPath = chapters[1], anchor = null),
            destination(from = chapters[2], target = LinkTarget.Relative("/OEBPS/Text/s%32.xhtml?x=1")),
        )
    }

    @Test
    fun `links that climb out of the book or name no chapter lead nowhere`() {
        assertNull(destination(from = chapters[0], target = LinkTarget.Relative("../../../escape.xhtml")))
        assertNull(destination(from = chapters[0], target = LinkTarget.Relative("s9.xhtml")))
        assertNull(destination(from = chapters[0], target = LinkTarget.Relative("%zz.xhtml")))
        assertNull(destination(from = chapters[0], target = LinkTarget.Anchor("n1")))
    }

    @Test
    fun `a relative link of a site chapter resolves against its path`() {
        val paths = listOf("/novel/c1", "/novel/c2")

        assertEquals(
            NovelLinkDestination(chapterPath = "/novel/c2", anchor = "top"),
            destination(from = "/novel/c1", target = LinkTarget.Relative("c2#top"), paths = paths),
        )
    }

    @Test
    fun `a web link opens the chapter at that address or that site path`() {
        val paths = listOf("/novel/c1", "/novel/c2?page=2", "https://example.org/n/c3")

        assertEquals(
            NovelLinkDestination(chapterPath = "/novel/c2?page=2", anchor = null),
            destination(
                from = "/novel/c1",
                target = LinkTarget.External("https://example.org/novel/c2?page=2"),
                paths = paths,
            ),
        )
        assertEquals(
            NovelLinkDestination(chapterPath = "https://example.org/n/c3", anchor = "end"),
            destination(
                from = "/novel/c1",
                target = LinkTarget.External("https://example.org/n/c3/#end"),
                paths = paths,
            ),
        )
        assertNull(destination(from = "/novel/c1", target = LinkTarget.External("https://other.org/x"), paths = paths))
        assertNull(destination(from = "/novel/c1", target = LinkTarget.External("not a uri"), paths = paths))
    }
}
