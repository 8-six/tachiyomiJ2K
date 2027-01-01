package eu.kanade.tachiyomi.data.browse

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.catalog.CatalogItem
import eu.kanade.tachiyomi.domain.catalog.CatalogPage
import eu.kanade.tachiyomi.domain.catalog.CatalogSection
import eu.kanade.tachiyomi.domain.catalog.CatalogWebIssue
import eu.kanade.tachiyomi.extension.BrokenExtensionException
import eu.kanade.tachiyomi.feature.browse.state.SourceFilter
import eu.kanade.tachiyomi.network.CloudflareChallengeException
import eu.kanade.tachiyomi.network.HttpException
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.MangasPage
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.source.online.HttpSource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

// Robolectric, because a failed filter list is logged through android.util.Log.
@RunWith(RobolectricTestRunner::class)
@OptIn(ExperimentalCoroutinesApi::class)
class SourceCatalogAdapterTest {
    private val source = FakeSource()
    private val catalog =
        SourceCatalogAdapter(source = source, isConfigurable = true, ioDispatcher = UnconfinedTestDispatcher())

    @Test
    fun `a cloudflare check or a 401 is a failure the webview can fix and others are not`() {
        assertEquals(CatalogWebIssue.CLOUDFLARE, catalog.webIssue(IOException(CloudflareChallengeException())))
        assertEquals(CatalogWebIssue.LOGIN, catalog.webIssue(HttpException(code = 401)))
        assertNull(catalog.webIssue(HttpException(code = 503)))
        assertNull(catalog.webIssue(IOException("offline")))
    }

    @Test
    fun `a site that cannot be reached is a network failure, also behind another error`() {
        val refused = ConnectException("Failed to connect to example.org/203.0.113.7:443")

        assertEquals(CatalogWebIssue.NETWORK, catalog.webIssue(refused))
        assertEquals(CatalogWebIssue.NETWORK, catalog.webIssue(IllegalStateException(refused)))
        assertEquals(CatalogWebIssue.NETWORK, catalog.webIssue(UnknownHostException("example.org")))
        assertEquals(CatalogWebIssue.NETWORK, catalog.webIssue(SocketTimeoutException("timeout")))
    }

    @Test
    fun `a source without a site has no webview address`() {
        assertNull(catalog.webUrl)
    }

    @Test
    fun `the source's name, latest support and kind come through`() {
        assertEquals("Fake", catalog.name)
        assertTrue(catalog.hasLatest)
        assertEquals(MediaKind.MANGA, catalog.kind)
        assertFalse(catalog.isLocal)
        assertTrue(catalog.isConfigurable)
    }

    @Test
    fun `a page maps the works once each, trimmed, with legacy genres split`() =
        runTest {
            assertEquals(
                CatalogPage(
                    items =
                        listOf(
                            CatalogItem(
                                key = WorkKey(sourceId = SOURCE_ID, path = "/w/1"),
                                title = "One",
                                kind = MediaKind.MANGA,
                                author = "Author",
                                genres = listOf("Action", "Drama"),
                                thumbnailUrl = "https://example.org/1.jpg",
                            ),
                            CatalogItem(
                                key = WorkKey(sourceId = SOURCE_ID, path = "/w/2"),
                                title = "Two",
                                kind = MediaKind.MANGA,
                            ),
                        ),
                    hasMore = true,
                ),
                catalog.page(section = CatalogSection.Popular, page = 1, filters = emptyList()),
            )
            assertEquals(listOf("popular 1"), source.calls)
        }

    @Test
    fun `extension code that does not fit the app fails the page and not the app`() =
        runTest {
            source.failure = ExceptionInInitializerError(IllegalStateException("No registered instance"))

            val message =
                try {
                    catalog.page(section = CatalogSection.Popular, page = 1, filters = emptyList())
                    null
                } catch (error: BrokenExtensionException) {
                    error.message
                }

            assertEquals("No registered instance", message)
            assertEquals(emptyList<SourceFilter>(), catalog.defaultFilters())
        }

    @Test
    fun `latest and search reach their own source calls`() =
        runTest {
            catalog.page(section = CatalogSection.Latest, page = 2, filters = emptyList())
            catalog.page(section = CatalogSection.Search(""), page = 3, filters = emptyList())

            assertEquals(listOf("latest 2", "search 3 ''"), source.calls)
        }

