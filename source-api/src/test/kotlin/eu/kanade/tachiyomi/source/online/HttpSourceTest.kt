@file:Suppress("OVERRIDE_DEPRECATION") // Test sources override the legacy lang API on purpose.

package eu.kanade.tachiyomi.source.online

import eu.kanade.tachiyomi.network.FakeNetworkHelper
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.source.model.SMangaUpdate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.InjektModule
import uy.kohesive.injekt.api.InjektRegistrar
import uy.kohesive.injekt.api.addSingleton

class HttpSourceTest {
    private open class TestSource(
        override val name: String = "Test Source",
        override val lang: String = "en",
        override val versionId: Int = 1,
        override val baseUrl: String = "https://example.org",
    ) : HttpSource() {
        override val supportsLatest: Boolean = false
    }

    private class OverridingSource : TestSource() {
        override suspend fun getMangaUpdate(
            manga: SManga,
            chapters: List<SChapter>,
            fetchDetails: Boolean,
            fetchChapters: Boolean,
        ): SMangaUpdate = SMangaUpdate(manga = manga, chapters = chapters, related = null)
    }

    @Test
    fun `id is the MD5 of name language and version with the sign bit cleared`() {
        val source = TestSource()

        val first = source.id
        val versioned = TestSource(lang = "all", versionId = 3)

        assertEquals(2_128_163_661_150_998_060L, first)
        assertEquals(5_246_251_270_366_833_361L, versioned.id)
        assertTrue(first >= 0)
        assertTrue(versioned.id >= 0)
    }

    @Test
    fun `setUrlWithoutDomain keeps only the path query and fragment`() {
        val source = TestSource()
        val chapter = SChapter.create()
        val manga = SManga.create()

        source.run {
            chapter.setUrlWithoutDomain("https://example.org/manga/1/chapter/2?x=1#frag")
            manga.setUrlWithoutDomain("https://other.example/series/one")
        }

        assertEquals("/manga/1/chapter/2?x=1#frag", chapter.url)
        assertEquals("/series/one", manga.url)
    }

    @Test
    fun `setUrlWithoutDomain keeps the original value when the URL is malformed`() {
        val source = TestSource()
        val manga = SManga.create()

        source.run { manga.setUrlWithoutDomain("http://[invalid") }

        assertEquals("http://[invalid", manga.url)
    }

    @Test
    fun `getMangaUrl resolves the manga against the base URL`() {
        val source = TestSource()
        val manga = SManga.create().apply { url = "/manga/one" }

        assertEquals("https://example.org/manga/one", source.getMangaUrl(manga))
        assertEquals("", source.getChapterUrl(SChapter.create()))
    }

    @Test
    fun `getHomeUrl toString and headers use the source and network values`() {
        val source = TestSource(baseUrl = "https://example.org")

        assertEquals("https://example.org", source.getHomeUrl())
        assertEquals("Test Source (EN)", source.toString())
        assertEquals("TestUserAgent/1.0", source.headers["User-Agent"])
    }

    @Test
    fun `language normalizes the legacy all and other tags`() {
        assertEquals("mul", TestSource(lang = "all").language)
        assertEquals("und", TestSource(lang = "other").language)
        assertEquals("en", TestSource(lang = "en").language)
    }

    @Test
    fun `default getFilterList returns an empty list`() {
        val source = TestSource()

        assertEquals(FilterList(), source.getFilterList())
        assertTrue(source.getFilterList().isEmpty())
    }

    @Test
    fun `overridesGetMangaUpdate detects a source override`() {
        assertFalse(TestSource().overridesGetMangaUpdate)
        assertTrue(OverridingSource().overridesGetMangaUpdate)
    }

    @Test
    fun `getChapterUrl with manga joins the chapter path`() {
        val source = TestSource()
        val manga = SManga.create().apply { url = "/manga/one" }
        val chapter = SChapter.create().apply { url = "/chapter/two" }

        assertEquals("https://example.org/chapter/two", source.getChapterUrl(manga, chapter))
    }

    companion object {
        init {
            val module =
                object : InjektModule {
                    override fun InjektRegistrar.registerInjectables() {
                        addSingleton<NetworkHelper>(FakeNetworkHelper())
                    }
                }

            Injekt.importModule(module)
        }
    }
}
