package eu.kanade.tachiyomi.core.track.kitsu

import eu.kanade.tachiyomi.core.track.FakeTrackStore
import eu.kanade.tachiyomi.core.track.NewTrackInfo
import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackCredentials
import eu.kanade.tachiyomi.core.track.TrackPreferenceKeys
import eu.kanade.tachiyomi.core.track.TrackTestClients
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.oauth.OAuthClient
import eu.kanade.tachiyomi.core.track.withNewTrackInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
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
import java.io.InterruptedIOException
import java.net.URLDecoder
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit

class KitsuTest {
    private val server = MockWebServer()

    private val store = FakeTrackStore()

    private lateinit var kitsu: Kitsu

    @BeforeEach
    fun setUp() {
        server.start()
        kitsu = kitsu(OAuthClient(clientId = "test-client", clientSecret = "test-secret"))
    }

    @AfterEach
    fun tearDown() {
        server.close()
    }

    @Test
    fun `login exchanges the password for a token and keeps the user id`() =
        runTest {
            enqueue(token("oauth_token.json"))
            enqueue(fixture("users_self.json"))

            kitsu.login(username = "reader@example.com", password = "fake-password")

            val login = server.takeRequest()
            val form = login.form()

            assertEquals("POST", login.method)
            assertEquals("/api/oauth/token", login.url.encodedPath)
            assertEquals("password", form["grant_type"])
            assertEquals("reader@example.com", form["username"])
            assertEquals("fake-password", form["password"])
            assertEquals("test-client", form["client_id"])
            assertEquals("test-secret", form["client_secret"])
            assertNull(login.headers["Authorization"])

            val user = server.takeRequest()

            assertEquals("/api/edge/users?filter[self]=true", user.target)
            assertEquals("Bearer fake-token", user.headers["Authorization"])
            assertEquals("application/vnd.api+json", user.headers["Accept"])
            assertTrue(kitsu.isLogged)
            assertEquals("reader@example.com", kitsu.username)
            assertEquals("424242", store.values[TrackPreferenceKeys.password(TrackerIds.KITSU)])
            assertTrue("fake-token" in store.values.getValue(TrackPreferenceKeys.token(TrackerIds.KITSU)))
        }

    @Test
    fun `the token is stored with J2K's field names`() =
        runTest {
            enqueue(token("oauth_token.json"))
            enqueue(fixture("users_self.json"))

            kitsu.login(username = "reader", password = "fake-password")

            val stored = Json.parseToJsonElement(store.values.getValue(TrackPreferenceKeys.token(TrackerIds.KITSU)))

            assertEquals(
                setOf("access_token", "token_type", "created_at", "expires_in", "refresh_token"),
                stored.jsonObject.keys,
            )
        }

    @Test
    fun `login without client credentials is not configured and sends nothing`() =
        runTest {
            val unconfigured = kitsu(OAuthClient(clientId = "test-client", clientSecret = ""))

            assertThrows<TrackerException.NotConfigured> {
                unconfigured.login(username = "reader", password = "fake-password")
            }

            assertEquals(0, server.requestCount)
        }

    @Test
    fun `a refused login logs out`() =
        runTest {
            loggedIn()
            server.enqueue(
                MockResponse
                    .Builder()
                    .code(HTTP_UNAUTHORIZED)
                    .body("""{"error":"invalid_grant"}""")
                    .build(),
            )

            val error =
                assertThrows<TrackerException.Unauthorized> {
                    kitsu.login(username = "reader", password = "fake-password")
                }

            assertFalse(kitsu.isLogged)
            assertTrue(store.values.values.none { "fake-token" in it })
            assertFalse("fake-password" in error.message.orEmpty())
        }

    @Test
    fun `a login whose user lookup fails logs out and forgets the token`() =
        runTest {
            enqueue(token("oauth_token.json"))
            server.enqueue(MockResponse.Builder().code(HTTP_SERVER_ERROR).build())

            assertThrows<TrackerException.Http> { kitsu.login(username = "reader", password = "fake-password") }

            assertFalse(kitsu.isLogged)
            assertTrue(store.values.values.none { "fake-token" in it })
        }

