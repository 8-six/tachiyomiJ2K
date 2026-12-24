package eu.kanade.tachiyomi.data.track

import android.app.Application
import android.content.Context
import android.os.Looper
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.HistoryRepository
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
import eu.kanade.tachiyomi.core.track.EnhancedTrackService
import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackCredentials
import eu.kanade.tachiyomi.core.track.TrackSearch
import eu.kanade.tachiyomi.core.track.TrackService
import eu.kanade.tachiyomi.core.track.TrackStatusLabel
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.sync.toTrack
import eu.kanade.tachiyomi.domain.library.TrackingStatus
import eu.kanade.tachiyomi.domain.track.LibraryTrackSync
import eu.kanade.tachiyomi.feature.tracking.state.TrackerCatalog
import eu.kanade.tachiyomi.feature.tracking.state.TrackerSources
import eu.kanade.tachiyomi.feature.tracking.state.WorkTracking
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class EnhancedAutoTrackerTest {
    private val application = RuntimeEnvironment.getApplication() as Application
    private val dispatcher = UnconfinedTestDispatcher()
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema)
    private val database = TachiDatabase(driver)
    private val library = LibraryRepository(database, dispatcher)
    private val tracking = TrackingRepository(database, dispatcher)
    private val preferences =
        Preferences(
            AndroidPreferenceStore(
                application.getSharedPreferences("auto-track-${System.nanoTime()}", Context.MODE_PRIVATE),
            ),
            PreferenceDefaults(),
        )
    private val tracker = ServerTracker(TrackCredentials(PreferenceTrackStore(preferences)))
    private val synced = mutableListOf<WorkKey>()

    @After
    fun closeDriver() {
        driver.close()
    }

    @Test
    fun `a work added from a source the tracker knows is tracked and synced`() =
        runTest(dispatcher) {
            add("/already-there")
            tracker.loginNoop()
            autoTracker(backgroundScope).start()

            add("/added")

            assertEquals(listOf("/added"), tracker.matched)
            assertEquals(
                listOf(TRACKER_ID),
                tracking.getTracking(WorkKey(SOURCE_ID, "/added")).map { it.toTrack().syncId },
            )
            assertEquals(listOf(WorkKey(SOURCE_ID, "/added")), synced)
        }

    @Test
    fun `the library is watched from the login on`() =
        runTest(dispatcher) {
            autoTracker(backgroundScope).start()
            add("/before-the-login")

            tracker.loginNoop()
            shadowOf(Looper.getMainLooper()).idle()
            add("/added")

            assertEquals(listOf("/added"), tracker.matched)
        }

    @Test
    fun `the works of a restore are left as they were`() =
        runTest(dispatcher) {
            tracker.loginNoop()
            autoTracker(backgroundScope).start()

            add(*Array(20) { index -> "/restored-$index" })

            assertEquals(emptyList<String>(), tracker.matched)
        }

    private suspend fun add(vararg paths: String) {
        library.restoreMissing(
            paths.map { path ->
                WorkChapters(
                    work =
                        Work(
                            key = WorkKey(SOURCE_ID, path),
                            title = path,
                            kind = MediaKind.MANGA,
                            isFavorite = true,
                        ),
                    chapters = emptyList(),
                )
            },
        )
    }

    private fun autoTracker(scope: CoroutineScope): EnhancedAutoTracker {
        val sources =
            object : TrackerSources {
                override fun className(sourceId: Long) = SOURCE_CLASS

                override fun installedClassNames() = setOf(SOURCE_CLASS)
            }

        val sync =
            object : LibraryTrackSync {
                override suspend fun refresh(key: WorkKey) = Unit

                override suspend fun syncProgress(key: WorkKey) {
                    synced += key
                }
            }

        return EnhancedAutoTracker(
            library = library,
            catalog = lazyOf(TrackerCatalog(services = listOf(tracker), sources = sources)),
            tracking =
                WorkTracking(
                    library = library,
                    history = HistoryRepository(database, dispatcher),
                    tracking = tracking,
                    listener = { _, _ -> },
                ),
            sync = lazyOf(sync),
            preferences = preferences,
            scope = scope,
        )
    }

    private class ServerTracker(
        credentials: TrackCredentials,
    ) : TrackService(TRACKER_ID, credentials),
        EnhancedTrackService {
        val matched = mutableListOf<String>()

        override val name: String = "Server"
        override val statuses: List<Int> = listOf(READING)
        override val completedStatus: Int = READING
        override val readingStatus: Int = READING
        override val planningStatus: Int = READING
        override val acceptedSources: List<String> = listOf(SOURCE_CLASS)

        override fun loginNoop() {
            saveCredentials(username = "reader", password = "made-up")
        }

        override suspend fun match(workUrl: String): TrackSearch {
            matched += workUrl

            return TrackSearch(Track(syncId = TRACKER_ID, mediaId = 1L, trackingUrl = workUrl))
        }

        override fun statusLabel(status: Int): TrackStatusLabel? = null

        override fun globalStatus(status: Int): TrackingStatus? = null

        override fun scoreList(): List<String> = emptyList()

        override fun displayScore(track: Track): String = ""

        override suspend fun add(track: Track): Track = track

        override suspend fun update(
            track: Track,
            setToRead: Boolean,
        ): Track = track

        override suspend fun bind(track: Track): Track = track

        override suspend fun search(query: String): List<TrackSearch> = emptyList()

        override suspend fun refresh(track: Track): Track = track

        override suspend fun login(
            username: String,
            password: String,
        ) = Unit
    }

    private companion object {
        const val TRACKER_ID = TrackerIds.KOMGA
        const val READING = 1
        const val SOURCE_ID = 7L
        const val SOURCE_CLASS = "example.Server"
    }
}
