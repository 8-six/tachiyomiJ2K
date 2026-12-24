package eu.kanade.tachiyomi.feature.tracking.state

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.HistoryRepository
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.TrackingRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import java.time.ZoneOffset

/** One stored work in an in-memory database, with two fake trackers and an enhanced one, for the tracking sheet. */
internal class TrackingFixture(
    scope: TestScope,
    driver: JdbcSqliteDriver,
) {
    val key = WorkKey(sourceId = 1L, path = "/blue")
    val database = TachiDatabase(driver)
    val queries = database.libraryQueries
    val dispatcher = StandardTestDispatcher(scope.testScheduler)
    val store = MemoryTrackStore()
    val tracker = FakeTracker(id = 1, store = store, name = "Alpha")
    val browser = FakeOAuthTracker(id = 2, store = store)
    val server = FakeEnhancedTracker(id = 6, store = store)
    val sources = FakeTrackerSources()

    /** The user's tracker order the catalog reads. */
    var order: List<Int> = emptyList()
    val catalog = TrackerCatalog(services = listOf(tracker, browser, server), sources = sources, order = { order })
    val sessions: TrackerLoginSessions by lazy {
        TrackerLoginSessions(catalog = catalog, scope = scope.backgroundScope, ioDispatcher = dispatcher)
    }

    /** The trackers the sheet linked, as the listener heard them. */
    val linked = mutableListOf<Int>()
    val repository = TrackingRepository(database, dispatcher)
    val tracking =
        WorkTracking(
            library = LibraryRepository(database, dispatcher),
            history = HistoryRepository(database, dispatcher),
            tracking = repository,
            listener = { _, syncId -> linked += syncId },
        )

    val refresher = FakeTrackRefresher()

    private val workId: Long

    init {
        queries.insertWork(
            source_id = key.sourceId,
            path = key.path,
            title = "Blue Period",
            kind = MediaKind.MANGA.name,
            favorite = true,
            artist = null,
            author = null,
            description = null,
            status = 1L,
            thumbnail_url = null,
            date_added = 0L,
            chapter_flags = 0L,
            viewer_flags = 0L,
        )
        workId = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOne().id
    }

    fun insertChapter(
        path: String,
        sourceOrder: Long,
        number: Double,
        isRead: Boolean,
    ) {
        queries.insertChapterRecord(
            work_id = workId,
            path = path,
            title = path,
            source_order = sourceOrder,
            position = 0L,
            read = isRead,
            bookmarked = false,
            scanlator = null,
            bookmark_color = 0L,
            blacklisted = false,
            date_fetch = 0L,
            date_upload = 0L,
            pages_left = 0L,
            chapter_number = number,
            memo = "{}",
        )
    }

    fun insertHistory(
        path: String,
        lastRead: Long,
    ) {
        queries.insertHistory(work_id = workId, chapter_path = path, last_read = lastRead, read_duration = 0L)
    }

    fun viewModel(): TrackingSheetViewModel =
        TrackingSheetViewModel(
            key = key,
            catalog = catalog,
            tracking = tracking,
            refresher = refresher,
            logins = TrackingSheetLogins(catalog = catalog, sessions = sessions, ioDispatcher = dispatcher),
            ioDispatcher = dispatcher,
            zone = ZoneOffset.UTC,
        )
}

internal suspend fun withFixture(
    scope: TestScope,
    block: suspend TrackingFixture.() -> Unit,
) {
    JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
        TrackingFixture(scope = scope, driver = driver).block()
    }
}
