package eu.kanade.tachiyomi.domain.library

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class LibrarySearchTest {
    private val full =
        entry(
            key = workKey("/full"),
            title = "Capítulo Dois",
            details =
                LibraryDetails(
                    credits = LibraryCredits(author = "María Silva", artist = "João Arte"),
                    content = LibraryContent(description = "Aventura no mar", tags = listOf("Ação", "Comédia")),
                    source = LibrarySource(name = "Fonte Manga"),
                ),
            chapters = listOf(chapter("a")),
        )

    private val bare = entry(workKey("/bare"), "Sem Metadados")

    @Test
    fun `free term matches title, author, artist, description, tags and source`() {
        assertTrue(LibrarySearch.parse("capitulo").matches(full))
        assertTrue(LibrarySearch.parse("MARIA").matches(full))
        assertTrue(LibrarySearch.parse("joao").matches(full))
        assertTrue(LibrarySearch.parse("mar").matches(full))
        assertTrue(LibrarySearch.parse("acao").matches(full))
        assertTrue(LibrarySearch.parse("manga").matches(full))
        assertFalse(LibrarySearch.parse("inexistente").matches(full))
    }

    @Test
    fun `field queries match only their field`() {
        assertTrue(LibrarySearch.parse("title:capitulo").matches(full))
        assertFalse(LibrarySearch.parse("title:maria").matches(full))
        assertTrue(LibrarySearch.parse("author:silva").matches(full))
        assertTrue(LibrarySearch.parse("artist:arte").matches(full))
        assertTrue(LibrarySearch.parse("desc:aventura").matches(full))
        assertTrue(LibrarySearch.parse("description:mar").matches(full))
        assertTrue(LibrarySearch.parse("tag:comedia").matches(full))
        assertTrue(LibrarySearch.parse("genre:acao").matches(full))
        assertTrue(LibrarySearch.parse("source:manga").matches(full))
        assertTrue(LibrarySearch.parse("src:fonte").matches(full))
        assertEquals(
            LibrarySearchField.AUTHOR,
            LibrarySearch
                .parse("author:silva")
                .terms
                .single()
                .field,
        )
    }

    @Test
    fun `quoted values keep spaces and unknown fields become free text`() {
        assertTrue(LibrarySearch.parse("title:\"Capítulo Dois\"").matches(full))
        assertTrue(LibrarySearch.parse("author:'María Silva'").matches(full))

        val unknown = LibrarySearch.parse("unknown:value").terms.single()

        assertNull(unknown.field)
        assertEquals("unknown:value", unknown.value)
    }

    @Test
    fun `terms are combined with AND and commas separate terms`() {
        assertTrue(LibrarySearch.parse("capitulo,author:silva").matches(full))
        assertFalse(LibrarySearch.parse("capitulo author:artista").matches(full))
        assertFalse(LibrarySearch.parse("indio,author:silva").matches(full))
    }

    @Test
    fun `negated terms exclude matches`() {
        assertFalse(LibrarySearch.parse("-capitulo").matches(full))
        assertTrue(LibrarySearch.parse("-zebra").matches(full))
        assertFalse(LibrarySearch.parse("-title:capitulo").matches(full))
        assertTrue(LibrarySearch.parse("-source:outra").matches(full))
    }

    @Test
    fun `lone minus at the end is discarded while middle minus still negates`() {
        val entries = listOf(full, bare)

        assertTrue(LibrarySearch.parse("-").terms.isEmpty())
        assertEquals(entries, LibrarySearch.parse("-").matching(entries))
        assertEquals(listOf(full), LibrarySearch.parse("capitulo -").matching(entries))
        assertEquals(listOf(full), LibrarySearch.parse("capitulo -zebra").matching(entries))
    }

    @Test
    fun `empty query matches everything and blank query has no terms`() {
        assertTrue(LibrarySearch.parse("").matches(full))
        assertTrue(LibrarySearch.parse("   ").matches(bare))
        assertTrue(LibrarySearch.parse("").terms.isEmpty())
        assertEquals(listOf(full, bare), LibrarySearch.parse("").matching(listOf(full, bare)))
    }

    @Test
    fun `empty field value matches missing metadata`() {
        assertTrue(LibrarySearch.parse("author:").matches(bare))
        assertFalse(LibrarySearch.parse("author:").matches(full))
        assertTrue(LibrarySearch.parse("description:").matches(bare))
        assertTrue(LibrarySearch.parse("tag:").matches(bare))
        assertTrue(LibrarySearch.parse("source:").matches(bare))
        assertFalse(LibrarySearch.parse("source:").matches(full))
    }

    @Test
    fun `null metadata never matches a non-empty free term`() {
        assertFalse(LibrarySearch.parse("maria").matches(bare))
        assertFalse(LibrarySearch.parse("author:maria").matches(bare))
        assertFalse(LibrarySearch.parse("artist:maria").matches(bare))
        assertFalse(LibrarySearch.parse("description:mar").matches(bare))
        assertFalse(LibrarySearch.parse("tag:acao").matches(bare))
        assertFalse(LibrarySearch.parse("source:fonte").matches(bare))
    }

    @Test
    fun `unterminated quote reads until the end`() {
        assertTrue(LibrarySearch.parse("title:\"capitulo").matches(full))
    }

    @Test
    fun `matching preserves input order and empty list stays empty`() {
        val other = entry(workKey("/other"), "Zebra")

        assertEquals(listOf(full, bare, other), LibrarySearch.parse("").matching(listOf(full, bare, other)))
        assertTrue(LibrarySearch.parse("capitulo").matching(emptyList()).isEmpty())
    }
}
