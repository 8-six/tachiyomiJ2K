package eu.kanade.tachiyomi.data.stats

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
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
    fun `downloaded chapters count library works only and not unfinished ones`() =
        withEnvironment(
            index = libraryIndex(),
            seed = { driver ->
                driver.execute(
                    identifier = null,
                    sql =
                        "INSERT INTO work (id, source_id, path, title, kind, favorite) " +
                            "VALUES (1, 1, '/a', 'A', 'MANGA', 1), (2, 2, '/b', 'B', 'MANGA', 1), " +
                            "(3, 1, '/c', 'C', 'MANGA', 0)",
                    parameters = 0,
                )
            },
        ) { environment ->
            assertEquals(3L, environment.downloadedChapters())
        }

    @Test
    fun `an installed source gives its language and unknown ones none`() =
        withEnvironment { environment ->
            assertEquals("pt-BR", environment.sourceLanguage(5L))
            assertNull(environment.sourceLanguage(6L))
            assertNull(environment.sourceLanguage(7L))
        }

    @Test
    fun `a tracker that isn't set up has no 10 point score`() =
        withEnvironment { environment ->
            assertNull(environment.tenPointScore(syncId = 2, score = 80.0))
        }

    private fun libraryIndex(): DownloadIndexStore {
        val index = DownloadIndex()

        index.restore(
            mapOf(
                DownloadWorkKey(sourceId = 1L, workPath = "/a") to setOf("ch 1", "ch 2", "ch 3_tmp"),
                DownloadWorkKey(sourceId = 2L, workPath = "/b") to setOf("ch 1.cbz"),
                DownloadWorkKey(sourceId = 1L, workPath = "/c") to setOf("ch 1", "ch 2", "ch 3"),
                DownloadWorkKey(sourceId = 3L, workPath = "/a") to setOf("ch 1"),
            ),
        )

        return DownloadIndexStore(index = index)
    }

    private fun withEnvironment(
        index: DownloadIndexStore = DownloadIndexStore(),
        seed: (SqlDriver) -> Unit = {},
        block: suspend (AppStatsEnvironment) -> Unit,
    ) {
        // The test's own class loader registers the SQLite driver; DriverManager only sees drivers loaded through it.
        Class.forName("org.sqlite.JDBC")

        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
            val database = TachiDatabase(driver)
            val registry = SourceRegistry()

            registry.replace(
                owner = "test",
                sources = listOf(source(id = 5L, lang = "pt-BR"), source(id = 6L, lang = "")),
            )
            seed(driver)

            val environment =
                AppStatsEnvironment(
                    registry = registry,
                    trackers = TrackerCatalog(services = emptyList(), sources = NoTrackerSources),
                    downloads = index,
                    library = LibraryRepository(database, dispatcher),
                    ioDispatcher = dispatcher,
                )

            runTest(dispatcher) { block(environment) }
        }
    }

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
