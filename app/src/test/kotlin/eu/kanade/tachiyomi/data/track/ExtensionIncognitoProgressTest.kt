package eu.kanade.tachiyomi.data.track

import android.content.Context
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.ChapterRepository
import eu.kanade.tachiyomi.core.data.HistoryRecord
import eu.kanade.tachiyomi.core.data.HistoryRepository
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.ReadingProgressRecorder
import eu.kanade.tachiyomi.core.data.TrackingRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkChapters
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.preferences.AndroidPreferenceStore
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.core.track.sync.TrackSyncer
import eu.kanade.tachiyomi.core.track.sync.TrackedWorks
import eu.kanade.tachiyomi.data.download.DownloadNetworkStatus
import eu.kanade.tachiyomi.data.reader.ApplicationReaderHistory
import eu.kanade.tachiyomi.domain.browse.BrowseSource
import eu.kanade.tachiyomi.domain.session.ProgressSnapshot
import eu.kanade.tachiyomi.feature.browse.state.BrowseSources
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/** The extension details' incognito switch reaches the readers: a source of that extension keeps no progress. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class ExtensionIncognitoProgressTest {
    private val preferences =
        Preferences(
            AndroidPreferenceStore(
                RuntimeEnvironment
                    .getApplication()
                    .getSharedPreferences("extension-incognito-${System.nanoTime()}", Context.MODE_PRIVATE),
            ),
            PreferenceDefaults(),
        )

    // Register SQLite JDBC in this classloader even when Robolectric tests ran earlier in the same worker.
    private val driver = registeredSqliteDriver()
    private val database = TachiDatabase(driver)
    private val dispatcher = UnconfinedTestDispatcher()
    private val library = LibraryRepository(database, dispatcher)
    private val privateWork = WorkKey(sourceId = PRIVATE_SOURCE, path = "/private")
    private val publicWork = WorkKey(sourceId = PUBLIC_SOURCE, path = "/public")

    private val sources =
        PackageSources(mapOf(PRIVATE_SOURCE to PRIVATE_PACKAGE, PUBLIC_SOURCE to "pkg.public"))

    @After
    fun closeDatabase() {
        driver.close()
    }

    @Test
    fun `reading from an incognito extension saves nothing while other extensions keep their progress`() =
        runBlocking {
            preferences.incognitoExtensions().set(setOf(PRIVATE_PACKAGE))
            store(privateWork)
            store(publicWork)

            readToTheEnd(privateWork)
            readToTheEnd(publicWork)

            val private = checkNotNull(library.getWork(privateWork)).chapters.single()
            val public = checkNotNull(library.getWork(publicWork)).chapters.single()

            assertFalse(private.isRead)
            assertEquals(ReadingPosition.Page(0), private.position)
            assertTrue(public.isRead)
            assertEquals(ReadingPosition.Page(PAGE), public.position)
        }

    @Test
    fun `turning the switch off keeps the next reading again`() =
        runBlocking {
            preferences.incognitoExtensions().set(setOf(PRIVATE_PACKAGE))
            preferences.incognitoExtensions().set(emptySet())
            store(privateWork)

            readToTheEnd(privateWork)

            assertTrue(
                checkNotNull(library.getWork(privateWork))
                    .chapters
                    .single()
                    .isRead,
            )
        }

    @Test
    fun `the history keeps what is read outside incognito only`() =
        runBlocking {
            val history = HistoryRepository(database = database, ioDispatcher = dispatcher)
            val reader =
                ApplicationReaderHistory(
                    history = history,
                    preferences = preferences,
                    sources = sources,
                    scope = CoroutineScope(dispatcher),
                )

            preferences.incognitoExtensions().set(setOf(PRIVATE_PACKAGE))
            store(privateWork)
            store(publicWork)

            reader.add(key = privateWork, chapterPath = "/c1", readAt = 10L, durationMillis = 5L)
            reader.add(key = publicWork, chapterPath = "/c1", readAt = 20L, durationMillis = 5L)
            preferences.incognitoMode().set(true)
            reader.add(key = publicWork, chapterPath = "/c1", readAt = 30L, durationMillis = 5L)

            assertTrue(history.getHistory(privateWork).isEmpty())
            assertEquals(
                listOf(HistoryRecord(chapterPath = "/c1", lastRead = 20L, readDuration = 5L)),
                history.getHistory(publicWork),
            )
        }

    private suspend fun store(key: WorkKey) {
        library.restoreMissing(
            listOf(
                WorkChapters(
                    work = Work(key = key, title = key.path, kind = MediaKind.MANGA, isFavorite = true),
                    chapters =
                        listOf(
                            Chapter(
                                path = "/c1",
                                title = "Chapter 1",
                                sourceOrder = 0,
                                position = ReadingPosition.Page(0),
                                isRead = false,
                                isBookmarked = false,
                            ),
                        ),
                ),
            ),
        )
    }

    private suspend fun readToTheEnd(key: WorkKey) {
        val start = ProgressSnapshot(chapterPath = "/c1", position = ReadingPosition.Page(0), isRead = false)

        recorder(key).record(
            saved = start,
            candidate = start.copy(position = ReadingPosition.Page(PAGE), isRead = true),
            isAtChapterEnd = true,
            isForced = true,
        )
    }

    private fun recorder(key: WorkKey): ReadingProgressRecorder {
        val syncer =
            TrackSyncer(
                trackers = emptyList(),
                works =
                    TrackedWorks(
                        library = library,
                        chapters = ChapterRepository(database = database, ioDispatcher = dispatcher),
                        tracking = TrackingRepository(database = database, ioDispatcher = dispatcher),
                    ),
                conditions =
                    PreferenceTrackSyncConditions(
                        preferences = preferences,
                        network = DownloadNetworkStatus { true },
                        sources = sources,
                    ),
                backlog = WorkTrackBacklog(preferences = preferences, workManager = { error("Nothing is queued") }),
                scope = CoroutineScope(dispatcher),
            )

        return ReadingProgressRecorder(library = library, key = key, kind = MediaKind.MANGA, tracking = syncer)
    }

    private class PackageSources(
        private val packages: Map<Long, String>,
    ) : BrowseSources {
        override val sources: Flow<List<BrowseSource>> = emptyFlow()

        override fun packageOf(sourceId: Long): String? = packages[sourceId]
    }

    private companion object {
        const val PRIVATE_SOURCE = 1L
        const val PUBLIC_SOURCE = 2L
        const val PRIVATE_PACKAGE = "pkg.private"
        const val PAGE = 4L
    }
}

@Suppress("MissingUseCall") // The test class closes the driver in its @After.
private fun registeredSqliteDriver(): JdbcSqliteDriver {
    Class.forName("org.sqlite.JDBC")

    return JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema)
}
