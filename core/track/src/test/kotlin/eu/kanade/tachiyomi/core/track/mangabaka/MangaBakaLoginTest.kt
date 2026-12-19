package eu.kanade.tachiyomi.core.track.mangabaka

import eu.kanade.tachiyomi.core.track.FakeTrackStore
import eu.kanade.tachiyomi.core.track.TrackCredentials
import eu.kanade.tachiyomi.core.track.TrackJson
import eu.kanade.tachiyomi.core.track.TrackTestClients
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.mangabaka.MangaBakaTestSupport.FAKE_REFRESH_TOKEN
import eu.kanade.tachiyomi.core.track.mangabaka.MangaBakaTestSupport.FAKE_TOKEN
import eu.kanade.tachiyomi.core.track.mangabaka.MangaBakaTestSupport.USERNAME
import eu.kanade.tachiyomi.core.track.mangabaka.MangaBakaTestSupport.USER_AGENT
import eu.kanade.tachiyomi.core.track.mangabaka.MangaBakaTestSupport.expiredClock
import eu.kanade.tachiyomi.core.track.mangabaka.MangaBakaTestSupport.fixture
import eu.kanade.tachiyomi.core.track.mangabaka.MangaBakaTestSupport.json
import eu.kanade.tachiyomi.core.track.mangabaka.MangaBakaTestSupport.loggedInStore
import eu.kanade.tachiyomi.core.track.mangabaka.MangaBakaTestSupport.service
import eu.kanade.tachiyomi.core.track.mangabaka.MangaBakaTestSupport.status
import eu.kanade.tachiyomi.core.track.oauth.OAuthRequest
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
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

class MangaBakaLoginTest {
    private val server = MockWebServer()

    private val request = OAuthRequest(state = "fake-state", codeVerifier = "fake-verifier")

    private val redirect = "tachiyomij2k://mangabaka-auth?code=fake-code&state=fake-state"

    @BeforeEach
    fun setUp() {
        server.start()
    }

    @AfterEach
    fun tearDown() {
        server.close()
    }

    @Test
    fun `the authorization address carries the client id, the S256 PKCE challenge, the scopes and the state`() {
        val service =
            MangaBaka(
                credentials = TrackCredentials(FakeTrackStore()),
                client = TrackTestClients.client(),
                userAgent = USER_AGENT,
            )
        val url = service.authorizationUrl(request).toHttpUrl()

        assertEquals(
            "https://mangabaka.org/auth/oauth2/authorize",
            url
                .newBuilder()
                .query(null)
                .build()
                .toString(),
        )
        assertEquals(MangaBakaApi.CLIENT_ID, url.queryParameter("client_id"))
        assertEquals(request.codeChallenge, url.queryParameter("code_challenge"))
        assertEquals("S256", url.queryParameter("code_challenge_method"))
        assertEquals("code", url.queryParameter("response_type"))
        assertEquals("library.read library.write offline_access openid", url.queryParameter("scope"))
        assertEquals("tachiyomij2k://mangabaka-auth", url.queryParameter("redirect_uri"))
        assertEquals(service.redirectUri, url.queryParameter("redirect_uri"))
        assertEquals("fake-state", url.queryParameter("state"))
    }

