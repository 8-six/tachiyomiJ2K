package eu.kanade.tachiyomi.core.track.myanimelist

import eu.kanade.tachiyomi.core.track.FakeTrackStore
import eu.kanade.tachiyomi.core.track.TrackCredentials
import eu.kanade.tachiyomi.core.track.TrackJson
import eu.kanade.tachiyomi.core.track.TrackTestClients
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.myanimelist.MyAnimeListTestSupport.FAKE_REFRESH_TOKEN
import eu.kanade.tachiyomi.core.track.myanimelist.MyAnimeListTestSupport.FAKE_TOKEN
import eu.kanade.tachiyomi.core.track.myanimelist.MyAnimeListTestSupport.USERNAME
import eu.kanade.tachiyomi.core.track.myanimelist.MyAnimeListTestSupport.fixture
import eu.kanade.tachiyomi.core.track.myanimelist.MyAnimeListTestSupport.json
import eu.kanade.tachiyomi.core.track.myanimelist.MyAnimeListTestSupport.loggedInStore
import eu.kanade.tachiyomi.core.track.myanimelist.MyAnimeListTestSupport.service
import eu.kanade.tachiyomi.core.track.myanimelist.MyAnimeListTestSupport.status
import eu.kanade.tachiyomi.core.track.oauth.OAuthRequest
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockWebServer
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class MyAnimeListLoginTest {
    private val server = MockWebServer()

    private val request = OAuthRequest(state = "fake-state", codeVerifier = "fake-verifier")

    private val redirect = "tachiyomij2k://myanimelist-auth?code=fake-code&state=fake-state"

    @BeforeEach
    fun setUp() {
        server.start()
    }

    @AfterEach
    fun tearDown() {
        server.close()
    }

    @Test
    fun `the authorization address carries the client id, the plain PKCE challenge and the state`() {
        val url =
            MyAnimeList(credentials = TrackCredentials(FakeTrackStore()), client = TrackTestClients.client())
                .authorizationUrl(request)
                .toHttpUrl()

        assertEquals(
            "https://myanimelist.net/v1/oauth2/authorize",
            url
                .newBuilder()
                .query(null)
                .build()
                .toString(),
        )
        assertEquals(MyAnimeListApi.CLIENT_ID, url.queryParameter("client_id"))
        assertEquals("fake-verifier", url.queryParameter("code_challenge"))
        assertEquals("code", url.queryParameter("response_type"))
        assertEquals("fake-state", url.queryParameter("state"))
    }

    @Test
    fun `login exchanges the code, stores the token and saves the user name`() =
        runTest {
            val store = FakeTrackStore()
            val service = service(server = server, store = store)

            server.enqueue(json("token.json"))
            server.enqueue(json("user.json"))

            service.completeLogin(redirect = redirect, request = request)

            val exchange = server.takeRequest()

            assertEquals("POST", exchange.method)
            assertEquals("/v1/oauth2/token", exchange.url.encodedPath)
            assertEquals(
                "client_id=${MyAnimeListApi.CLIENT_ID}&code=fake-code&code_verifier=fake-verifier" +
                    "&grant_type=authorization_code",
                exchange.body?.utf8(),
            )
            val user = server.takeRequest()

            assertEquals("/v2/users/@me", user.url.encodedPath)
            assertEquals("Bearer $FAKE_TOKEN", user.headers["Authorization"])
            assertTrue(service.isLogged)
            assertEquals(USERNAME, service.username)
            val stored =
                TrackJson.decodeFromString<MyAnimeListOAuth>(TrackCredentials(store).token(TrackerIds.MYANIMELIST))

            assertEquals(FAKE_TOKEN, stored.accessToken)
            assertEquals(FAKE_REFRESH_TOKEN, stored.refreshToken)
            assertFalse(stored.isExpired())
        }

    @Test
    fun `a redirect with another state is refused before any request`() {
        val forged = "tachiyomij2k://myanimelist-auth?code=fake-code&state=other-state"

        val error =
            assertThrows<TrackerException.OAuthFailed> {
                runTest { service(server = server, store = FakeTrackStore()).completeLogin(forged, request) }
            }

        assertTrue(error.message.orEmpty().contains("state mismatch"))
        assertEquals(0, server.requestCount)
    }

    @Test
    fun `a refused or codeless redirect fails the login`() {
        val refused = "tachiyomij2k://myanimelist-auth?error=access_denied&state=fake-state"
        val codeless = "tachiyomij2k://myanimelist-auth?state=fake-state"

        listOf(refused, codeless).forEach { redirect ->
            assertThrows<TrackerException.OAuthFailed> {
                runTest { service(server = server, store = FakeTrackStore()).completeLogin(redirect, request) }
            }
        }

        assertEquals(0, server.requestCount)
    }

    @Test
    fun `a failed login logs out`() {
        val store = FakeTrackStore()
        val service = service(server = server, store = store)

        server.enqueue(json("token.json"))
        server.enqueue(status(401))

        assertThrows<TrackerException.Unauthorized> { runTest { service.completeLogin(redirect, request) } }

        assertFalse(service.isLogged)
        assertTrue(store.values.isEmpty())
    }

    @Test
    fun `the username and password login is refused`() {
        assertThrows<TrackerException.OAuthFailed> {
            runTest {
                service(server = server, store = FakeTrackStore()).login(username = USERNAME, password = "fake-code")
            }
        }
    }

    @Test
    fun `an expired token is refreshed before the call and stored`() =
        runTest {
            val store = loggedInStore(createdAt = 0L, expiresIn = 1L)

            server.enqueue(json("token_refreshed.json"))
            server.enqueue(json("manga_1.json"))

            service(server = server, store = store).search("id:1")

            val refresh = server.takeRequest()

            assertEquals("POST", refresh.method)
            assertEquals("/v1/oauth2/token", refresh.url.encodedPath)
            assertEquals("Bearer $FAKE_TOKEN", refresh.headers["Authorization"])
            assertEquals(
                "client_id=${MyAnimeListApi.CLIENT_ID}&refresh_token=$FAKE_REFRESH_TOKEN&grant_type=refresh_token",
                refresh.body?.utf8(),
            )
            assertEquals("Bearer fake-token-refreshed", server.takeRequest().headers["Authorization"])
            val stored =
                TrackJson.decodeFromString<MyAnimeListOAuth>(TrackCredentials(store).token(TrackerIds.MYANIMELIST))

            assertEquals("fake-token-refreshed", stored.accessToken)
            assertFalse(stored.isExpired())
        }

    @Test
    fun `a refused refresh is Unauthorized`() {
        server.enqueue(status(400))

        assertThrows<TrackerException.Unauthorized> {
            runTest { service(server = server, store = loggedInStore(createdAt = 0L, expiresIn = 1L)).search("id:1") }
        }

        assertEquals(1, server.requestCount)
    }

    @Test
    fun `logout forgets the token`() =
        runTest {
            val store = loggedInStore()
            val service = service(server = server, store = store)

            service.logout()
            server.enqueue(json("manga_1.json"))
            service.search("id:1")

            val request = server.takeRequest()

            assertFalse(service.isLogged)
            assertTrue(store.values.isEmpty())
            assertNull(request.headers["Authorization"])
            assertEquals(MyAnimeListApi.CLIENT_ID, request.headers["X-MAL-CLIENT-ID"])
        }

    @Test
    fun `tokens never show in toString or error messages`() {
        val oauth: MyAnimeListOAuth = TrackJson.decodeFromString(fixture("token.json"))
        val errors =
            listOf(
                TrackerException.Unauthorized(TrackerIds.MYANIMELIST),
                TrackerException.Http(syncId = TrackerIds.MYANIMELIST, code = 500),
                TrackerException.InvalidResponse(TrackerIds.MYANIMELIST),
                TrackerException.OAuthFailed(syncId = TrackerIds.MYANIMELIST, reason = "state mismatch"),
            )

        server.enqueue(status(401))
        val refused =
            assertThrows<TrackerException> {
                runTest { service(server = server, store = loggedInStore()).search("id:1") }
            }

        val texts = (listOf<Any>(oauth, request, refused) + errors).map { it.toString() }

        texts.forEach { text ->
            assertFalse(text.contains(FAKE_TOKEN), text)
            assertFalse(text.contains(FAKE_REFRESH_TOKEN), text)
            assertFalse(text.contains("fake-verifier"), text)
        }
    }
}
