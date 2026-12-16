package eu.kanade.tachiyomi.core.track.comick

import eu.kanade.tachiyomi.core.track.FakeTrackStore
import eu.kanade.tachiyomi.core.track.TrackCredentials
import eu.kanade.tachiyomi.core.track.TrackJson
import eu.kanade.tachiyomi.core.track.TrackTestClients
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.comick.ComicKTestSupport.FAKE_REFRESH_TOKEN
import eu.kanade.tachiyomi.core.track.comick.ComicKTestSupport.FAKE_TOKEN
import eu.kanade.tachiyomi.core.track.comick.ComicKTestSupport.USERNAME
import eu.kanade.tachiyomi.core.track.comick.ComicKTestSupport.USER_AGENT
import eu.kanade.tachiyomi.core.track.comick.ComicKTestSupport.fixture
import eu.kanade.tachiyomi.core.track.comick.ComicKTestSupport.json
import eu.kanade.tachiyomi.core.track.comick.ComicKTestSupport.loggedInStore
import eu.kanade.tachiyomi.core.track.comick.ComicKTestSupport.service
import eu.kanade.tachiyomi.core.track.comick.ComicKTestSupport.status
import eu.kanade.tachiyomi.core.track.comick.ComicKTestSupport.storedToken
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

class ComicKLoginTest {
    private val server = MockWebServer()

    private val request = OAuthRequest(state = "fake-state", codeVerifier = "fake-verifier")

    private val redirect = "app.houri:/comick-auth?code=fake-code&state=fake-state"

    @BeforeEach
    fun setUp() {
        server.start()
    }

    @AfterEach
    fun tearDown() {
        server.close()
    }

    @Test
    fun `the authorization address carries the client, scopes, resource, state and S256 challenge`() {
        val url =
            ComicK(
                credentials = TrackCredentials(FakeTrackStore()),
                client = TrackTestClients.client(),
                userAgent = USER_AGENT,
            ).authorizationUrl(request)
                .toHttpUrl()

        assertEquals(
            "https://comick.dev/api/auth/oauth2/authorize",
            url
                .newBuilder()
                .query(null)
                .build()
                .toString(),
        )
        assertEquals("code", url.queryParameter("response_type"))
        assertEquals(ComicKApi.CLIENT_ID, url.queryParameter("client_id"))
        assertEquals("app.houri:/comick-auth", url.queryParameter("redirect_uri"))
        assertEquals("library:read library:write offline_access", url.queryParameter("scope"))
        assertEquals("https://api.comick.dev/integrations/v1", url.queryParameter("resource"))
        assertEquals("fake-state", url.queryParameter("state"))
        assertEquals(request.codeChallenge, url.queryParameter("code_challenge"))
        assertEquals("S256", url.queryParameter("code_challenge_method"))
    }

    @Test
    fun `login exchanges the code with the verifier, stores the token and saves the user name`() =
        runTest {
            val store = FakeTrackStore()
            val service = service(server = server, store = store)

            server.enqueue(json("token.json"))
            server.enqueue(json("me.json"))

            service.completeLogin(redirect = redirect, request = request)

            val exchange = server.takeRequest()

            assertEquals("POST", exchange.method)
            assertEquals("/api/auth/oauth2/token", exchange.url.encodedPath)
            assertEquals(USER_AGENT, exchange.headers["User-Agent"])
            assertNull(exchange.headers["Authorization"])
            assertEquals(
                "grant_type=authorization_code&client_id=${ComicKApi.CLIENT_ID}&code=fake-code" +
                    "&redirect_uri=app.houri%3A%2Fcomick-auth&code_verifier=fake-verifier" +
                    "&resource=https%3A%2F%2Fapi.comick.dev%2Fintegrations%2Fv1",
                exchange.body?.utf8(),
            )
            val user = server.takeRequest()

            assertEquals("/integrations/v1/me", user.url.encodedPath)
            assertEquals("Bearer $FAKE_TOKEN", user.headers["Authorization"])
            assertTrue(service.isLogged)
            assertEquals(USERNAME, service.username)
            val stored = storedToken(store)

            assertEquals(FAKE_TOKEN, stored.accessToken)
            assertEquals(FAKE_REFRESH_TOKEN, stored.refreshToken)
            assertFalse(stored.isExpired())
        }

    @Test
    fun `a user without a user name is saved by id`() =
        runTest {
            val service = service(server = server, store = FakeTrackStore())

            server.enqueue(json("token.json"))
            server.enqueue(json("me_without_username.json"))

            service.completeLogin(redirect = redirect, request = request)

            assertEquals("6a1f0c2e-3b9d-4c55-9a8e-0d2f4e7b1c90", service.username)
        }

    @Test
    fun `a login without offline access or library write is refused and logs out`() {
        listOf("token_without_refresh.json", "token_read_only.json").forEach { token ->
            val store = loggedInStore()
            val service = service(server = server, store = store)

            server.enqueue(json(token))

            assertThrows<TrackerException.OAuthFailed> { runTest { service.completeLogin(redirect, request) } }

            assertFalse(service.isLogged)
            assertTrue(store.values.isEmpty())
        }

        assertEquals(2, server.requestCount)
    }

