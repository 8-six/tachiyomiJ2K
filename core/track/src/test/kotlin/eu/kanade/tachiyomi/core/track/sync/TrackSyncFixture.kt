package eu.kanade.tachiyomi.core.track.sync

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.ChapterRepository
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.TrackingRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.track.FakeTrackStore
import eu.kanade.tachiyomi.core.track.Track
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope

/** One stored work with numbered chapters in an in-memory database, two plain trackers and an enhanced one. */
internal class TrackSyncFixture(
    scope: TestScope,
    driver: JdbcSqliteDriver,
) {
    val key = WorkKey(sourceId = 1L, path = "/blue")
    val database = TachiDatabase(driver)
    val dispatcher = StandardTestDispatcher(scope.testScheduler)
    val store = FakeTrackStore()
    val alpha = SyncTracker(id = 1, store = store)
    val beta = SyncTracker(id = 2, store = store)
    val server = EnhancedSyncTracker(id = 6, store = store)
    val conditions = FakeSyncConditions()
    val backlog = FakeTrackBacklog()
    val library = LibraryRepository(database, dispatcher)
    val works =
        TrackedWorks(
            library = library,
            chapters = ChapterRepository(database, dispatcher),
            tracking = TrackingRepository(database, dispatcher),
        )
    val syncer =
        TrackSyncer(
            trackers = listOf(alpha, beta, server),
            works = works,
            conditions = conditions,
            backlog = backlog,
            scope = scope,
        )

    private val queries = database.libraryQueries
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

    /** Chapters numbered [numbers] in reading order, at paths `/c1`, `/c2`…; the first [readCount] are read. */
    fun insertChapters(
        vararg numbers: Double,
        readCount: Int = 0,
    ) {
        numbers.forEachIndexed { index, number ->
            queries.insertChapterRecord(
                work_id = workId,
                path = "/c${index + 1}",
                title = "Chapter $number",
                // Sources list the newest chapter first.
                source_order = (numbers.size - index).toLong(),
                position = 0L,
                read = index < readCount,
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
    }

    suspend fun track(
        tracker: SyncTracker,
        lastChapterRead: Float,
    ) {
        works.save(key, Track(syncId = tracker.id, mediaId = tracker.id.toLong(), lastChapterRead = lastChapterRead))
    }

    suspend fun storedLastRead(tracker: SyncTracker): Float? =
        works.tracks(key).firstOrNull { track -> track.syncId == tracker.id }?.lastChapterRead

    suspend fun readPaths(): List<String> =
        works.chapters(key).mapNotNull { chapter -> chapter.path.takeIf { chapter.isRead } }.sorted()
}

internal suspend fun withSyncFixture(
    scope: TestScope,
    block: suspend TrackSyncFixture.() -> Unit,
) {
    JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
        TrackSyncFixture(scope = scope, driver = driver).block()
    }
}