    @Test
    fun `an expired token is refreshed before the call`() =
        runTest {
            loggedIn(createdAt = 0L)
            enqueue(token("oauth_token_refreshed.json"))
            enqueue(fixture("library_entry.json"))

            kitsu.refresh(boundTrack())

            val refresh = server.takeRequest()
            val form = refresh.form()

            assertEquals("/api/oauth/token", refresh.url.encodedPath)
            assertEquals("refresh_token", form["grant_type"])
            assertEquals("fake-refresh-token", form["refresh_token"])
            assertEquals("test-client", form["client_id"])
            assertEquals("test-secret", form["client_secret"])
            assertEquals("Bearer fake-refreshed-token", server.takeRequest().headers["Authorization"])
            assertTrue("fake-refreshed-token" in store.values.getValue(TrackPreferenceKeys.token(TrackerIds.KITSU)))
        }

    @Test
    fun `a refused refresh goes on with the old token`() =
        runTest {
            loggedIn(createdAt = 0L)
            server.enqueue(MockResponse.Builder().code(HTTP_UNAUTHORIZED).build())
            enqueue(fixture("library_entry.json"))

            kitsu.refresh(boundTrack())

            server.takeRequest()
            assertEquals("Bearer fake-token", server.takeRequest().headers["Authorization"])
        }

    @Test
    fun `a 401 is unauthorized`() =
        runTest {
            loggedIn()
            server.enqueue(MockResponse.Builder().code(HTTP_UNAUTHORIZED).build())

            assertThrows<TrackerException.Unauthorized> { kitsu.refresh(boundTrack()) }
        }

    @Test
    fun `a call without a token is unauthorized and sends nothing`() =
        runTest {
            assertThrows<TrackerException.Unauthorized> { kitsu.search("Solo Leveling") }
            assertEquals(0, server.requestCount)
        }

    @Test
    fun `a server that never answers times out`() =
        runTest {
            loggedIn()
            server.enqueue(MockResponse.Builder().onResponseStart(SocketEffect.Stall).build())

            assertThrows<InterruptedIOException> { kitsu.refresh(boundTrack()) }
        }

    @Test
    fun `cancelling the coroutine cancels the call`() =
        runBlocking<Unit> {
            loggedIn()
            server.enqueue(MockResponse.Builder().onResponseStart(SocketEffect.Stall).build())

            withTimeout(CANCEL_TIMEOUT_MILLIS) {
                val refresh = async(start = CoroutineStart.UNDISPATCHED) { kitsu.refresh(boundTrack()) }

                server.takeRequest(CANCEL_TIMEOUT_MILLIS, TimeUnit.MILLISECONDS)
                refresh.cancelAndJoin()

                assertTrue(refresh.isCancelled)
                assertThrows<CancellationException> { runBlocking { refresh.await() } }
            }
        }

