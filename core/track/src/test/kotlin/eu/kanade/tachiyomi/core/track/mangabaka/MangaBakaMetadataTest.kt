package eu.kanade.tachiyomi.core.track.mangabaka

import eu.kanade.tachiyomi.core.track.FakeTrackStore
import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackCredentials
import eu.kanade.tachiyomi.core.track.TrackTestClients
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.mangabaka.MangaBakaTestSupport.USER_AGENT
import eu.kanade.tachiyomi.core.track.mangabaka.MangaBakaTestSupport.json
import eu.kanade.tachiyomi.core.track.mangabaka.MangaBakaTestSupport.status
import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata.CoverCandidate
import eu.kanade.tachiyomi.core.track.metadata.TrackWorkMetadata.SeriesType
import eu.kanade.tachiyomi.core.track.metadata.WorkPublishingStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import mockwebserver3.SocketEffect
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.util.concurrent.TimeUnit
import kotlin.time.Duration.Companion.seconds

/** MangaBaka's series details and similar series, which are public, against recorded answers of its API. */
class MangaBakaMetadataTest {
    private val server = MockWebServer()

    private val dice = Track(syncId = TrackerIds.MANGABAKA, workId = 1L, mediaId = 1L, title = "DICE")

    private val harbor = Track(syncId = TrackerIds.MANGABAKA, workId = 2L, mediaId = SERIES_ID, title = "Harbor")

    @BeforeEach
    fun setUp() {
        server.start()
    }

    @AfterEach
    fun tearDown() {
        server.close()
    }

    private fun service(
        options: MangaBakaMetadataOptions = MangaBakaMetadataOptions(),
        store: FakeTrackStore = FakeTrackStore(),
    ): MangaBaka =
        MangaBaka(
            credentials = TrackCredentials(store),
            client = TrackTestClients.client(),
            userAgent = USER_AGENT,
            endpoints =
                MangaBakaEndpoints(
                    apiUrl = server.url("/").toString(),
                    oauthUrl = server.url("/auth/oauth2").toString(),
                ),
            clock = MangaBakaTestSupport.clock,
            metadataOptions = { options },
        )

    private fun takeRequest(): RecordedRequest = checkNotNull(server.takeRequest(timeout = 1, unit = TimeUnit.SECONDS))

    @Test
    fun `the details of the real series are read without an account`() =
        runTest {
            server.enqueue(json("series_1_full.json"))
            server.enqueue(json("genres.json"))

            val metadata =
                service(MangaBakaMetadataOptions(coverMode = MangaBakaMetadataOptions.COVER_DEFAULT))
                    .metadata(dice)

            assertEquals(1L, metadata.remoteId)
            assertEquals("DICE", metadata.title)
            assertEquals("Hyun-Seok Yun", metadata.authors)
            assertEquals("Hyun-Seok Yun", metadata.artists)
            assertEquals(WorkPublishingStatus.COMPLETED, metadata.status)
            assertEquals(SeriesType.MANHWA, metadata.seriesType)
            val description = checkNotNull(metadata.description)

            assertTrue(description.startsWith("Whether it's appearance, grades"))
            assertTrue(description.endsWith("(Source: WEBTOON)"))
            assertEquals(
                CoverCandidate(
                    url = "https://images.mangabaka.dev/0/f/5/2/4/2/1/4/0904/4a7d/8373/608fb67c1b53",
                    width = 580,
                    height = 838,
                ),
                metadata.covers.single(),
            )
            assertEquals(metadata.covers.single().url, metadata.coverUrl)
            assertTrue(metadata.warnings.isEmpty())

            val tags = checkNotNull(metadata.tags)

            // The genres with their labels first, then the tags of the tree without the spoilers.
            assertEquals(listOf("Action", "Drama", "Psychological"), tags.take(3))
            assertTrue("Slice of Life" in tags)
            assertTrue("Beautiful Female Lead" in tags)
            assertFalse("Swordplay" in tags)
            assertFalse("Death Game" in tags)

            val alternatives = checkNotNull(metadata.alternativeTitles)

            assertTrue("다이스" in alternatives)
            assertTrue("DADO : El cubo que cambia todo" in alternatives)
            assertFalse("DICE" in alternatives)

            val series = takeRequest()

            assertEquals("/v1/series/1", series.url.encodedPath)
            assertNull(series.headers["Authorization"])
            assertEquals(USER_AGENT, series.headers["User-Agent"])
            assertEquals("/v1/genres", takeRequest().url.encodedPath)
            assertEquals(2, server.requestCount)
        }

