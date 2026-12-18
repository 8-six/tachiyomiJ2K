package eu.kanade.tachiyomi.data.track

import android.app.Application
import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.ListenableWorker
import androidx.work.NetworkType
import androidx.work.WorkManager
import androidx.work.testing.TestListenableWorkerBuilder
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.ChapterRepository
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.TrackingRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkChapters
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.preferences.AndroidPreferenceStore
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackCredentials
import eu.kanade.tachiyomi.core.track.TrackSearch
import eu.kanade.tachiyomi.core.track.TrackService
import eu.kanade.tachiyomi.core.track.TrackStatusLabel
import eu.kanade.tachiyomi.core.track.sync.TrackSyncer
import eu.kanade.tachiyomi.core.track.sync.TrackedWorks
import eu.kanade.tachiyomi.core.track.sync.toRecord
import eu.kanade.tachiyomi.data.download.DownloadNetworkStatus
import eu.kanade.tachiyomi.domain.browse.BrowseSource
import eu.kanade.tachiyomi.domain.library.TrackingStatus
import eu.kanade.tachiyomi.feature.browse.state.BrowseSources
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.IOException
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class DelayedTrackingUpdateWorkerTest {
    private val application = RuntimeEnvironment.getApplication() as Application
    private val preferences =
        Preferences(
            AndroidPreferenceStore(
                application.getSharedPreferences("delayed-tracking-${System.nanoTime()}", Context.MODE_PRIVATE),
            ),
            PreferenceDefaults(),
        )

    // Register SQLite JDBC in this classloader even when Robolectric tests ran earlier in the same worker.
    private val driver = registeredSqliteDriver()
    private val database = TachiDatabase(driver)
    private val dispatcher = UnconfinedTestDispatcher()
    private val library = LibraryRepository(database, dispatcher)
    private val tracking = TrackingRepository(database = database, ioDispatcher = dispatcher)
    private val tracker = OfflineTracker(TrackCredentials(PreferenceTrackStore(preferences)))
    private val key = WorkKey(sourceId = 1L, path = "/work")

    @After
    fun closeDatabase() {
        driver.close()
    }

    @Test
    fun `the worker sends what waited and finishes once the backlog is empty`() =
        runBlocking {
            storeTrack(lastChapterRead = 1f)
            preferences.trackingsToAddOnline().set(setOf("${TRACKER_ID}:3.0:1:/work", "12:1:4.0"))

            assertEquals(ListenableWorker.Result.success(), worker().doWork())
            assertEquals(listOf(3f), tracker.updates.map { track -> track.lastChapterRead })
            assertEquals(3f, tracking.getTracking(key).single().lastChapterRead)
            assertTrue(preferences.trackingsToAddOnline().get().isEmpty())
        }

    @Test
    fun `the worker asks for a retry while the tracker can't be reached`() =
        runBlocking {
            storeTrack(lastChapterRead = 1f)
            tracker.failure = IOException("offline")
            preferences.trackingsToAddOnline().set(setOf("${TRACKER_ID}:3.0:1:/work"))

            assertEquals(ListenableWorker.Result.retry(), worker().doWork())
            assertEquals(setOf("${TRACKER_ID}:3.0:1:/work"), preferences.trackingsToAddOnline().get())
        }

    @Test
    fun `the flush waits for a connection and backs off as J2K's job does`() {
        val spec = WorkTrackBacklog.request().workSpec

        assertEquals(NetworkType.CONNECTED, spec.constraints.requiredNetworkType)
        assertEquals(BackoffPolicy.EXPONENTIAL, spec.backoffPolicy)
        assertEquals(TimeUnit.SECONDS.toMillis(WorkTrackBacklog.BACKOFF_SECONDS), spec.backoffDelayDuration)
    }

    @Test
    fun `incognito covers every source globally, or one extension's sources`() {
        val conditions =
            PreferenceTrackSyncConditions(
                preferences = preferences,
                network = DownloadNetworkStatus { true },
                sources = PackageSources(mapOf(1L to "pkg.private", 2L to "pkg.public")),
            )

        preferences.incognitoExtensions().set(setOf("pkg.private"))

        assertEquals(listOf(true, false, false), listOf(1L, 2L, 3L).map(conditions::isIncognito))

        preferences.incognitoMode().set(true)

        assertTrue(listOf(1L, 2L, 3L).all(conditions::isIncognito))
    }

    private suspend fun storeTrack(lastChapterRead: Float) {
        tracker.logIn()
        library.restoreMissing(
            listOf(
                WorkChapters(
                    work = Work(key = key, title = "Work", kind = MediaKind.MANGA, isFavorite = true),
                    chapters = emptyList(),
                ),
            ),
        )
        tracking
            .saveTracking(key, Track(syncId = TRACKER_ID, mediaId = 5L, lastChapterRead = lastChapterRead).toRecord())
    }

    private fun worker(): DelayedTrackingUpdateWorker {
        val syncer =
            TrackSyncer(
                trackers = listOf(tracker),
                works =
                    TrackedWorks(
                        library = library,
                        chapters = ChapterRepository(database = database, ioDispatcher = dispatcher),
                        tracking = tracking,
                    ),
                conditions =
                    PreferenceTrackSyncConditions(
                        preferences = preferences,
                        network = DownloadNetworkStatus { true },
                        sources = PackageSources(emptyMap()),
                    ),
                backlog = WorkTrackBacklog(preferences = preferences, workManager = { unusedWorkManager() }),
                scope = CoroutineScope(dispatcher),
            )

        return TestListenableWorkerBuilder<DelayedTrackingUpdateWorker>(application)
            .setWorkerFactory(DelayedTrackingUpdateWorkerFactory(lazy { syncer }))
            .build()
    }

    private fun unusedWorkManager(): WorkManager = error("A flush schedules nothing")

    private class PackageSources(
        private val packages: Map<Long, String>,
    ) : BrowseSources {
        override val sources: Flow<List<BrowseSource>> = emptyFlow()

        override fun packageOf(sourceId: Long): String? = packages[sourceId]
    }

    // A tracker without a network, logged in with made-up credentials.
    private class OfflineTracker(
        credentials: TrackCredentials,
    ) : TrackService(TRACKER_ID, credentials) {
        var failure: IOException? = null
        val updates = mutableListOf<Track>()

        override val name: String = "Offline"
        override val statuses: List<Int> = listOf(READING)
        override val completedStatus: Int = READING
        override val readingStatus: Int = READING
        override val planningStatus: Int = READING

        fun logIn() {
            saveCredentials(username = "reader", password = "made-up")
        }

        override fun statusLabel(status: Int): TrackStatusLabel? = null

        override fun globalStatus(status: Int): TrackingStatus? = null

        override fun scoreList(): List<String> = emptyList()

        override fun displayScore(track: Track): String = ""

        override suspend fun add(track: Track): Track = track

        override suspend fun update(
            track: Track,
            setToRead: Boolean,
        ): Track {
            failure?.let { throw it }
            updates += track

            return track
        }

        override suspend fun bind(track: Track): Track = track

        override suspend fun search(query: String): List<TrackSearch> = emptyList()

        override suspend fun refresh(track: Track): Track = track

        override suspend fun login(
            username: String,
            password: String,
        ) = Unit
    }

    private companion object {
        const val TRACKER_ID = 41
        const val READING = 1
    }
}

@Suppress("MissingUseCall") // The test class closes the driver in its @After.
private fun registeredSqliteDriver(): JdbcSqliteDriver {
    Class.forName("org.sqlite.JDBC")

    return JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema)
}