    @Test
    fun `a redirect with another state is refused before any request and keeps the current login`() {
        val store = loggedInStore()
        val forged = "app.houri:/comick-auth?code=fake-code&state=other-state"

        val error =
            assertThrows<TrackerException.OAuthFailed> {
                runTest { service(server = server, store = store).completeLogin(forged, request) }
            }

        assertTrue(error.message.orEmpty().contains("state mismatch"))
        assertEquals(0, server.requestCount)
        assertTrue(store.values.isNotEmpty())
    }

    @Test
    fun `a refused, codeless or misdirected redirect fails the login`() {
        val redirects =
            listOf(
                "app.houri:/comick-auth?error=access_denied&state=fake-state",
                "app.houri:/comick-auth?state=fake-state",
                "app.houri:/other-auth?code=fake-code&state=fake-state",
            )

        redirects.forEach { redirect ->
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

        assertEquals(0, server.requestCount)
    }

    @Test
    fun `an expired token is refreshed once before the call and stored`() =
        runTest {
            val store = loggedInStore(receivedAt = 0L)

            server.enqueue(json("token_refreshed.json"))
            server.enqueue(json("title.json"))

            service(server = server, store = store).search("id:2mh3cADX")

            val refresh = server.takeRequest()

            assertEquals("POST", refresh.method)
            assertEquals("/api/auth/oauth2/token", refresh.url.encodedPath)
            assertEquals(USER_AGENT, refresh.headers["User-Agent"])
            assertNull(refresh.headers["Authorization"])
            assertEquals(
                "grant_type=refresh_token&client_id=${ComicKApi.CLIENT_ID}&refresh_token=$FAKE_REFRESH_TOKEN" +
                    "&resource=https%3A%2F%2Fapi.comick.dev%2Fintegrations%2Fv1",
                refresh.body?.utf8(),
            )
            assertEquals("Bearer fake-token-refreshed", server.takeRequest().headers["Authorization"])
            val stored = storedToken(store)

            assertEquals("fake-token-refreshed", stored.accessToken)
            assertEquals("fake-refresh-token-rotated", stored.refreshToken)
            assertFalse(stored.isExpired())
        }

    @Test
    fun `a refused refresh logs out and is Unauthorized`() {
        val store = loggedInStore(receivedAt = 0L)
        val service = service(server = server, store = store)

        server.enqueue(status(400))

        assertThrows<TrackerException.Unauthorized> { runTest { service.search("id:2mh3cADX") } }

        assertEquals(1, server.requestCount)
        assertFalse(service.isLogged)
        assertTrue(store.values.isEmpty())
    }

    @Test
    fun `a server error on refresh keeps the session`() {
        val store = loggedInStore(receivedAt = 0L)
        val service = service(server = server, store = store)

        server.enqueue(status(503))

        val error = assertThrows<TrackerException.Http> { runTest { service.search("id:2mh3cADX") } }

        assertEquals(503, error.code)
        assertTrue(service.isLogged)
        assertEquals(FAKE_REFRESH_TOKEN, storedToken(store).refreshToken)
    }

    @Test
    fun `an expired token without a refresh token logs out`() {
        val store = FakeTrackStore()
        val credentials = TrackCredentials(store)
        val expired = ComickOAuth(accessToken = FAKE_TOKEN, expiresIn = 900, receivedAt = 0L)

        credentials.saveCredentials(syncId = TrackerIds.COMICK, username = USERNAME, password = FAKE_TOKEN)
        credentials.saveToken(syncId = TrackerIds.COMICK, token = TrackJson.encodeToString(expired))
        val service = service(server = server, store = store)

        assertThrows<TrackerException.Unauthorized> { runTest { service.search("id:2mh3cADX") } }

        assertEquals(0, server.requestCount)
        assertFalse(service.isLogged)
    }

    @Test
    fun `logout forgets the token and later calls go without it`() =
        runTest {
            val store = loggedInStore()
            val service = service(server = server, store = store)

            service.logout()
            server.enqueue(json("title.json"))
            service.search("id:2mh3cADX")

            assertFalse(service.isLogged)
            assertTrue(store.values.isEmpty())
            assertNull(server.takeRequest().headers["Authorization"])
        }

    @Test
    fun `tokens never show in toString or error messages`() {
        val oauth: ComickOAuth = TrackJson.decodeFromString(fixture("token.json"))

        server.enqueue(status(401))
        val refused =
            assertThrows<TrackerException> {
                runTest { service(server = server, store = loggedInStore()).search("id:2mh3cADX") }
            }

        server.enqueue(json("token_read_only.json"))
        val missingScope =
            assertThrows<TrackerException> {
                runTest { service(server = server, store = FakeTrackStore()).completeLogin(redirect, request) }
            }

        val texts = listOf<Any>(oauth, request, refused, missingScope).map { it.toString() }

        texts.forEach { text ->
            assertFalse(text.contains(FAKE_TOKEN), text)
            assertFalse(text.contains(FAKE_REFRESH_TOKEN), text)
            assertFalse(text.contains("fake-verifier"), text)
            assertFalse(text.contains("fake-code"), text)
        }
    }
}
