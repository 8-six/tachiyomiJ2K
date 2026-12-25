package eu.kanade.tachiyomi.data.track

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.LibraryEditingRepository
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.TrackingRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.track.metadata.TrackMetadataSync
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MetadataTrackLinkListenerTest {
    init {
        // DriverManager only sees the drivers loaded through the test's own class loader.
        Class.forName("org.sqlite.JDBC")
    }

    @Test
    fun `a details sync that breaks after a link does not end the app`() =
        runTest {
            val dispatcher = UnconfinedTestDispatcher(testScheduler)
            val uncaught = mutableListOf<Throwable>()
            val handler = CoroutineExceptionHandler { _, error -> uncaught += error }

            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val sync =
                    TrackMetadataSync(
                        trackers = emptyList(),
                        library = LibraryRepository(database, dispatcher),
                        tracking = TrackingRepository(database, dispatcher),
                        custom = LibraryEditingRepository(database, dispatcher).custom,
                        client = OkHttpClient(),
                        settings = { error("database or disk is full") },
                    )
                val scope = CoroutineScope(SupervisorJob() + dispatcher + handler)

                MetadataTrackLinkListener(metadata = sync, scope = scope)
                    .onLinked(key = WorkKey(sourceId = 1L, path = "/blue"), syncId = 1)
            }

            assertEquals(emptyList<Throwable>(), uncaught)
        }
}
