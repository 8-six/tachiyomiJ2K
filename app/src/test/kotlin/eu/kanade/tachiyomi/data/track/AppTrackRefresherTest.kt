package eu.kanade.tachiyomi.data.track

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.ChapterRepository
import eu.kanade.tachiyomi.core.data.LibraryEditingRepository
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.TrackingRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.track.metadata.TrackMetadataSettings
import eu.kanade.tachiyomi.core.track.metadata.TrackMetadataSync
import eu.kanade.tachiyomi.core.track.sync.TrackBacklog
import eu.kanade.tachiyomi.core.track.sync.TrackSyncConditions
import eu.kanade.tachiyomi.core.track.sync.TrackSyncer
import eu.kanade.tachiyomi.core.track.sync.TrackedWorks
import kotlinx.coroutines.Job
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import kotlin.coroutines.cancellation.CancellationException

class AppTrackRefresherTest {
    private var reads = 0

    init {
        // DriverManager only sees the drivers loaded through the test's own class loader.
        Class.forName("org.sqlite.JDBC")
    }

    @Test
    fun `a details sync that breaks doesn't reach the sheet, a cancellation does`() {
        runTest {
            refresher { error("unexpected reply") }.syncDetails(KEY)

            assertEquals(1, reads)
        }

        assertThrows(CancellationException::class.java) {
            runTest { refresher { throw CancellationException("left") }.syncDetails(KEY) }
        }
    }

    @Suppress("MissingUseCall") // The driver closes with the test's scope.
    private fun TestScope.refresher(settings: () -> TrackMetadataSettings): AppTrackRefresher {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema)
        val database = TachiDatabase(driver)
        val dispatcher = StandardTestDispatcher(testScheduler)
        val library = LibraryRepository(database, dispatcher)
        val tracking = TrackingRepository(database, dispatcher)

        backgroundScope.coroutineContext[Job]?.invokeOnCompletion { driver.close() }

        return AppTrackRefresher(
            syncer =
                TrackSyncer(
                    trackers = emptyList(),
                    works =
                        TrackedWorks(
                            library = library,
                            chapters = ChapterRepository(database = database, ioDispatcher = dispatcher),
                            tracking = tracking,
                        ),
                    conditions = Online,
                    backlog = NoBacklog,
                    scope = backgroundScope,
                ),
            metadata =
                TrackMetadataSync(
                    trackers = emptyList(),
                    library = library,
                    tracking = tracking,
                    custom = LibraryEditingRepository(database, dispatcher).custom,
                    client = OkHttpClient(),
                    settings = {
                        reads++
                        settings()
                    },
                ),
            conditions = Online,
        )
    }

    private object Online : TrackSyncConditions {
        override val isUpdatedAfterReading: Boolean = false
        override val isUpdatedWhenMarkedRead: Boolean = false
        override val isProgressSyncedFromTrackers: Boolean = false
        override val isOnline: Boolean = true

        override fun isIncognito(sourceId: Long): Boolean = false
    }

    private object NoBacklog : TrackBacklog {
        override fun entries(): Set<String> = emptySet()

        override fun save(entries: Set<String>) = Unit

        override fun scheduleFlush() = Unit
    }

    private companion object {
        val KEY = WorkKey(sourceId = 1L, path = "/blue")
    }
}