    @Test
    fun `login exchanges the code, stores the token and saves the user name and score steps`() =
        runTest {
            val store = FakeTrackStore()
            val service = service(server = server, store = store)

            server.enqueue(json("oauth_token.json"))
            server.enqueue(json("profile.json"))

            service.completeLogin(redirect = redirect, request = request)

            val exchange = server.takeRequest()

            assertEquals("POST", exchange.method)
            assertEquals("/auth/oauth2/token", exchange.url.encodedPath)
            assertEquals(USER_AGENT, exchange.headers["User-Agent"])
            assertNull(exchange.headers["Authorization"])
            assertEquals(
                "client_id=${MangaBakaApi.CLIENT_ID}&code=fake-code&code_verifier=fake-verifier" +
                    "&code_challenge_method=S256&grant_type=authorization_code" +
                    "&redirect_uri=tachiyomij2k%3A%2F%2Fmangabaka-auth" +
                    "&scope=library.read+library.write+offline_access+openid",
                exchange.body?.utf8(),
            )
            val profile = server.takeRequest()

            assertEquals("GET", profile.method)
            assertEquals("/v1/my/profile", profile.url.encodedPath)
            assertEquals("Bearer $FAKE_TOKEN", profile.headers["Authorization"])
            assertEquals(USER_AGENT, profile.headers["User-Agent"])
            assertTrue(service.isLogged)
            assertEquals(USERNAME, service.username)
            assertEquals(MangaBaka.STEP_5, service.scoreType)
            val stored =
                TrackJson.decodeFromString<MangaBakaOAuth>(TrackCredentials(store).token(TrackerIds.MANGABAKA))

            assertEquals(FAKE_TOKEN, stored.accessToken)
            assertEquals(FAKE_REFRESH_TOKEN, stored.refreshToken)
            assertEquals(MangaBakaTestSupport.TOKEN_EXPIRES_AT, stored.expiresAt)
        }

    @Test
    fun `login names the user by the preferred user name when there is no nickname`() =
        runTest {
            val service = service(server = server, store = FakeTrackStore())

            server.enqueue(json("oauth_token.json"))
            server.enqueue(json("profile_no_nickname.json"))

            service.completeLogin(redirect = redirect, request = request)

            assertEquals("tachi", service.username)
            assertEquals(MangaBaka.STEP_25, service.scoreType)
        }

    @Test
    fun `score steps MangaBaka doesn't offer fail the login and log out`() {
        val store = FakeTrackStore()
        val service = service(server = server, store = store)

        server.enqueue(json("oauth_token.json"))
        server.enqueue(json("profile_unknown_steps.json"))

        assertThrows<TrackerException.InvalidResponse> { runTest { service.completeLogin(redirect, request) } }

        assertFalse(service.isLogged)
        assertTrue(store.values.isEmpty())
    }

    @Test
    fun `a redirect with another state is refused before any request`() {
        val forged = "tachiyomij2k://mangabaka-auth?code=fake-code&state=other-state"

        val error =
            assertThrows<TrackerException.OAuthFailed> {
                runTest { service(server = server, store = FakeTrackStore()).completeLogin(forged, request) }
            }

        assertTrue(error.message.orEmpty().contains("state mismatch"))
        assertEquals(0, server.requestCount)
    }