    @Test
    fun `the details never carry the token, even when logged in, as in J2K`() =
        runTest {
            server.enqueue(json("series_1_full.json"))
            server.enqueue(json("images_5307.json"))
            server.enqueue(json("genres.json"))

            service(store = MangaBakaTestSupport.loggedInStore()).metadata(dice)

            repeat(times = 3) { assertNull(takeRequest().headers["Authorization"]) }
        }

    @Test
    fun `the title follows the chosen languages`() =
        runTest {
            server.enqueue(json("series_1_full.json"))

            val options =
                MangaBakaMetadataOptions(
                    titleLanguages = listOf("fr", MangaBakaMetadataOptions.TITLE_NATIVE),
                    coverMode = MangaBakaMetadataOptions.COVER_DEFAULT,
                    tagCategories = setOf("Themes"),
                )
            val metadata = service(options).metadata(dice)

            assertEquals("다이스", metadata.title)
            assertTrue("DICE" in checkNotNull(metadata.alternativeTitles))
        }

    @Test
    fun `tags keep only the chosen groups and hide spoilers and explicit ones as asked`() =
        runTest {
            server.enqueue(json("series_tags.json"))
            server.enqueue(json("genres.json"))

            val options =
                MangaBakaMetadataOptions(
                    coverMode = MangaBakaMetadataOptions.COVER_DEFAULT,
                    isHidingExplicitTags = true,
                )
            val metadata = service(options).metadata(harbor)

            // An unknown genre slug is made readable; a tag without a group is its own group.
            assertEquals(listOf("Drama", "Slow Burn", "Mystery", "Seinen", "Lighthouse"), metadata.tags)

            server.enqueue(json("series_tags.json"))

            val themesOnly =
                service(options.copy(tagCategories = setOf("Themes"), isHidingSpoilerTags = false)).metadata(harbor)

            assertEquals(listOf("Mystery"), themesOnly.tags)

            server.enqueue(json("series_tags.json"))
            server.enqueue(json("genres.json"))

            val everything =
                service(options.copy(isHidingSpoilerTags = false, isHidingExplicitTags = false)).metadata(harbor)

            assertEquals(
                listOf("Drama", "Slow Burn", "Mystery", "Amnesia", "Nudity", "Seinen", "Lighthouse"),
                everything.tags,
            )
        }

    @Test
    fun `the series' own fields are cleaned up`() =
        runTest {
            server.enqueue(json("series_tags.json"))
            server.enqueue(json("genres.json"))

            val metadata =
                service(MangaBakaMetadataOptions(coverMode = MangaBakaMetadataOptions.COVER_DEFAULT)).metadata(harbor)

            assertEquals("Moonlit Harbor", metadata.title)
            assertEquals("A lighthouse keeper finds a girl washed ashore.", metadata.description)
            assertEquals("Aoi Tanaka, Ren Sato", metadata.authors)
            assertEquals("Ren Sato", metadata.artists)
            assertEquals(WorkPublishingStatus.ON_HIATUS, metadata.status)
            assertEquals(SeriesType.MANGA, metadata.seriesType)
            assertEquals(
                listOf("月明かりの港", "Tsukiakari no Minato", "Harbor in the Moonlight"),
                metadata.alternativeTitles,
            )
            // A raw cover without its size.
            assertEquals(CoverCandidate(url = "https://images.mangabaka.dev/4/2/4/2/raw"), metadata.covers.single())
        }

    @Test
    fun `a series with only the flat tags and few fields`() =
        runTest {
            server.enqueue(json("series_flat_tags.json"))

            val metadata =
                service(MangaBakaMetadataOptions(coverMode = MangaBakaMetadataOptions.COVER_DEFAULT)).metadata(harbor)

            assertEquals("Flat Tags", metadata.title)
            assertEquals("https://cdn.mangabaka.dev/imgproxy/plain/x350@1/777", metadata.coverUrl)
            assertNull(metadata.description)
            assertNull(metadata.authors)
            assertNull(metadata.artists)
            // An upcoming series tells nothing, a novel isn't a series type.
            assertNull(metadata.status)
            assertNull(metadata.seriesType)
            assertNull(metadata.alternativeTitles)
            assertEquals(listOf("Isekai", "Magic", "isekai"), metadata.tags)

            // The flat tags don't say their group, so none are kept when groups are chosen.
            server.enqueue(json("series_flat_tags.json"))

            val grouped =
                service(
                    MangaBakaMetadataOptions(
                        coverMode = MangaBakaMetadataOptions.COVER_DEFAULT,
                        tagCategories = setOf("Themes"),
                    ),
                ).metadata(harbor)

            assertNull(grouped.tags)
            assertEquals(2, server.requestCount)
        }