    @Test
    fun `a search sends the sheet's values on a fresh filter list`() =
        runTest {
            val filters =
                catalog.defaultFilters().toMutableList().apply {
                    set(3, SourceFilter.CheckBox(name = "Completed", isChecked = true))
                }

            catalog.page(section = CatalogSection.Search("one"), page = 1, filters = filters)

            assertEquals(filters, source.lastFilters.toSourceFilters())
            assertEquals(2, source.filterLists)
        }

    @Test
    fun `filters that fail to load read as none, while a failed page throws`() =
        runTest {
            source.failure = IOException("offline")

            assertEquals(emptyList<SourceFilter>(), catalog.defaultFilters())
            val failure =
                try {
                    catalog.page(section = CatalogSection.Popular, page = 1, filters = emptyList())
                    null
                } catch (error: IOException) {
                    error
                }

            assertEquals("offline", failure?.message)
        }

    @Test
    fun `a work's address comes from the source, which may build it from the title`() =
        runTest {
            val url = urlFrom { manga -> "https://example.org${manga.url}-${manga.title}" }

            assertEquals("https://example.org/w/1-One", url)
            assertNull(catalog.workUrls)
        }

    @Test
    fun `a source that fails to build an address, or has none, gives no address`() =
        runTest {
            assertNull(urlFrom { "" })
            assertNull(urlFrom { throw NoSuchMethodError("toUri") })
        }

    private suspend fun urlFrom(address: (SManga) -> String): String? {
        val online =
            SourceCatalogAdapter(
                source = OnlineSource(address),
                isConfigurable = false,
                ioDispatcher = UnconfinedTestDispatcher(),
            )

        return checkNotNull(online.workUrls).urlOf(WORK)
    }

    private class OnlineSource(
        private val address: (SManga) -> String,
    ) : HttpSource() {
        override val name: String = "Online"

        @Suppress("OVERRIDE_DEPRECATION") // Source.lang stays abstract in the extension ABI.
        override val lang: String = "en"
        override val supportsLatest: Boolean = false
        override val baseUrl: String = "https://example.org"

        override fun getMangaUrl(manga: SManga): String = address(manga)
    }

    @Suppress("DEPRECATION") // The fake fills the legacy genre string older extensions still use.
    private class FakeSource : Source {
        val calls = mutableListOf<String>()
        var failure: Throwable? = null
        var lastFilters = FilterList()
        var filterLists = 0

        override val id: Long = SOURCE_ID
        override val name: String = "Fake"
        override val supportsLatest: Boolean = true

        override fun getFilterList(): FilterList {
            failure?.let { error -> throw error }
            filterLists++

            return testFilterList()
        }

        override suspend fun getPopularManga(page: Int): MangasPage {
            failure?.let { error -> throw error }
            calls.add("popular $page")

            return MangasPage(
                mangas =
                    listOf(
                        work(url = "/w/1", title = " One ").also { manga ->
                            manga.author = "Author"
                            manga.genre = "Action, Drama"
                            manga.thumbnail_url = "https://example.org/1.jpg"
                        },
                        work(url = "/w/2", title = "Two"),
                        work(url = "/w/1", title = "One again"),
                    ),
                hasNextPage = true,
            )
        }

        override suspend fun getLatestUpdates(page: Int): MangasPage {
            calls.add("latest $page")

            return MangasPage(emptyList(), false)
        }

        override suspend fun getSearchManga(
            page: Int,
            query: String,
            filters: FilterList,
        ): MangasPage {
            calls.add("search $page '$query'")
            lastFilters = filters

            return MangasPage(emptyList(), false)
        }

        private fun work(
            url: String,
            title: String,
        ): SManga =
            SManga.create().also { manga ->
                manga.url = url
                manga.title = title
            }
    }

    private companion object {
        const val SOURCE_ID = 42L
        val WORK =
            CatalogItem(
                key = WorkKey(sourceId = SOURCE_ID, path = "/w/1"),
                title = "One",
                kind = MediaKind.MANGA,
            )
    }
}
