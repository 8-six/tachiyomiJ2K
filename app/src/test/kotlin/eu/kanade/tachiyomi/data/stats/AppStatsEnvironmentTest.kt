package eu.kanade.tachiyomi.data.stats

import eu.kanade.tachiyomi.core.download.DownloadIndex
import eu.kanade.tachiyomi.core.download.DownloadIndexStore
import eu.kanade.tachiyomi.core.download.DownloadWorkKey
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.feature.tracking.state.TrackerCatalog
import eu.kanade.tachiyomi.feature.tracking.state.TrackerSources
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.MangasPage
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppStatsEnvironmentTest {
    private val dispatcher = StandardTestDispatcher()

    @Test
    fun `downloaded chapters count every work's folders but not unfinished ones`() =
        runTest(dispatcher) {
            val index = DownloadIndex()

            index.restore(
                mapOf(
                    DownloadWorkKey(sourceId = 1L, workPath = "/a") to setOf("ch 1", "ch 2", "ch 3_tmp"),
                    DownloadWorkKey(sourceId = 2L, workPath = "/b") to setOf("ch 1.cbz"),
                ),
            )

            assertEquals(3L, environment(DownloadIndexStore(index = index)).downloadedChapters())
        }

    @Test
    fun `an installed source gives its language and unknown ones none`() {
        val registry = SourceRegistry()

        registry.replace(owner = "test", sources = listOf(source(id = 5L, lang = "pt-BR"), source(id = 6L, lang = "")))
        val environment = environment(registry = registry)

        assertEquals("pt-BR", environment.sourceLanguage(5L))
        assertNull(environment.sourceLanguage(6L))
        assertNull(environment.sourceLanguage(7L))
    }

    @Test
    fun `a tracker that isn't set up has no 10 point score`() {
        assertNull(environment().tenPointScore(syncId = 2, score = 80.0))
    }

    private fun environment(
        downloads: DownloadIndexStore = DownloadIndexStore(),
        registry: SourceRegistry = SourceRegistry(),
    ): AppStatsEnvironment =
        AppStatsEnvironment(
            registry = registry,
            trackers = TrackerCatalog(services = emptyList(), sources = NoTrackerSources),
            downloads = downloads,
            ioDispatcher = dispatcher,
        )

    private fun source(
        id: Long,
        lang: String,
    ): Source =
        object : Source {
            override val id: Long = id
            override val name: String = "Source $id"

            @Suppress("OVERRIDE_DEPRECATION") // Source.lang stays abstract in the extension ABI.
            override val lang: String = lang
            override val supportsLatest: Boolean = false

            override suspend fun getPopularManga(page: Int): MangasPage = MangasPage(emptyList(), false)

            override suspend fun getLatestUpdates(page: Int): MangasPage = MangasPage(emptyList(), false)

            override suspend fun getSearchManga(
                page: Int,
                query: String,
                filters: FilterList,
            ): MangasPage = MangasPage(emptyList(), false)
        }

    private object NoTrackerSources : TrackerSources {
        override fun className(sourceId: Long): String? = null

        override fun installedClassNames(): Set<String> = emptySet()
    }
}