    @Test
    fun `the latest cover is the highest numbered extra cover, with its size`() =
        runTest {
            server.enqueue(json("series_tags.json"))
            server.enqueue(json("images_page_1.json"))
            server.enqueue(json("images_page_2.json"))
            server.enqueue(json("genres.json"))

            val metadata = service().metadata(harbor)

            val latest = metadata.covers.first()

            assertEquals("https://images.mangabaka.dev/covers/4", latest.url)
            assertEquals(720 to 1024, latest.width to latest.height)
            assertEquals("4", latest.index)
            // The cover of the series stays as the other choice.
            assertEquals(2, metadata.covers.size)

            takeRequest()
            val first = takeRequest()

            assertEquals("/v1/series/$SERIES_ID/images", first.url.encodedPath)
            assertEquals("50", first.url.queryParameter("limit"))
            assertEquals("2", takeRequest().url.queryParameter("page"))
        }

    @Test
    fun `the cover languages are tried in order, the original one by its name`() =
        runTest {
            server.enqueue(json("series_tags.json"))
            server.enqueue(json("images_page_1.json"))
            server.enqueue(json("images_page_2.json"))

            val options =
                MangaBakaMetadataOptions(
                    coverMode = MangaBakaMetadataOptions.COVER_FIRST,
                    coverLanguages = listOf("de", MangaBakaMetadataOptions.LANGUAGE_ORIGINAL),
                    tagCategories = setOf("Themes"),
                )

            // The series is Japanese: of the Japanese covers, number 4 is the only one.
            assertEquals("https://images.mangabaka.dev/covers/4", service(options).metadata(harbor).coverUrl)
        }

    @Test
    fun `a next page on another host is not followed`() =
        runTest {
            server.enqueue(json("series_tags.json"))
            server.enqueue(json("images_foreign_next.json"))
            server.enqueue(json("genres.json"))

            val metadata = service().metadata(harbor)

            assertEquals("https://images.mangabaka.dev/covers/1", metadata.coverUrl)
            assertEquals(3, server.requestCount)
            takeRequest()
            takeRequest()
            assertEquals("/v1/genres", takeRequest().url.encodedPath)
        }

    @Test
    fun `covers that can't be had leave the series cover and a warning`() =
        runTest {
            server.enqueue(json("series_tags.json"))
            server.enqueue(status(HTTP_SERVER_ERROR))
            server.enqueue(status(HTTP_SERVER_ERROR))

            val metadata = service().metadata(harbor)

            assertEquals("https://images.mangabaka.dev/4/2/4/2/raw", metadata.coverUrl)
            assertEquals(listOf("covers: Tracker ${TrackerIds.MANGABAKA} answered HTTP 500"), metadata.warnings)
            // Genres without their labels are shown by their slugs.
            assertEquals(listOf("Drama", "Slow Burn"), checkNotNull(metadata.tags).take(2))
        }

    @Test
    fun `a series without extra covers keeps its own`() =
        runTest {
            server.enqueue(json("series_tags.json"))
            server.enqueue(status(HTTP_NOT_FOUND))
            server.enqueue(json("genres.json"))

            val metadata = service().metadata(harbor)

            assertEquals("https://images.mangabaka.dev/4/2/4/2/raw", metadata.coverUrl)
            assertTrue(metadata.warnings.isEmpty())
        }

    @Test
    fun `the genre labels are asked for once`() =
        runTest {
            val options = MangaBakaMetadataOptions(coverMode = MangaBakaMetadataOptions.COVER_DEFAULT)
            val service = service(options)

            server.enqueue(json("series_tags.json"))
            server.enqueue(json("genres.json"))
            server.enqueue(json("series_tags.json"))

            service.metadata(harbor)
            service.metadata(harbor)

            assertEquals(3, server.requestCount)
        }

    @Test
    fun `a series MangaBaka doesn't have is NotFound`() {
        server.enqueue(status(HTTP_NOT_FOUND))

        val error = assertThrows<TrackerException.NotFound> { runTest { service().metadata(harbor) } }

        assertEquals(TrackerIds.MANGABAKA, error.syncId)
    }

    @Test
    fun `a refused request is Unauthorized and other failures are Http`() {
        server.enqueue(status(HTTP_UNAUTHORIZED))
        server.enqueue(status(HTTP_SERVER_ERROR))

        assertThrows<TrackerException.Unauthorized> { runTest { service().metadata(harbor) } }
        val error = assertThrows<TrackerException.Http> { runTest { service().recommendations(harbor) } }

        assertEquals(HTTP_SERVER_ERROR, error.code)
    }