    @Test
    fun `search asks Algolia for manga with Kitsu's key`() =
        runTest {
            loggedIn()
            enqueue(fixture("algolia_key.json"))
            enqueue(fixture("algolia_search.json"))

            val results = kitsu.search("Solo Leveling")

            val key = server.takeRequest()

            assertEquals("/api/edge/algolia-keys/media/", key.url.encodedPath)
            assertEquals("Bearer fake-token", key.headers["Authorization"])

            val search = server.takeRequest()

            assertEquals("POST", search.method)
            assertEquals("/1/indexes/production_media/query/", search.url.encodedPath)
            assertEquals("AWQO5J657S", search.headers["X-Algolia-Application-Id"])
            assertEquals("fake-algolia-key", search.headers["X-Algolia-API-Key"])
            assertNull(search.headers["Authorization"])
            assertEquals(
                "query=Solo+Leveling" +
                    "&facetFilters=%5B%22kind%3Amanga%22%5D&attributesToRetrieve=%5B%22synopsis%22%2C" +
                    "%22canonicalTitle%22%2C%22chapterCount%22%2C%22posterImage%22%2C%22startDate%22%2C" +
                    "%22subtype%22%2C%22endDate%22%2C%20%22id%22%5D",
                search.algoliaParams(),
            )
            assertEquals(listOf(55_193L, 61_241L), results.map { it.track.mediaId })

            val first = results.first()

            assertEquals(TrackerIds.KITSU, first.track.syncId)
            assertEquals("Solo Leveling", first.track.title)
            assertEquals(201, first.track.totalChapters)
            assertEquals("https://kitsu.io/manga/55193", first.track.trackingUrl)
            assertEquals("https://media.kitsu.app/manga/55193/poster_image/original-1.jpg", first.coverUrl)
            assertEquals("Finished", first.publishingStatus)
            assertEquals("manhwa", first.publishingType)
            assertEquals(localDate(epochSecond = 1_520_812_800L), first.startDate)

            val ongoing = results[1]

            assertEquals("Publishing", ongoing.publishingStatus)
            assertEquals("", ongoing.coverUrl)
            assertEquals("", ongoing.summary)
            assertEquals(0, ongoing.track.totalChapters)
        }

    @Test
    fun `a novel search filters on the novel subtype`() =
        runTest {
            loggedIn()
            enqueue(fixture("algolia_key.json"))
            enqueue(fixture("algolia_search.json"))

            val results = kitsu.search(query = "Solo Leveling & Co", novel = true)

            server.takeRequest()

            val params =
                server
                    .takeRequest()
                    .algoliaParams()

            assertEquals("query=Solo+Leveling+%26+Co" + KitsuApi.ALGOLIA_NOVEL_FILTER, params)
            assertTrue(
                """facetFilters=["kind:manga","subtype:novel"]""" in URLDecoder.decode(params, Charsets.UTF_8),
            )
            assertEquals(listOf(41_023L), results.map { it.track.mediaId })
            assertEquals("novel", results.single().publishingType)
        }

    @Test
    fun `bind takes the entry already in the user's list and updates it`() =
        runTest {
            loggedIn()
            enqueue(fixture("library_entry.json"))
            enqueue(fixture("library_entry_updated.json"))

            val track = Track(syncId = TrackerIds.KITSU, workId = 7, mediaId = 70_681, title = "The Extra's Academy")
            val bound = kitsu.bind(track)

            val find = server.takeRequest()

            assertEquals("GET", find.method)
            assertEquals("/api/edge/library-entries", find.url.encodedPath)
            assertEquals("70681", find.url.queryParameter("filter[manga_id]"))
            assertEquals("424242", find.url.queryParameter("filter[user_id]"))
            assertEquals("manga", find.url.queryParameter("include"))

            val update = server.takeRequest()
            val data = update.json().getValue("data").jsonObject
            val attributes = data.getValue("attributes").jsonObject

            assertEquals("PATCH", update.method)
            assertEquals("/api/edge/library-entries/98765432", update.url.encodedPath)
            assertEquals(98_765_432L, data.getValue("id").jsonPrimitive.long)
            assertEquals("on_hold", attributes.getValue("status").jsonPrimitive.content)
            assertEquals(JsonPrimitive(57), attributes.getValue("progress"))
            assertEquals(JsonPrimitive("14"), attributes.getValue("ratingTwenty"))
            assertEquals(JsonPrimitive("2024-01-15T00:00:00.000Z"), attributes.getValue("startedAt"))
            assertEquals(JsonPrimitive(true), attributes.getValue("private"))

            assertEquals(98_765_432L, bound.mediaId)
            assertEquals(98_765_432L, bound.libraryId)
            assertEquals(7L, bound.workId)
            assertEquals(Kitsu.ON_HOLD, bound.status)
            assertEquals(7f, bound.score)
            assertEquals(57f, bound.lastChapterRead)
            assertTrue(bound.isPrivate)
            assertEquals(localMillis(year = 2024, month = 1, day = 15), bound.startedReadingDate)
            assertEquals(localMillis(year = 2026, month = 12, day = 16), bound.finishedReadingDate)
        }