    @Test
    fun `a refused, codeless or foreign redirect fails the login`() {
        val redirects =
            listOf(
                "tachiyomij2k://mangabaka-auth?error=access_denied&state=fake-state",
                "tachiyomij2k://mangabaka-auth?state=fake-state",
                "tachiyomij2k://anilist-auth?code=fake-code&state=fake-state",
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

        server.enqueue(json("oauth_token.json"))
        server.enqueue(status(401))

        assertThrows<TrackerException.Unauthorized> { runTest { service.completeLogin(redirect, request) } }

        assertFalse(service.isLogged)
        assertTrue(store.values.isEmpty())
    }

    @Test
    fun `a refused code exchange fails the login`() {
        val store = FakeTrackStore()

        server.enqueue(status(400))

        val error =
            assertThrows<TrackerException.Http> {
                runTest { service(server = server, store = store).completeLogin(redirect, request) }
            }

        assertEquals(400, error.code)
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
    fun `an expired token is refreshed before the call and stored`() =
        runTest {
            val store = loggedInStore()

            server.enqueue(json("oauth_token_refreshed.json"))
            server.enqueue(json("series_377.json"))

            service(server = server, store = store, clock = expiredClock).search("id:377")

            val refresh = server.takeRequest()

            assertEquals("POST", refresh.method)
            assertEquals("/auth/oauth2/token", refresh.url.encodedPath)
            assertEquals(USER_AGENT, refresh.headers["User-Agent"])
            assertNull(refresh.headers["Authorization"])
            assertEquals(
                "grant_type=refresh_token&client_id=${MangaBakaApi.CLIENT_ID}&refresh_token=$FAKE_REFRESH_TOKEN" +
                    "&redirect_uri=tachiyomij2k%3A%2F%2Fmangabaka-auth",
                refresh.body?.utf8(),
            )
            assertEquals("Bearer fake-token-refreshed", server.takeRequest().headers["Authorization"])
            val stored =
                TrackJson.decodeFromString<MangaBakaOAuth>(TrackCredentials(store).token(TrackerIds.MANGABAKA))

            assertEquals("fake-token-refreshed", stored.accessToken)
            assertEquals("fake-refresh-token-2", stored.refreshToken)
        }

    @Test
    fun `a token that is still valid is not refreshed`() =
        runTest {
            server.enqueue(json("series_377.json"))

            service(server).search("id:377")

            assertEquals(1, server.requestCount)
            assertEquals("Bearer $FAKE_TOKEN", server.takeRequest().headers["Authorization"])
        }

    @Test
    fun `a refused refresh keeps the old token, as J2K does`() =
        runTest {
            val store = loggedInStore()

            server.enqueue(status(400))
            server.enqueue(json("series_377.json"))

            service(server = server, store = store, clock = expiredClock).search("id:377")

            assertEquals("/auth/oauth2/token", server.takeRequest().url.encodedPath)
            assertEquals("Bearer $FAKE_TOKEN", server.takeRequest().headers["Authorization"])
            assertEquals(fixture("oauth_token.json"), TrackCredentials(store).token(TrackerIds.MANGABAKA))
        }

    @Test
    fun `a malformed refresh answer is InvalidResponse`() {
        server.enqueue(MockResponse.Builder().body("""{"access_token": """).build())

        assertThrows<TrackerException.InvalidResponse> {
            runTest { service(server = server, clock = expiredClock).search("id:377") }
        }
    }

    @Test
    fun `logout forgets the token and later calls go out unsigned`() =
        runTest {
            val store = loggedInStore(scoreType = MangaBaka.STEP_10)
            val service = service(server = server, store = store)

            service.logout()
            server.enqueue(json("series_377.json"))
            service.search("id:377")

            val request = server.takeRequest()

            assertFalse(service.isLogged)
            assertEquals(mapOf(MangaBaka.SCORE_TYPE_KEY to MangaBaka.STEP_10), store.values)
            assertNull(request.headers["Authorization"])
            assertEquals(USER_AGENT, request.headers["User-Agent"])
        }

    @Test
    fun `tokens never show in toString or error messages`() {
        val oauth: MangaBakaOAuth = TrackJson.decodeFromString(fixture("oauth_token.json"))
        val errors =
            listOf(
                TrackerException.Unauthorized(TrackerIds.MANGABAKA),
                TrackerException.Http(syncId = TrackerIds.MANGABAKA, code = 500),
                TrackerException.InvalidResponse(TrackerIds.MANGABAKA),
                TrackerException.NotFound(TrackerIds.MANGABAKA),
                TrackerException.OAuthFailed(syncId = TrackerIds.MANGABAKA, reason = "state mismatch"),
            )

        server.enqueue(status(401))
        val refused =
            assertThrows<TrackerException> {
                runTest { service(server = server, store = loggedInStore()).search("id:377") }
            }

        server.enqueue(MockResponse.Builder().body("""{"access_token": "$FAKE_TOKEN", """).build())
        val malformed =
            assertThrows<TrackerException> {
                runTest { service(server = server, clock = expiredClock).search("id:377") }
            }

        val texts = (listOf<Any>(oauth, request, refused, malformed) + errors).map { it.toString() }

        texts.forEach { text ->
            assertFalse(text.contains(FAKE_TOKEN), text)
            assertFalse(text.contains(FAKE_REFRESH_TOKEN), text)
            assertFalse(text.contains("fake-verifier"), text)
        }
    }
}
