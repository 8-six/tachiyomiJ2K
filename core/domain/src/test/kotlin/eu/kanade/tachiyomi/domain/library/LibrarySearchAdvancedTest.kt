package eu.kanade.tachiyomi.domain.library

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.ZoneId

class LibrarySearchAdvancedTest {
    private val tracked =
        entry(
            key = workKey("/tracked", sourceId = 7L),
            title = "Capítulo Dois",
            id = 10L,
            details =
                LibraryDetails(
                    credits = LibraryCredits(author = "María Silva", artist = "João Arte"),
                    content = LibraryContent(description = "Aventura no mar", tags = listOf("Ação", "Comédia")),
                    source = LibrarySource(name = "Fonte Manga", languageTag = "pt-BR"),
                    publication = LibraryPublication(seriesType = SeriesType.MANHWA),
                    activity =
                        LibraryActivity(
                            dateAdded = dateMillis("2026-05-10"),
                            tracking = LibraryTracking(score = 8.5f),
                        ),
                ),
            chapters =
                listOf(
                    chapter(
                        path = "c1",
                        isRead = true,
                        isBookmarked = true,
                        bookmarkColor = 0xFFE53935.toInt(),
                    ),
                    chapter(path = "c2"),
                    chapter(path = "c3"),
                ),
        )

    private val other =
        entry(
            key = workKey("/other", sourceId = 8L),
            title = "Outro título",
            id = 20L,
            details =
                LibraryDetails(
                    credits = LibraryCredits(author = "Outra Pessoa"),
                    content = LibraryContent(description = "segredo", tags = listOf("Drama")),
                    source = LibrarySource(name = "Outra Fonte", languageTag = "en"),
                    activity = LibraryActivity(dateAdded = dateMillis("2026-05-20")),
                ),
            chapters = listOf(chapter("c1")),
        )

    private val entries = listOf(tracked, other)

    @Test
    fun `or and and operators combine terms with parentheses`() {
        assertEquals(
            listOf(tracked, other),
            LibrarySearch.parse("title:capitulo || title:outro").matching(entries),
        )
        assertEquals(
            listOf(tracked),
            LibrarySearch.parse("title:capitulo && author:silva").matching(entries),
        )
        assertEquals(
            emptyList<LibraryEntry>(),
            LibrarySearch.parse("title:capitulo title:outro").matching(entries),
        )
        assertEquals(
            listOf(tracked),
            LibrarySearch.parse("(title:capitulo || title:outro) && author:silva").matching(entries),
        )
        assertEquals(
            listOf(tracked),
            LibrarySearch.parse("title:capitulo || title:outro && author:silva").matching(entries),
        )
    }

    @Test
    fun `not prevents matching a term or a parenthesized group`() {
        assertEquals(
            listOf(other),
            LibrarySearch.parse("-title:capitulo").matching(entries),
        )
        assertEquals(
            emptyList<LibraryEntry>(),
            LibrarySearch.parse("-(title:capitulo || title:outro)").matching(entries),
        )
        assertEquals(
            listOf(other),
            LibrarySearch.parse("-author:silva").matching(entries),
        )
    }

    @Test
    fun `language source id series type bookmark color and description fields match`() {
        assertTrue(LibrarySearch.parse("title:capitulo").matches(tracked))
        assertTrue(LibrarySearch.parse("language:pt-br").matches(tracked))
        assertTrue(LibrarySearch.parse("lang:pt").matches(tracked))
        assertTrue(LibrarySearch.parse("source_id:7").matches(tracked))
        assertTrue(LibrarySearch.parse("srcid:7").matches(tracked))
        assertFalse(LibrarySearch.parse("sourceid:8").matches(tracked))
        assertTrue(LibrarySearch.parse("type:manhwa").matches(tracked))
        assertTrue(LibrarySearch.parse("st:manhwa").matches(tracked))
        assertFalse(LibrarySearch.parse("type:manga").matches(tracked))
        assertTrue(LibrarySearch.parse("bookmark_color:red").matches(tracked))
        assertTrue(LibrarySearch.parse("bmcolor:red").matches(tracked))
        assertFalse(LibrarySearch.parse("bookmark_color:blue").matches(tracked))
        assertTrue(LibrarySearch.parse("bookmark_color:").matches(other))
        assertTrue(LibrarySearch.parse("description:aventura").matches(tracked))
        assertTrue(LibrarySearch.parse("desc:segredo").matches(other))
        assertFalse(LibrarySearch.parse("segredo").matches(other))
        assertFalse(LibrarySearch.parse("pt-br").matches(tracked))
    }

    @Test
    fun `comparison fields support every comparator and value type`() {
        assertTrue(LibrarySearch.parse("id=10").matches(tracked))
        assertTrue(LibrarySearch.parse("id>=10").matches(tracked))
        assertTrue(LibrarySearch.parse("id<=10").matches(tracked))
        assertTrue(LibrarySearch.parse("id>9").matches(tracked))
        assertFalse(LibrarySearch.parse("id<10").matches(tracked))
        assertTrue(LibrarySearch.parse("added=2026-05-10").matches(tracked))
        assertTrue(LibrarySearch.parse("added>=2026-05-10").matches(tracked))
        assertTrue(LibrarySearch.parse("added<2026-05-11").matches(tracked))
        assertFalse(LibrarySearch.parse("added>2026-05-10").matches(tracked))
        assertTrue(LibrarySearch.parse("unread=2").matches(tracked))
        assertTrue(LibrarySearch.parse("unread<=2").matches(tracked))
        assertTrue(LibrarySearch.parse("read=1").matches(tracked))
        assertTrue(LibrarySearch.parse("read<2").matches(tracked))
        assertTrue(LibrarySearch.parse("total=3").matches(tracked))
        assertTrue(LibrarySearch.parse("total>=3").matches(tracked))
        assertTrue(LibrarySearch.parse("score=8.5").matches(tracked))
        assertTrue(LibrarySearch.parse("score>8").matches(tracked))
        assertTrue(LibrarySearch.parse("score<=8.5").matches(tracked))
        assertTrue(LibrarySearch.parse("score=0").matches(other))
        assertFalse(LibrarySearch.parse("score>0").matches(other))
        assertTrue(LibrarySearch.parse("-score>0").matches(other))
    }

    @Test
    fun `invalid comparison and date values are non matches and never throw`() {
        assertFalse(LibrarySearch.parse("unread=abc").matches(tracked))
        assertFalse(LibrarySearch.parse("added=not-a-date").matches(tracked))
        assertFalse(LibrarySearch.parse("id=abc").matches(tracked))
        assertFalse(LibrarySearch.parse("total<abc").matches(tracked))
        assertTrue(LibrarySearch.parse("-unread=abc").matches(tracked))
        assertEquals(emptyList<LibraryEntry>(), LibrarySearch.parse("description:").matching(listOf(tracked)))
    }

    private fun dateMillis(date: String): Long =
        LocalDate
            .parse(date)
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
}