    @Test
    fun `bind adds a work that isn't in the user's list`() =
        runTest {
            loggedIn()
            enqueue(fixture("library_entry_empty.json"))
            enqueue(fixture("library_entry_created.json"))

            val track = Track(syncId = TrackerIds.KITSU, mediaId = 70_681, score = 9f)
            val info = NewTrackInfo(isAllRead = false, lastChapterRead = 3f, firstReadAt = 0L, lastReadAt = 0L)
            val bound = kitsu.bind(kitsu.withNewTrackInfo(track = track, info = info))

            server.takeRequest()

            val add = server.takeRequest()
            val data = add.json().getValue("data").jsonObject
            val attributes = data.getValue("attributes").jsonObject
            val relationships = data.getValue("relationships").jsonObject

            assertEquals("POST", add.method)
            assertEquals("/api/edge/library-entries", add.url.encodedPath)
            assertEquals("application/vnd.api+json; charset=utf-8", add.headers["Content-Type"])
            assertEquals("libraryEntries", data.getValue("type").jsonPrimitive.content)
            assertEquals("current", attributes.getValue("status").jsonPrimitive.content)
            assertEquals(JsonPrimitive(3), attributes.getValue("progress"))
            assertEquals(JsonPrimitive(false), attributes.getValue("private"))
            assertEquals(JsonPrimitive("424242"), relationships.relation("user").getValue("id"))
            assertEquals(JsonPrimitive("users"), relationships.relation("user").getValue("type"))
            assertEquals(JsonPrimitive(70_681), relationships.relation("media").getValue("id"))
            assertEquals(JsonPrimitive("manga"), relationships.relation("media").getValue("type"))

            assertEquals(98_765_433L, bound.mediaId)
            assertEquals(Kitsu.READING, bound.status)
            assertEquals(Kitsu.DEFAULT_SCORE, bound.score)
        }

    @Test
    fun `add keeps the status the library history gave`() =
        runTest {
            loggedIn()
            enqueue(fixture("library_entry_created.json"))

            val info = NewTrackInfo(isAllRead = false, lastChapterRead = 0f, firstReadAt = 0L, lastReadAt = 0L)
            val added = kitsu.add(kitsu.withNewTrackInfo(track = Track(syncId = TrackerIds.KITSU), info = info))

            val attributes = server.takeRequest().attributes()

            assertEquals(JsonPrimitive("planned"), attributes.getValue("status"))
            assertEquals(Kitsu.PLAN_TO_READ, added.status)
        }

    @Test
    fun `update completes a finished track and sends progress, score, dates and privacy`() =
        runTest {
            loggedIn()
            enqueue(fixture("library_entry_updated.json"))

            val started = localMillis(year = 2024, month = 1, day = 15)
            val track =
                boundTrack().copy(
                    status = Kitsu.READING,
                    score = 7.5f,
                    lastChapterRead = 120f,
                    totalChapters = 120,
                    startedReadingDate = started,
                    finishedReadingDate = 0L,
                    isPrivate = true,
                )

            val updated = kitsu.update(track)

            val update = server.takeRequest()
            val attributes = update.attributes()

            assertEquals("/api/edge/library-entries/98765432", update.url.encodedPath)
            assertEquals("application/vnd.api+json; charset=utf-8", update.headers["Content-Type"])
            assertEquals("completed", attributes.getValue("status").jsonPrimitive.content)
            assertEquals(JsonPrimitive(120), attributes.getValue("progress"))
            assertEquals(JsonPrimitive("15"), attributes.getValue("ratingTwenty"))
            assertEquals(JsonPrimitive("2024-01-15T00:00:00.000Z"), attributes.getValue("startedAt"))
            assertEquals(JsonNull, attributes.getValue("finishedAt"))
            assertEquals(JsonPrimitive(true), attributes.getValue("private"))

            assertEquals(Kitsu.COMPLETED, updated.status)
            assertEquals(started, updated.startedReadingDate)
            assertEquals(localMillis(year = 2026, month = 12, day = 16), updated.finishedReadingDate)
        }

