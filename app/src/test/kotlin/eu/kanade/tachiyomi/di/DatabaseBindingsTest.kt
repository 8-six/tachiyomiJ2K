package eu.kanade.tachiyomi.di

import android.app.Application
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.database.LibraryQueries
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.download.DownloadIndexCodec
import eu.kanade.tachiyomi.core.download.DownloadIndexPersistence
import eu.kanade.tachiyomi.core.download.DownloadIndexStore
import eu.kanade.tachiyomi.core.download.DownloadSource
import eu.kanade.tachiyomi.core.download.DownloadWork
import eu.kanade.tachiyomi.core.download.DownloadWorkKey
import eu.kanade.tachiyomi.core.download.FileDownloadIndexPersistence
import eu.kanade.tachiyomi.domain.library.LibrarySource
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.local.LocalSourceStrings
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.MangasPage
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.shadows.ShadowLog
import java.io.File
import java.util.concurrent.Executors

@RunWith(RobolectricTestRunner::class)
class DatabaseBindingsTest {
    @Test
    fun `library binding loads download count from the app download index file`() =
        runTest {
            val application = RuntimeEnvironment.getApplication() as Application
            val indexFile = File(application.filesDir, INDEX_FILE)

            application.filesDir.mkdirs()
            indexFile.writeText(indexWithChapters("chapter 1"))
            val store = appIndexStore(application)

            withSingleWorkLibrary(StandardTestDispatcher(testScheduler), store) { library ->
                val entry = library.getLibraryEntries().single()

                assertEquals(1, entry.details.activity.downloadedChapters)
            }
        }

    @Test
    fun `library repository uses source registry local source and download index`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val application = RuntimeEnvironment.getApplication() as Application
            val indexFile = File(application.filesDir, INDEX_FILE)

            application.filesDir.mkdirs()
            indexFile.writeText(indexWithChapters("Chapter 1", "Chapter 2", "Chapter 3_tmp"))
            val store = appIndexStore(application)

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val queries = database.libraryQueries

                queries.insertFavoriteWork(sourceId = 42L, path = "/installed", title = "Installed")
                queries.insertFavoriteWork(sourceId = 0L, path = "/local", title = "Local")
                queries.insertFavoriteWork(sourceId = 99L, path = "/missing", title = "Missing")
                val registry = SourceRegistry()

                registry.replace(
                    owner = "test",
                    sources = listOf(FakeSource(id = 42L, name = "Installed source", language = "pt-BR")),
                )
                val library =
                    DatabaseBindings.provideLibraryRepository(
                        database = database,
                        sourceRegistry = registry,
                        downloadIndex = store,
                        localStrings = LocalSourceStrings(),
                        ioDispatcher = dispatcher,
                    )
                val entries = library.getLibraryEntries().associateBy { entry -> entry.key.sourceId }

                assertEquals(setOf(0L, 42L, 99L), entries.keys)
                val installed = entries.getValue(42L)

                assertEquals(LibrarySource(name = "Installed source", languageTag = "pt-BR"), installed.details.source)
                assertEquals(2, installed.details.activity.downloadedChapters)
                val local = entries.getValue(0L)

                assertEquals(LocalSourceStrings().sourceName, local.details.source.name)
                assertEquals("other", local.details.source.languageTag)
                assertTrue(local.details.source.isLocal)
                val missing = entries.getValue(99L)

