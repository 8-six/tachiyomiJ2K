package eu.kanade.tachiyomi.core.track.suggest

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.TrackingRecord
import eu.kanade.tachiyomi.core.data.TrackingRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackRelation
import eu.kanade.tachiyomi.core.track.TrackSearch
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

@OptIn(ExperimentalCoroutinesApi::class)
class TrackSuggestionsRepositoryTest {
    @TempDir
    lateinit var directory: Path

    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema)

    private val database = TachiDatabase(driver)

    private val key = WorkKey(sourceId = 1L, path = "/solo")

    private val work = TrackSuggestionWork(key = key, titles = listOf("Solo Leveling"))

    private val anilist = SuggestionTracker(id = 2, supportsRelations = true, supportsAnonymousMetadata = true)

    private val mangaUpdates = SuggestionTracker(id = 7)

    private val mangaBaka = SuggestionTracker(id = 11, supportsRelations = true, supportsAnonymousMetadata = true)

    private val services = listOf(anilist, mangaUpdates, mangaBaka)

    init {
        database.libraryQueries.insertWork(
            source_id = key.sourceId,
            path = key.path,
            title = "Solo Leveling",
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
    }

    private val io = UnconfinedTestDispatcher()

    private val tracking = TrackingRepository(database, io)

    @AfterEach
    fun tearDown() {
        driver.close()
    }

    private fun repository(): TrackSuggestionsRepository =
        TrackSuggestionsRepository(
            services = services,
            tracking = tracking,
            cache = TrackSuggestionsCache(directory),
            ioDispatcher = io,
        )

    private suspend fun track(
        tracker: SuggestionTracker,
        mediaId: Long,
    ) {
        tracking.saveTracking(key, TrackingRecord(syncId = tracker.id, libraryId = 0L, mediaId = mediaId))
    }

    private fun search(
        title: String,
        syncId: Int,
        mediaId: Long = 0,
    ) = TrackSearch(track = Track(syncId = syncId, mediaId = mediaId, title = title))

    @Test
    fun `a tracked tracker is asked once, then its answer comes from memory and from disk`() =
        runTest {
            track(mangaUpdates, mediaId = 42)
            mangaUpdates.recommended = listOf(search("Tower of God", 7), search("Solo Leveling", 7))

            val repository = repository()
            val first = repository.recommendations(work, syncId = 7, isNetworkAllowed = true)
            val again = repository.recommendations(work, syncId = 7, isNetworkAllowed = true)
            val afterRestart = repository().recommendations(work, syncId = 7, isNetworkAllowed = false)

            assertEquals(listOf("Tower of God"), first?.map { it.title })
            assertEquals(first, again)
            assertEquals(first, afterRestart)
            assertEquals(listOf(42L), mangaUpdates.recommendationCalls.map { it.mediaId })
        }

    @Test
    fun `offline, nothing cached reads as nothing to show`() =
        runTest {
            track(mangaUpdates, mediaId = 42)

            assertNull(repository().recommendations(work, syncId = 7, isNetworkAllowed = false))
            assertNull(repository().relations(work, isNetworkAllowed = false))
            assertTrue(mangaUpdates.recommendationCalls.isEmpty())
        }

    @Test
    fun `a failure is not cached, so the tracker is asked again`() =
        runTest {
            track(mangaUpdates, mediaId = 42)
            mangaUpdates.isFailing = true

            val repository = repository()

            assertNull(repository.recommendations(work, syncId = 7, isNetworkAllowed = true))

            mangaUpdates.isFailing = false
            mangaUpdates.recommended = listOf(search("Tower of God", 7))

            assertEquals(listOf("Tower of God"), repository.recommendations(work, 7, true)?.map { it.title })
            assertEquals(2, mangaUpdates.recommendationCalls.size)
        }

    @Test
    fun `an account-less tracker is used only on an exact title match, searched once`() =
        runTest {
            anilist.searched = listOf(search("Solo Leveling: Ragnarok", 2, 1), search("SOLO LEVELING", 2, 105_398))
            anilist.recommended = listOf(search("Omniscient Reader", 2))
            mangaBaka.searched = listOf(search("Solo Leveling Gaiden", 11, 9))

            val repository = repository()
            val recommenders = repository.recommenders(work, isNetworkAllowed = true)
            val found = repository.recommendations(work, syncId = 2, isNetworkAllowed = true)

            assertEquals(listOf(2), recommenders.map { it.id })
            assertEquals(listOf("Omniscient Reader"), found?.map { it.title })
            assertEquals(listOf(105_398L), anilist.recommendationCalls.map { it.mediaId })
            assertEquals(listOf("Solo Leveling"), anilist.searchCalls)
            assertEquals(listOf("Solo Leveling"), mangaBaka.searchCalls)
        }

    @Test
    fun `a local work is never searched on the trackers`() =
        runTest {
            anilist.searched = listOf(search("Solo Leveling", 2, 1))

            val recommenders = repository().recommenders(work.copy(isLocal = true), isNetworkAllowed = true)

            assertTrue(recommenders.isEmpty())
            assertTrue(anilist.searchCalls.isEmpty())
        }

    @Test
    fun `offline, the trackers with a cached answer still get a row`() =
        runTest {
            anilist.searched = listOf(search("Solo Leveling", 2, 1))
            anilist.recommended = listOf(search("Omniscient Reader", 2))
            repository().recommendations(work, syncId = 2, isNetworkAllowed = true)

            val recommenders = repository().recommenders(work, isNetworkAllowed = false)

            assertEquals(listOf(2), recommenders.map { it.id })
        }

    @Test
    fun `the details row takes from each tracker in turn, in the trackers' order`() =
        runTest {
            track(mangaBaka, mediaId = 5)
            track(mangaUpdates, mediaId = 42)
            mangaBaka.recommended = listOf(search("A", 11), search("B", 11))
            mangaUpdates.recommended = listOf(search("C", 7), search("a", 7))

            val row = repository().allRecommendations(work, isNetworkAllowed = true)

            assertEquals(listOf("C", "A", "B"), row?.map { it.title })
        }

    @Test
    fun `relations merge both trackers and are cached once both answered`() =
        runTest {
            track(anilist, mediaId = 105_398)
            track(mangaBaka, mediaId = 5)
            anilist.related = listOf(TrackRelation(syncId = 2, kind = "SEQUEL", title = "Ragnarok"))
            mangaBaka.related = listOf(TrackRelation(syncId = 11, kind = "prequel", title = "Origin"))

            val relations = repository().relations(work, isNetworkAllowed = true)
            val cached = repository().relations(work, isNetworkAllowed = false)

            assertEquals(
                listOf("prequel" to "Origin", "sequel" to "Ragnarok"),
                relations?.map { it.relation to it.title },
            )
            assertEquals(relations, cached)
            assertEquals(1, anilist.relationCalls.size)
        }

    @Test
    fun `relations that partly failed show but are asked again`() =
        runTest {
            track(anilist, mediaId = 105_398)
            track(mangaBaka, mediaId = 5)
            anilist.related = listOf(TrackRelation(syncId = 2, kind = "SEQUEL", title = "Ragnarok"))
            mangaBaka.isFailing = true

            val repository = repository()
            val partial = repository.relations(work, isNetworkAllowed = true)

            mangaBaka.isFailing = false
            repository.relations(work, isNetworkAllowed = true)

            assertEquals(listOf("Ragnarok"), partial?.map { it.title })
            assertEquals(2, anilist.relationCalls.size)
        }

    @Test
    fun `relations are null when every tracker failed, and a track without a media id is not asked`() =
        runTest {
            track(anilist, mediaId = 105_398)
            track(mangaBaka, mediaId = 0)
            anilist.isFailing = true

            assertNull(repository().relations(work, isNetworkAllowed = true))
            assertTrue(mangaBaka.relationCalls.isEmpty())
        }
}