    @Test
    fun `update caps progress at the chapter count, sends no rating unscored and starts a planned track`() =
        runTest {
            loggedIn()
            enqueue(fixture("library_entry_updated.json"))

            kitsu.update(
                boundTrack().copy(status = Kitsu.PLAN_TO_READ, score = 0f, lastChapterRead = 4f, totalChapters = 3),
                setToRead = true,
            )

            val attributes = server.takeRequest().attributes()

            assertEquals("current", attributes.getValue("status").jsonPrimitive.content)
            assertEquals(JsonPrimitive(3), attributes.getValue("progress"))
            assertEquals(JsonNull, attributes.getValue("ratingTwenty"))
        }

    @Test
    fun `refresh takes the user's progress and the chapter count`() =
        runTest {
            loggedIn()
            enqueue(fixture("library_entry.json"))

            val refreshed = kitsu.refresh(boundTrack().copy(title = "Local title", totalChapters = 0))

            val request = server.takeRequest()

            assertEquals("/api/edge/library-entries", request.url.encodedPath)
            assertEquals("98765432", request.url.queryParameter("filter[id]"))
            assertEquals("manga", request.url.queryParameter("include"))
            assertEquals(Kitsu.ON_HOLD, refreshed.status)
            assertEquals(57f, refreshed.lastChapterRead)
            assertEquals(7f, refreshed.score)
            assertEquals(120, refreshed.totalChapters)
            assertTrue(refreshed.isPrivate)
            assertEquals(0L, refreshed.finishedReadingDate)
            assertEquals("Local title", refreshed.title)
        }

    @Test
    fun `refresh of an entry that is gone is not found`() =
        runTest {
            loggedIn()
            enqueue(fixture("library_entry_empty.json"))

            assertThrows<TrackerException.NotFound> { kitsu.refresh(boundTrack()) }
        }

    @Test
    fun `remove deletes the library entry`() =
        runTest {
            loggedIn()
            server.enqueue(MockResponse.Builder().code(HTTP_NO_CONTENT).build())

            assertTrue(kitsu.removeFromService(boundTrack()))

            val delete = server.takeRequest()
            val data = delete.json().getValue("data").jsonObject

            assertEquals("DELETE", delete.method)
            assertEquals("/api/edge/library-entries/98765432", delete.url.encodedPath)
            assertEquals(JsonPrimitive(98_765_432), data.getValue("id"))
            assertEquals(JsonPrimitive("libraryEntries"), data.getValue("type"))
        }

    @Test
    fun `malformed JSON is an invalid response`() =
        runTest {
            loggedIn()
            server.enqueue(MockResponse.Builder().body("""{"data":[{"id":""").build())

            assertThrows<TrackerException.InvalidResponse> { kitsu.refresh(boundTrack()) }
        }

    @Test
    fun `an unknown status from Kitsu is an invalid response`() =
        runTest {
            loggedIn()
            enqueue(fixture("library_entry_unknown_status.json"))

            assertThrows<TrackerException.InvalidResponse> { kitsu.refresh(boundTrack()) }
        }

    @Test
    fun `logout forgets the credentials and the token`() =
        runTest {
            loggedIn()

            kitsu.logout()

            assertFalse(kitsu.isLogged)
            assertTrue(store.values.values.none { "fake-token" in it })
            assertThrows<TrackerException.Unauthorized> { kitsu.refresh(boundTrack()) }
            assertEquals(0, server.requestCount)
        }