                assertEquals(99L, missing.key.sourceId)
                assertEquals(LibrarySource(), missing.details.source)
            }
        }

    @Test
    fun `library binding treats a missing download index as zero downloads`() =
        runTest {
            ShadowLog.clear()
            val application = RuntimeEnvironment.getApplication() as Application
            val indexFile = File(application.filesDir, INDEX_FILE)

            indexFile.delete()
            val store = appIndexStore(application)

            withSingleWorkLibrary(StandardTestDispatcher(testScheduler), store) { library ->
                val entry = library.getLibraryEntries().single()

                assertEquals(0, entry.details.activity.downloadedChapters)
            }

            assertTrue(ShadowLog.getLogsForTag(DOWNLOAD_INDEX_TAG).isEmpty())
        }

    @Test
    fun `library binding logs a corrupt download index and keeps zero downloads`() =
        runTest {
            ShadowLog.clear()
            val application = RuntimeEnvironment.getApplication() as Application
            val indexFile = File(application.filesDir, INDEX_FILE)

            application.filesDir.mkdirs()
            indexFile.writeText("not a download index")
            val store = appIndexStore(application)

            withSingleWorkLibrary(StandardTestDispatcher(testScheduler), store) { library ->
                val entry = library.getLibraryEntries().single()

                assertEquals(0, entry.details.activity.downloadedChapters)
            }

            val logs = ShadowLog.getLogsForTag(DOWNLOAD_INDEX_TAG)

            assertTrue(logs.isNotEmpty())
            assertTrue(logs.any { log -> log.msg.contains("corrupt", ignoreCase = true) })
        }

    @Test
    fun `library binding keeps valid index lines when one line is corrupt`() =
        runTest {
            ShadowLog.clear()
            val application = RuntimeEnvironment.getApplication() as Application
            val indexFile = File(application.filesDir, INDEX_FILE)
            val installedKey = DownloadWorkKey(sourceId = 42L, workPath = "/installed")
            val otherKey = DownloadWorkKey(sourceId = 99L, workPath = "/other")
            val validPayload =
                DownloadIndexCodec.encode(
                    mapOf(
                        installedKey to setOf("chapter 1", "chapter 2"),
                        otherKey to setOf("chapter 1"),
                    ),
                )

            application.filesDir.mkdirs()
            indexFile.writeText(validPayload + "corrupt line\n")
            val store = appIndexStore(application)

            withSingleWorkLibrary(StandardTestDispatcher(testScheduler), store) { library ->
                val entry = library.getLibraryEntries().single()

                assertEquals(2, entry.details.activity.downloadedChapters)
            }

            val logs = ShadowLog.getLogsForTag(DOWNLOAD_INDEX_TAG)

            assertTrue(logs.isNotEmpty())
            assertTrue(logs.any { log -> log.msg.contains("corrupt", ignoreCase = true) })
            store.save()
            assertEquals(
                mapOf(
                    installedKey to setOf("chapter 1", "chapter 2"),
                    otherKey to setOf("chapter 1"),
                ),
                DownloadIndexCodec.decode(indexFile.readText()),
            )
        }

    @Test
    fun `download index loads lazily once on the IO dispatcher and keeps in-memory changes`() =
        runTest {
            val application = RuntimeEnvironment.getApplication() as Application
            val indexFile = File(application.filesDir, INDEX_FILE)

            application.filesDir.mkdirs()
            indexFile.writeText(indexWithChapters("chapter 1"))
            val persistence = RecordingPersistence(FileDownloadIndexPersistence(indexFile))
            val store =
                DownloadIndexStore(
                    index = DownloadBindings.provideDownloadIndex(),
                    persistence = persistence,
                )

            indexFile.writeText(indexWithChapters("chapter 1", "chapter 2"))
            Executors
                .newSingleThreadExecutor { task -> Thread(task, IO_THREAD_NAME) }
                .asCoroutineDispatcher()
                .use { dispatcher ->
                    withSingleWorkLibrary(dispatcher, store) { library ->
                        assertEquals(0, persistence.loadCount)
                        val first = library.getLibraryEntries().single()

                        assertEquals(2, first.details.activity.downloadedChapters)
                        assertEquals(1, persistence.loadCount)
                        assertEquals(IO_THREAD_NAME, persistence.loadThreads.single().substringBefore(' '))
                        store.withLockedIndex { index ->
                            index.addChapter(
                                DownloadWork(
                                    source = DownloadSource(id = 42L, name = "Installed source"),
                                    path = "/installed",
                                    title = "Installed",
                                ),
                                "chapter 3",
                            )
                        }

                        indexFile.writeText(indexWithChapters("different"))
                        val second = library.getLibraryEntries().single()

                        assertEquals(3, second.details.activity.downloadedChapters)
                        assertEquals(1, persistence.loadCount)
                    }
                }
        }

    private fun appIndexStore(application: Application): DownloadIndexStore =
        DownloadBindings.provideDownloadIndexStore(
            application = application,
            downloadIndex = DownloadBindings.provideDownloadIndex(),
        )

    private fun indexWithChapters(vararg chapters: String): String =
        DownloadIndexCodec.encode(
            mapOf(
                DownloadWorkKey(sourceId = 42L, workPath = "/installed") to chapters.toSet(),
            ),
        )

    private suspend fun withSingleWorkLibrary(
        dispatcher: CoroutineDispatcher,
        store: DownloadIndexStore,
        block: suspend (LibraryRepository) -> Unit,
    ) {
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
            val database = TachiDatabase(driver)

            database.libraryQueries.insertFavoriteWork(
                sourceId = 42L,
                path = "/installed",
                title = "Installed",
            )
            val registry = SourceRegistry()

            registry.replace(
                owner = "test",
                sources = listOf(FakeSource(id = 42L, name = "Installed source", language = "pt-BR")),
            )
            val library =
                DatabaseBindings.provideLibraryRepository(
                    database = database,
                    sourceRegistry = registry,
                    downloadIndex = store,
                    localStrings = LocalSourceStrings(),
                    ioDispatcher = dispatcher,
                )

            block(library)
        }
    }

    private fun LibraryQueries.insertFavoriteWork(
        sourceId: Long,
        path: String,
        title: String,
    ) {
        insertWork(
            source_id = sourceId,
            path = path,
            title = title,
            kind = "MANGA",
            favorite = true,
            artist = null,
            author = null,
            description = null,
            status = 0L,
            thumbnail_url = null,
            date_added = 0L,
            chapter_flags = 0L,
            viewer_flags = 0L,
        )
    }

    private class RecordingPersistence(
        private val delegate: DownloadIndexPersistence,
    ) : DownloadIndexPersistence {
        var loadCount = 0
            private set
        val loadThreads = mutableListOf<String>()

        override fun load(): String? {
            loadCount += 1
            loadThreads += Thread.currentThread().name

            return delegate.load()
        }

        override fun save(payload: String) = delegate.save(payload)
    }

    private class FakeSource(
        override val id: Long,
        override val name: String,
        override val language: String,
    ) : Source {
        override val supportsLatest = true

        override suspend fun getPopularManga(page: Int): MangasPage = error("network must not be used")

        override suspend fun getLatestUpdates(page: Int): MangasPage = error("network must not be used")

        override suspend fun getSearchManga(
            page: Int,
            query: String,
            filters: FilterList,
        ): MangasPage = error("network must not be used")
    }

    private companion object {
        const val INDEX_FILE = "download-index"
        const val DOWNLOAD_INDEX_TAG = "TachiDownload"
        const val IO_THREAD_NAME = "download-index-io"
    }
}