    @Test
    fun `a malformed body is InvalidResponse`() {
        server.enqueue(json("malformed.txt"))
        server.enqueue(json("malformed.txt"))

        assertThrows<TrackerException.InvalidResponse> { runTest { service().metadata(harbor) } }
        assertThrows<TrackerException.InvalidResponse> { runTest { service().recommendations(harbor) } }
    }

    @Test
    fun `similar series are recommended without an account, skipping entries that can't be read`() =
        runTest {
            server.enqueue(json("similar_1.json"))

            val recommendations = service().recommendations(dice)

            assertEquals(listOf(SIMILAR_ID, 13L), recommendations.map { it.track.mediaId })

            val academy = recommendations.first()

            assertEquals("The Extra's Academy Survival Guide", academy.track.title)
            assertEquals("https://mangabaka.org/$SIMILAR_ID", academy.track.trackingUrl)
            assertEquals(TrackerIds.MANGABAKA, academy.track.syncId)
            assertEquals("https://cdn.mangabaka.dev/imgproxy/plain/x250@1/5/3/0/7/academy", academy.coverUrl)
            assertEquals("releasing", academy.publishingStatus)
            assertEquals("Noblesse", recommendations[1].track.title)

            val request = takeRequest()

            assertEquals("/v1/series/1/similar", request.url.encodedPath)
            assertEquals("24", request.url.queryParameter("limit"))
            assertNull(request.headers["Authorization"])
        }

    @Test
    fun `recommendations don't carry the token when logged in either`() =
        runTest {
            server.enqueue(json("similar_1.json"))

            service(store = MangaBakaTestSupport.loggedInStore()).recommendations(dice)

            assertNull(takeRequest().headers["Authorization"])
        }

    @Test
    fun `MangaBaka offers details and recommendations without an account`() {
        val service = service()

        assertTrue(service.supportsMetadata)
        assertTrue(service.supportsAnonymousMetadata)
        assertTrue(service.supportsRecommendations)
        assertFalse(service.isLogged)
    }

    @Test
    fun `cancelling the coroutine cancels the details request`() =
        runTest(timeout = 5.seconds) {
            server.enqueue(MockResponse.Builder().onResponseStart(SocketEffect.Stall).build())
            val metadata = async(start = CoroutineStart.UNDISPATCHED) { service().metadata(harbor) }

            checkNotNull(server.takeRequest(timeout = 2, unit = TimeUnit.SECONDS))
            metadata.cancel()
            metadata.join()

            assertTrue(metadata.isCancelled)
            assertThrows<CancellationException> { runBlocking { metadata.await() } }
        }

    @Test
    fun `cancelling while the covers load is not taken for a failure`() =
        runTest(timeout = 5.seconds) {
            server.enqueue(json("series_tags.json"))
            server.enqueue(MockResponse.Builder().onResponseStart(SocketEffect.Stall).build())
            // On another dispatcher, so it goes on to the covers while the test waits for their request.
            @Suppress("InjectDispatcher") // A test: the real threads are the point, there is nothing to inject into.
            val metadata = async(Dispatchers.Default) { service().metadata(harbor) }

            takeRequest()
            checkNotNull(server.takeRequest(timeout = 2, unit = TimeUnit.SECONDS))
            metadata.cancel()
            metadata.join()

            assertTrue(metadata.isCancelled)
            assertThrows<CancellationException> { runBlocking { metadata.await() } }
            // Had the cancelled request been taken for covers that can't be had, the genres would be asked for next.
            assertEquals(2, server.requestCount)
        }

    @Test
    fun `cancelling the coroutine cancels the recommendations request`() =
        runTest(timeout = 5.seconds) {
            server.enqueue(MockResponse.Builder().onResponseStart(SocketEffect.Stall).build())
            val recommendations = async(start = CoroutineStart.UNDISPATCHED) { service().recommendations(dice) }

            checkNotNull(server.takeRequest(timeout = 2, unit = TimeUnit.SECONDS))
            recommendations.cancel()
            recommendations.join()

            assertTrue(recommendations.isCancelled)
        }

    private companion object {
        const val SERIES_ID = 4242L
        const val SIMILAR_ID = 5307L
        const val HTTP_UNAUTHORIZED = 401
        const val HTTP_NOT_FOUND = 404
        const val HTTP_SERVER_ERROR = 500
    }
}