    @Test
    fun `exception messages never carry the token or the password`() =
        runTest {
            loggedIn()
            server.enqueue(
                MockResponse
                    .Builder()
                    .code(HTTP_UNAUTHORIZED)
                    .body("fake-token")
                    .build(),
            )
            server.enqueue(
                MockResponse
                    .Builder()
                    .code(HTTP_SERVER_ERROR)
                    .body("fake-token")
                    .build(),
            )
            server.enqueue(MockResponse.Builder().body("fake-token").build())

            val errors =
                listOf(
                    assertThrows<TrackerException> { kitsu.refresh(boundTrack()) },
                    assertThrows<TrackerException> { kitsu.refresh(boundTrack()) },
                    assertThrows<TrackerException> { kitsu.refresh(boundTrack()) },
                )

            // The decoding cause of an invalid response quotes the body; that is TrackHttp's parseAs, not Kitsu.
            errors.forEach { error -> assertFalse("fake-token" in error.toString()) }
        }

    private fun kitsu(oauthClient: OAuthClient): Kitsu =
        Kitsu(
            credentials = TrackCredentials(store),
            client = TrackTestClients.client(),
            oauthClient = oauthClient,
            endpoints =
                KitsuEndpoints(
                    baseUrl = server.url("/api/edge/").toString(),
                    loginUrl = server.url("/api/oauth/token").toString(),
                    algoliaKeyUrl = server.url("/api/edge/algolia-keys/media/").toString(),
                    algoliaUrl = server.url("/1/indexes/production_media/query/").toString(),
                ),
        )

    private fun loggedIn(createdAt: Long = Instant.now().epochSecond) {
        store.putString(key = TrackPreferenceKeys.username(TrackerIds.KITSU), value = "reader")
        store.putString(key = TrackPreferenceKeys.password(TrackerIds.KITSU), value = "424242")
        store.putString(key = TrackPreferenceKeys.token(TrackerIds.KITSU), value = token("oauth_token.json", createdAt))
    }

    private fun boundTrack(): Track =
        Track(
            syncId = TrackerIds.KITSU,
            workId = 7,
            mediaId = 98_765_432,
            title = "The Extra's Academy Survival Guide",
            trackingUrl = "https://kitsu.io/manga/70681",
        )

    private fun enqueue(body: String) {
        server.enqueue(MockResponse.Builder().body(body).build())
    }

    private fun fixture(name: String): String = checkNotNull(javaClass.getResource("/trackers/kitsu/$name")).readText()

    private fun token(
        name: String,
        createdAt: Long = Instant.now().epochSecond,
    ): String = fixture(name).replace(oldValue = "{{CREATED_AT}}", newValue = createdAt.toString())

    private fun RecordedRequest.form(): Map<String, String> =
        body
            ?.utf8()
            .orEmpty()
            .split('&')
            .associate { pair ->
                URLDecoder.decode(pair.substringBefore('='), Charsets.UTF_8) to
                    URLDecoder.decode(pair.substringAfter('='), Charsets.UTF_8)
            }

    private fun RecordedRequest.json(): JsonObject = Json.parseToJsonElement(body?.utf8().orEmpty()).jsonObject

    private fun RecordedRequest.algoliaParams(): String = json().getValue("params").jsonPrimitive.content

    private fun RecordedRequest.attributes(): JsonObject =
        json()
            .getValue("data")
            .jsonObject
            .getValue("attributes")
            .jsonObject

    private fun JsonObject.relation(name: String): JsonObject = getValue(name).jsonObject.getValue("data").jsonObject

    private fun localDate(epochSecond: Long): String =
        Instant
            .ofEpochSecond(epochSecond)
            .atZone(ZoneId.systemDefault())
            .toLocalDate()
            .toString()

    private fun localMillis(
        year: Int,
        month: Int,
        day: Int,
    ): Long =
        LocalDateTime
            .of(year, month, day, 0, 0)
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

    companion object {
        private const val HTTP_NO_CONTENT = 204
        private const val HTTP_UNAUTHORIZED = 401
        private const val HTTP_SERVER_ERROR = 500
        private const val CANCEL_TIMEOUT_MILLIS = 5_000L
    }
}
