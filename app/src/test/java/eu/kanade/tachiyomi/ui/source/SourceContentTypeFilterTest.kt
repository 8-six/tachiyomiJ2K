package eu.kanade.tachiyomi.ui.source

import eu.kanade.tachiyomi.data.database.models.ContentType
import eu.kanade.tachiyomi.novel.NovelSourceRegistry
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// 8SIX: All | Manga | Novel in Browse and global search (novel support, phase 3)
class SourceContentTypeFilterTest {
    private class Fake(
        override val id: Long,
    ) : Source {
        override val name = "s$id"

        override suspend fun getMangaDetails(manga: SManga) = manga

        override suspend fun getChapterList(manga: SManga) = emptyList<SChapter>()

        override suspend fun getPageList(chapter: SChapter) = emptyList<Page>()
    }

    private val manga = Fake(1)
    private val novel = Fake(2)

    @After
    fun tearDown() {
        NovelSourceRegistry.sourceIds = emptySet()
    }

    @Test
    fun `filters sources by type`() {
        NovelSourceRegistry.sourceIds = setOf(2)
        val all = listOf(manga, novel)
        assertEquals(all, all.filter { SourceContentTypeFilter.matches(it, SourceContentTypeFilter.ALL) })
        assertEquals(listOf(manga), all.filter { SourceContentTypeFilter.matches(it, ContentType.MANGA) })
        assertEquals(listOf(novel), all.filter { SourceContentTypeFilter.matches(it, ContentType.NOVEL) })
    }

    @Test
    fun `the row shows only with both kinds`() {
        NovelSourceRegistry.sourceIds = setOf(2)
        assertTrue(SourceContentTypeFilter.isUseful(listOf(manga, novel)))
        assertFalse(SourceContentTypeFilter.isUseful(listOf(manga)))
        assertFalse(SourceContentTypeFilter.isUseful(listOf(novel)))
    }
}
