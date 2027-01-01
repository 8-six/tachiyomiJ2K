package eu.kanade.tachiyomi.core.track.metadata

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.LibraryEditingRepository
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.TrackingRepository
import eu.kanade.tachiyomi.core.data.WorkCustomInfo
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.track.FakeTrackStore
import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.sync.toRecord
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import okhttp3.OkHttpClient

/**
 * One work in an in-memory database, by "Mori" with the genre Drama, and three trackers that provide details:
 * MangaBaka, AniList and ComicK by id, so the settings' default order applies.
 */
internal class MetadataSyncFixture(
    scope: TestScope,
    private val driver: JdbcSqliteDriver,
    isFavorite: Boolean,
) {
    val key = WorkKey(sourceId = 1L, path = "/blue")
    val database = TachiDatabase(driver)
    val dispatcher = StandardTestDispatcher(scope.testScheduler)
    val store = FakeTrackStore()
    val mangaBaka = MetadataTracker(id = TrackerIds.MANGABAKA, store = store)
    val aniList = MetadataTracker(id = TrackerIds.ANILIST, store = store)
    val comicK = MetadataTracker(id = TrackerIds.COMICK, store = store, supportsAnonymousMetadata = true)
    val library = LibraryRepository(database, dispatcher)
    val tracking = TrackingRepository(database, dispatcher)
    val custom = LibraryEditingRepository(database, dispatcher).custom
    var settings = TrackMetadataSettings()
    var client: OkHttpClient = OkHttpClient()
    var shrinkCover: (ByteArray) -> ByteArray? = { null }

    val sync: TrackMetadataSync
        get() =
            TrackMetadataSync(
                trackers = listOf(aniList, comicK, mangaBaka),
                library = library,
                tracking = tracking,
                custom = custom,
                client = client,
                settings = { settings },
                shrinkCover = { bytes -> shrinkCover(bytes) },
            )

    init {
        val queries = database.libraryQueries

        queries.insertWork(
            source_id = key.sourceId,
            path = key.path,
            title = "Blue Period",
            kind = MediaKind.MANGA.name,
            favorite = isFavorite,
            artist = null,
            author = "Mori",
            description = "From the source",
            status = 1L,
            thumbnail_url = null,
            date_added = 0L,
            chapter_flags = 0L,
            viewer_flags = 0L,
        )

        val workId = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOne().id

        queries.insertWorkGenre(work_id = workId, position = 0L, name = "Drama")
    }

    suspend fun link(vararg trackers: MetadataTracker) {
        trackers.forEach { tracker ->
            tracking.saveTracking(key, Track(syncId = tracker.id, mediaId = tracker.id.toLong()).toRecord())
        }
    }

    fun prefer(tracker: MetadataTracker) {
        driver.execute(identifier = null, sql = "UPDATE work SET preferred_tracker = ${tracker.id}", parameters = 0)
    }

    suspend fun edits(): WorkCustomInfo? = custom.info(key = key)
}

internal suspend fun withMetadataFixture(
    scope: TestScope,
    isFavorite: Boolean = true,
    block: suspend MetadataSyncFixture.() -> Unit,
) {
    JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
        MetadataSyncFixture(scope = scope, driver = driver, isFavorite = isFavorite).block()
    }
}
