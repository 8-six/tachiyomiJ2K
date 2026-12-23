package eu.kanade.tachiyomi.domain.library

import eu.kanade.tachiyomi.core.domain.MediaKind
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class LibraryFilterExtendedTest {
    private val actionPt =
        entry(
            key = workKey("/action-pt", sourceId = 7L),
            title = "Action PT",
            details =
                LibraryDetails(
                    content = LibraryContent(tags = listOf(" Action ", "Comédia")),
                    source = LibrarySource(name = "Alpha", languageTag = "pt-BR"),
                ),
        )
    private val actionEn =
        entry(
            key = workKey("/action-en", sourceId = 8L),
            title = "Action EN",
            details =
                LibraryDetails(
                    content = LibraryContent(tags = listOf("Action")),
                    source = LibrarySource(name = "Beta", languageTag = "en"),
                ),
        )
    private val noMetadata = entry(workKey("/plain", sourceId = 7L), "Plain")
    private val entries = listOf(actionPt, actionEn, noMetadata)

    @Test
    fun `tag filter requires every selected tag case-insensitively`() {
        assertEquals(
            listOf(actionPt, actionEn),
            LibraryFilter(tags = listOf("action")).filtered(entries),
        )
        assertEquals(
            listOf(actionPt),
            LibraryFilter(tags = listOf("ACTION", "comédia")).filtered(entries),
        )
        assertEquals(entries, LibraryFilter(tags = listOf(" ")).filtered(entries))
    }

    @Test
    fun `source filter matches the library source id`() {
        assertEquals(
            listOf(actionEn),
            LibraryFilter(sourceId = 8L).filtered(entries),
        )
    }

    @Test
    fun `language filter matches language tags ignoring case and blanks`() {
        assertEquals(
            listOf(actionPt),
            LibraryFilter(languageTag = "pt-br").filtered(entries),
        )
        assertEquals(
            listOf(actionEn),
            LibraryFilter(languageTag = "EN").filtered(entries),
        )
        assertEquals(entries, LibraryFilter(languageTag = " ").filtered(entries))
    }

    @Test
    fun `combined tag source and language filters narrow the library`() {
        val filter =
            LibraryFilter(
                mediaKind = MediaKind.MANGA,
                tags = listOf("action"),
                sourceId = 7L,
                languageTag = "pt-BR",
                unread = UnreadFilter.INCLUDE,
            )
        val unread = actionPt.copy(chapters = LibraryChapters.from(listOf(chapter("a"))))
        val read = actionPt.copy(chapters = LibraryChapters.from(listOf(chapter("a", isRead = true))))

        assertEquals(listOf(unread), filter.filtered(listOf(unread, read, actionEn)))
    }

    @Test
    fun `isActive reflects tag source and language filters`() {
        assertFalse(LibraryFilter(tags = listOf(" ")).isActive)
        assertFalse(LibraryFilter(languageTag = " ").isActive)
        assertTrue(LibraryFilter(tags = listOf("Action")).isActive)
        assertTrue(LibraryFilter(sourceId = 0L).isActive)
        assertTrue(LibraryFilter(languageTag = "en").isActive)
    }
}
