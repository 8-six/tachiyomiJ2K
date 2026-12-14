// Real dispatchers: the plugin runs in QuickJS on its own thread, which virtual time cannot drive.
@file:Suppress("InjectDispatcher")

package eu.kanade.tachiyomi.extension.novel

import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.model.FilterList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test

class NovelPluginSourceTest {
    @Test
    fun `a recorded LNReader plugin browses and reads through the Source interface`() =
        runTest {
            assumeTrue(NovelFixture.isAvailable(PLUGIN), "Missing fixture $PLUGIN")

            withContext(Dispatchers.Default) {
                NovelFixture.withFixture(PLUGIN, lang = "ar") { novel ->
                    val source: Source = novel
                    val popular = source.getPopularManga(1)
                    val manga = popular.mangas.first()
                    val details = source.getMangaDetails(manga)
                    val chapters = source.getChapterList(manga)
                    val pages = source.getPageList(chapters.last())

                    assertEquals(12, popular.mangas.size)
                    assertEquals("العبقري القتالي الذي يتذكر كل شيء", manga.title)
                    assertEquals(manga.title, details.title)
                    assertTrue(details.initialized)
                    assertEquals(24, chapters.size)
                    assertEquals("الفصل 1 «فنان الدفاع عن النف...", chapters.last().name)
                    assertEquals(listOf(chapters.last().url), pages.map { it.url })
                    assertEquals(16_099, novel.getChapterText(chapters.last()).length)
                }
            }
        }

    @Test
    fun `a plugin source reports the same id as the J2K app`() {
        assertEquals(NovelPluginSource.sourceIdOf("riwyat"), NovelPluginSource.sourceIdOf("riwyat"))
        assertTrue(NovelPluginSource.sourceIdOf("riwyat") >= 0)
        assertTrue(NovelPluginSource.sourceIdOf("riwyat") != NovelPluginSource.sourceIdOf("novelfull"))
    }

    @Test
    fun `the pages a plugin asks for are bounded`() {
        assertTrue(NovelPluginSource.extraPageNumbers(totalPages = 0, firstExtraPage = 2).isEmpty())
        assertEquals(2..5, NovelPluginSource.extraPageNumbers(totalPages = 5, firstExtraPage = 2))
        assertEquals(2..1_000, NovelPluginSource.extraPageNumbers(totalPages = Int.MAX_VALUE, firstExtraPage = 2))
    }

    @Test
    fun `statuses follow LNReader names`() {
        assertEquals(eu.kanade.tachiyomi.source.model.SManga.COMPLETED, NovelPluginSource.statusOf(" Completed "))
        assertEquals(eu.kanade.tachiyomi.source.model.SManga.UNKNOWN, NovelPluginSource.statusOf(null))
    }

    @Test
    fun `urls join like LNReader`() {
        assertEquals("https://a.org/x", NovelPluginSource.join(base = "https://a.org/", path = "/x"))
        assertEquals("https://a.org/x", NovelPluginSource.join(base = "https://a.org", path = "x"))
        assertEquals("https://cdn.org/x", NovelPluginSource.join(base = "https://a.org", path = "//cdn.org/x"))
        assertTrue(NovelPluginSource.isAbsolute("https://a.org/x"))
        assertTrue(!NovelPluginSource.isAbsolute("/x/y.html"))
        assertEquals(FilterList().size, 0)
    }

    @Test
    fun `a cover is fetched only over http, https or as a data url`() {
        val site = "https://site.example"

        assertEquals("https://site.example/a.jpg", NovelPluginSource.coverUrl("/a.jpg", site))
        assertEquals("https://cdn.example/a.jpg", NovelPluginSource.coverUrl("//cdn.example/a.jpg", site))
        assertEquals("http://cdn.example/a.jpg", NovelPluginSource.coverUrl("http://cdn.example/a.jpg", site))
        assertEquals("data:image/png;base64,AAAA", NovelPluginSource.coverUrl("data:image/png;base64,AAAA", site))
        assertNull(NovelPluginSource.coverUrl("file://localhost/data/data/app/databases/x.db", site))
        assertNull(NovelPluginSource.coverUrl("content://com.other.provider/secret.png", site))
    }

    private companion object {
        const val PLUGIN = "riwyat"
    }
}
